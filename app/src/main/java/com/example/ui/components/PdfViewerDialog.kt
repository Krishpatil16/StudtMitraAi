package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.PdfDocumentMeta
import com.example.ui.theme.CampusPurple
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun RealPdfViewerDialog(
    doc: PdfDocumentMeta,
    pdfFile: File?,
    extractedPages: List<Pair<Int, String>>,
    onDismiss: () -> Unit,
) {
    var showVisualMode by remember(doc.id, pdfFile) { mutableStateOf(pdfFile != null) }
    var currentPageIndex by remember(doc.id) { mutableIntStateOf(0) }
    var pageCount by remember(doc.id) { mutableIntStateOf(0) }
    var zoom by remember(doc.id) { mutableFloatStateOf(1f) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderError by remember { mutableStateOf<String?>(null) }
    var isRendering by remember { mutableStateOf(false) }

    val holder = remember(pdfFile?.absolutePath) {
        if (pdfFile != null && pdfFile.exists()) {
            runCatching {
                val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                PdfRendererHolder(pfd, renderer)
            }.getOrNull()
        } else {
            null
        }
    }

    DisposableEffect(holder) {
        pageCount = holder?.renderer?.pageCount ?: 0
        onDispose {
            runCatching { holder?.renderer?.close() }
            runCatching { holder?.pfd?.close() }
        }
    }

    LaunchedEffect(holder, currentPageIndex, showVisualMode) {
        if (!showVisualMode || holder == null || pageCount <= 0) return@LaunchedEffect
        isRendering = true
        renderError = null
        val safeIdx = currentPageIndex.coerceIn(0, pageCount - 1)
        val result = withContext(Dispatchers.IO) {
            runCatching {
                synchronized(holder) {
                    holder.renderer.openPage(safeIdx).use { page ->
                        val scale = 2
                        val width = (page.width * scale).coerceIn(400, 1800)
                        val height = (page.height * scale).coerceIn(400, 2400)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(AndroidColor.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }
        renderedBitmap = result.getOrNull()
        if (result.isFailure) {
            renderError = "Could not render this page visually. Switch to Text view."
        }
        isRendering = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(620.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (showVisualMode) Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                        contentDescription = null,
                        tint = CampusPurple,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = doc.fileName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("pdf_viewer_close")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close PDF viewer")
                    }
                }

                // Mode Switch Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = showVisualMode,
                        onClick = { if (holder != null) showVisualMode = true },
                        enabled = holder != null,
                        label = { Text("Visual Page") },
                        modifier = Modifier.testTag("pdf_mode_visual"),
                    )
                    FilterChip(
                        selected = !showVisualMode,
                        onClick = { showVisualMode = false },
                        label = { Text("Extracted Text") },
                        modifier = Modifier.testTag("pdf_mode_text"),
                    )
                }

                Spacer(Modifier.height(6.dp))

                if (showVisualMode && holder != null && pageCount > 0) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1E2230)),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            isRendering && renderedBitmap == null -> {
                                CircularProgressIndicator(color = Color.White)
                            }
                            !renderError.isNullOrBlank() -> {
                                Text(
                                    text = renderError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                            renderedBitmap != null -> {
                                val bmp = renderedBitmap!!
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .horizontalScroll(rememberScrollState()),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "PDF page ${currentPageIndex + 1}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .width((320 * zoom).dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Bottom Pagination + Zoom Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (currentPageIndex > 0) currentPageIndex-- },
                                enabled = currentPageIndex > 0,
                                modifier = Modifier.testTag("pdf_prev_page"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Previous page")
                            }
                            Text(
                                text = "Page ${currentPageIndex + 1} / $pageCount",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            )
                            IconButton(
                                onClick = { if (currentPageIndex < pageCount - 1) currentPageIndex++ },
                                enabled = currentPageIndex < pageCount - 1,
                                modifier = Modifier.testTag("pdf_next_page"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next page")
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f) },
                                enabled = zoom > 1f,
                            ) {
                                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                            }
                            IconButton(
                                onClick = { zoom = (zoom + 0.25f).coerceAtMost(2.5f) },
                                enabled = zoom < 2.5f,
                            ) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (holder == null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Re-upload this PDF to enable visual page rendering. Showing extracted text below.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                        if (extractedPages.isEmpty()) {
                            Text(
                                "No extracted pages stored locally for this file.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        } else {
                            extractedPages.forEach { (pageNum, text) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Page $pageNum",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = CampusPurple,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(text = text, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private class PdfRendererHolder(
    val pfd: ParcelFileDescriptor,
    val renderer: PdfRenderer,
)
