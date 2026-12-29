package com.example.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Inflater
import kotlin.math.ln
import kotlin.math.sqrt

data class PdfIngestionResult(
    val fileName: String,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val chunks: List<PdfChunk>,
    val fullPreviewText: String,
)

class PdfRagEngine(
    private val context: Context,
    private val aiHub: AiEngineHub,
) {
    private val stopWords = setOf(
        "the", "and", "for", "with", "that", "this", "from", "are", "was", "were",
        "have", "has", "had", "not", "but", "what", "when", "where", "which", "who",
        "how", "can", "will", "about", "into", "your", "their", "there", "then",
        "than", "also", "been", "being", "does", "did", "pdf", "page", "explain",
    )

    private fun indexFile(uid: String, docId: String): File {
        val dir = File(context.filesDir, "pdf_index/$uid")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$docId.json")
    }

    private fun pdfFile(uid: String, docId: String): File {
        val dir = File(context.filesDir, "pdf_files/$uid")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$docId.pdf")
    }

    fun getLocalPdfFile(uid: String, docId: String): File? {
        val file = pdfFile(uid, docId)
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun readFileMeta(uri: Uri): Pair<String, Long> {
        var name = "Document.pdf"
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }

    suspend fun ingestPdf(
        uid: String,
        docId: String,
        uri: Uri,
        config: AiEngineConfig,
        onProgress: (String) -> Unit = {},
    ): PdfIngestionResult = withContext(Dispatchers.IO) {
        val (fileName, reportedSize) = readFileMeta(uri)
        onProgress("Reading $fileName…")
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not open selected PDF.")
        val actualSize = if (reportedSize > 0L) reportedSize else bytes.size.toLong()

        onProgress("Extracting text across pages…")
        val extractedPages = extractPagesPureKotlin(bytes).toMutableList()
        val totalChars = extractedPages.sumOf { it.length }

        // If the PDF is scanned or uses compressed font encodings, fall back to Gemini multimodal OCR
        if (totalChars < 120 && bytes.size <= 14 * 1024 * 1024) {
            onProgress("Using AI OCR for scanned PDF…")
            val aiText = runCatching {
                aiHub.geminiProvider.extractTextFromPdfBytes(bytes, fileName, config)
            }.getOrDefault("")
            if (aiText.isNotBlank()) {
                extractedPages.clear()
                extractedPages.addAll(splitAiPages(aiText))
            }
        }

        if (extractedPages.isEmpty() || extractedPages.all { it.isBlank() }) {
            throw IllegalStateException("No readable text found in this PDF. Try a text-based or smaller scanned PDF (<14 MB).")
        }

        onProgress("Chunking & building vector index…")
        val chunks = buildOverlappingChunks(docId, fileName, extractedPages)
        saveChunksLocally(uid, docId, chunks)
        runCatching { pdfFile(uid, docId).writeBytes(bytes) }

        PdfIngestionResult(
            fileName = fileName,
            fileSizeBytes = actualSize,
            pageCount = extractedPages.size.coerceAtLeast(1),
            chunks = chunks,
            fullPreviewText = extractedPages.mapIndexed { idx, txt ->
                "=== Page ${idx + 1} ===\n$txt"
            }.joinToString("\n\n").take(120_000),
        )
    }

    fun loadChunks(uid: String, docId: String): List<PdfChunk> {
        val file = indexFile(uid, docId)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                PdfChunk(
                    docId = obj.getString("docId"),
                    fileName = obj.getString("fileName"),
                    pageNumber = obj.getInt("pageNumber"),
                    chunkIndex = obj.getInt("chunkIndex"),
                    text = obj.getString("text"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun loadDocumentPages(uid: String, docId: String): List<Pair<Int, String>> {
        val chunks = loadChunks(uid, docId)
        if (chunks.isEmpty()) return emptyList()
        return chunks.groupBy { it.pageNumber }
            .toSortedMap()
            .map { (page, list) ->
                page to list.joinToString("\n\n") { it.text }
            }
    }

    fun deleteLocalIndex(uid: String, docId: String) {
        val file = indexFile(uid, docId)
        if (file.exists()) file.delete()
        val rawPdf = pdfFile(uid, docId)
        if (rawPdf.exists()) rawPdf.delete()
    }

    // Hybrid TF-IDF + cosine vector retrieval with bigram bonus
    fun retrieveTopChunks(
        uid: String,
        docIds: List<String>,
        query: String,
        topK: Int = 6,
    ): List<PdfChunk> {
        val allChunks = docIds.flatMap { loadChunks(uid, it) }
        if (allChunks.isEmpty()) return emptyList()
        val queryTokens = tokenize(query)
        if (queryTokens.isEmpty()) return allChunks.take(topK)

        val docCount = allChunks.size.toDouble()
        val chunkTokenLists = allChunks.map { tokenize(it.text) }
        val dfMap = mutableMapOf<String, Int>()
        chunkTokenLists.forEach { tokens ->
            tokens.toSet().forEach { t -> dfMap[t] = (dfMap[t] ?: 0) + 1 }
        }
        val queryBigrams = queryTokens.zipWithNext { a, b -> "${a}_$b" }.toSet()

        val scored = allChunks.mapIndexed { idx, chunk ->
            val tokens = chunkTokenLists[idx]
            if (tokens.isEmpty()) return@mapIndexed chunk to 0.0
            val tf = tokens.groupingBy { it }.eachCount()
            val qTf = queryTokens.groupingBy { it }.eachCount()

            var dot = 0.0
            var qNorm = 0.0
            var cNorm = 0.0
            for ((term, qCount) in qTf) {
                val idf = ln((docCount + 1.0) / ((dfMap[term] ?: 0) + 1.0)) + 1.0
                val qW = qCount * idf
                qNorm += qW * qW
                val cCount = tf[term] ?: 0
                if (cCount > 0) {
                    dot += qW * (cCount * idf)
                }
            }
            for ((term, cCount) in tf) {
                val idf = ln((docCount + 1.0) / ((dfMap[term] ?: 0) + 1.0)) + 1.0
                val cW = cCount * idf
                cNorm += cW * cW
            }
            val cosine = if (qNorm > 0 && cNorm > 0) dot / (sqrt(qNorm) * sqrt(cNorm)) else 0.0
            val chunkBigrams = tokens.zipWithNext { a, b -> "${a}_$b" }.toSet()
            val bigramBoost = if (queryBigrams.isNotEmpty()) {
                queryBigrams.count { it in chunkBigrams } * 0.12
            } else 0.0
            val exactPhraseBoost = if (chunk.text.lowercase().contains(query.lowercase().trim())) 0.25 else 0.0
            chunk to (cosine + bigramBoost + exactPhraseBoost)
        }

        val ranked = scored.sortedByDescending { it.second }
        val nonZero = ranked.filter { it.second > 0.02 }.take(topK).map { it.first }
        return if (nonZero.isNotEmpty()) nonZero else allChunks.take(topK.coerceAtMost(4))
    }

    private fun saveChunksLocally(uid: String, docId: String, chunks: List<PdfChunk>) {
        val arr = JSONArray()
        chunks.forEach { c ->
            arr.put(
                JSONObject()
                    .put("docId", c.docId)
                    .put("fileName", c.fileName)
                    .put("pageNumber", c.pageNumber)
                    .put("chunkIndex", c.chunkIndex)
                    .put("text", c.text)
            )
        }
        indexFile(uid, docId).writeText(arr.toString())
    }

    private fun buildOverlappingChunks(
        docId: String,
        fileName: String,
        pages: List<String>,
        chunkSize: Int = 680,
        overlap: Int = 120,
    ): List<PdfChunk> {
        val result = mutableListOf<PdfChunk>()
        var globalIdx = 0
        pages.forEachIndexed { pageIdx, rawText ->
            val cleaned = rawText.replace(Regex("\\s+"), " ").trim()
            if (cleaned.isEmpty()) return@forEachIndexed
            var start = 0
            while (start < cleaned.length) {
                val end = (start + chunkSize).coerceAtMost(cleaned.length)
                val slice = cleaned.substring(start, end).trim()
                if (slice.length > 20 || result.isEmpty()) {
                    result.add(
                        PdfChunk(
                            docId = docId,
                            fileName = fileName,
                            pageNumber = pageIdx + 1,
                            chunkIndex = globalIdx++,
                            text = slice,
                        )
                    )
                }
                if (end == cleaned.length) break
                start = (end - overlap).coerceAtLeast(start + 1)
            }
        }
        return result
    }

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .replace(Regex("[^a-z0-9\\u0900-\\u097F\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it !in stopWords }

    private fun splitAiPages(text: String): List<String> {
        val parts = text.split(Regex("===\\s*PAGE\\s*\\d+\\s*===", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        return if (parts.isNotEmpty()) parts else listOf(text.trim())
    }

    // Pure Kotlin PDF stream text extractor (supports uncompressed + FlateDecode streams)
    private fun extractPagesPureKotlin(pdfBytes: ByteArray): List<String> {
        val latin = String(pdfBytes, Charsets.ISO_8859_1)
        val streamRegex = Regex("stream\\r?\\n([\\s\\S]*?)\\r?\\nendstream")
        val pageTexts = mutableListOf<String>()

        streamRegex.findAll(latin).forEach { match ->
            val streamBytes = match.groupValues[1].toByteArray(Charsets.ISO_8859_1)
            val decoded = tryInflate(streamBytes) ?: streamBytes
            val contentStr = String(decoded, Charsets.ISO_8859_1)
            if (contentStr.contains("BT") && contentStr.contains("ET")) {
                val extracted = extractTextFromContentStream(contentStr)
                if (extracted.isNotBlank()) {
                    pageTexts.add(extracted)
                }
            }
        }

        // Merge tiny fragments that clearly belong to the same page if over-split
        return if (pageTexts.size > 1 && pageTexts.count { it.length < 40 } > pageTexts.size / 2) {
            pageTexts.chunked(3).map { it.joinToString("\n") }
        } else {
            pageTexts
        }
    }

    private fun tryInflate(data: ByteArray): ByteArray? = runCatching {
        val inflater = Inflater()
        inflater.setInput(data)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!inflater.finished()) {
            val count = inflater.inflate(buf)
            if (count == 0) {
                if (inflater.needsInput() || inflater.needsDictionary()) break
            } else {
                out.write(buf, 0, count)
            }
        }
        inflater.end()
        val result = out.toByteArray()
        if (result.isEmpty()) null else result
    }.getOrNull()

    private fun extractTextFromContentStream(stream: String): String {
        val sb = StringBuilder()
        val btEtRegex = Regex("BT([\\s\\S]*?)ET")
        val literalRegex = Regex("\\(([^()\\\\]*(?:\\\\.[^()\\\\]*)*)\\)")
        btEtRegex.findAll(stream).forEach { block ->
            val body = block.groupValues[1]
            literalRegex.findAll(body).forEach { lit ->
                val raw = lit.groupValues[1]
                    .replace("\\(", "(")
                    .replace("\\)", ")")
                    .replace("\\\\", "\\")
                    .replace("\\n", "\n")
                    .replace("\\r", " ")
                    .replace("\\t", " ")
                val printable = raw.filter { it.code in 32..126 || it == '\n' }
                if (printable.isNotBlank()) {
                    sb.append(printable)
                    if (!printable.endsWith(" ") && !printable.endsWith("\n")) sb.append(" ")
                }
            }
            sb.append("\n")
        }
        return sb.toString().replace(Regex("[ \\t]+"), " ").replace(Regex("\\n{3,}"), "\n\n").trim()
    }
}
