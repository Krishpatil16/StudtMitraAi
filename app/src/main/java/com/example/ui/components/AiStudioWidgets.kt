package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ExplainerScene
import com.example.core.GraphSpec
import com.example.ui.theme.BadgeLavenderBg
import com.example.ui.theme.BadgeMintFg
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.LocalCampusColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.abs

@Composable
fun AiGraphCanvasCard(
    spec: GraphSpec,
    chartTypeOverride: String = "auto",
    modifier: Modifier = Modifier,
) {
    val activeType = if (chartTypeOverride == "auto") spec.chartType else chartTypeOverride
    val extra = LocalCampusColors.current
    val gridColor = extra.cardBorder
    val axisLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = CampusPurple
    val accentColor = BadgeMintFg

    CampusCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    if (spec.formulaOrSource.isNotBlank()) {
                        Text(
                            text = spec.formulaOrSource,
                            style = MaterialTheme.typography.labelSmall,
                            color = CampusPurple,
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = BadgeLavenderBg) {
                    Text(
                        text = activeType.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CampusPurple,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (spec.points.isEmpty()) {
                Text(
                    text = "No plotted points returned.",
                    style = MaterialTheme.typography.bodySmall,
                    color = axisLabelColor,
                )
            } else {
                val ys = spec.points.map { it.y }
                val minYRaw = ys.minOrNull() ?: 0.0
                val maxYRaw = ys.maxOrNull() ?: 1.0
                val minY = if (activeType == "bar") minOf(0.0, minYRaw) else minYRaw
                val maxY = if (abs(maxYRaw - minY) < 1e-6) minY + 1.0 else maxYRaw
                val padY = if (activeType == "bar") (maxY - minY) * 0.1 else (maxY - minY) * 0.12
                val lo = minY - if (activeType == "bar" && minY == 0.0) 0.0 else padY
                val hi = maxY + padY
                val rangeY = (hi - lo).coerceAtLeast(1e-6)

                Row(
                    modifier = Modifier.fillMaxWidth().height(210.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Y-axis tick values column
                    Column(
                        modifier = Modifier.width(42.dp).height(186.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(formatAxisVal(hi), style = MaterialTheme.typography.labelSmall, color = axisLabelColor, maxLines = 1)
                        Text(formatAxisVal((hi + lo) / 2.0), style = MaterialTheme.typography.labelSmall, color = axisLabelColor, maxLines = 1)
                        Text(formatAxisVal(lo), style = MaterialTheme.typography.labelSmall, color = axisLabelColor, maxLines = 1)
                    }
                    Spacer(Modifier.width(6.dp))
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(190.dp),
                    ) {
                        val w = size.width
                        val h = size.height
                        val padLeft = 6.dp.toPx()
                        val padRight = 10.dp.toPx()
                        val padTop = 10.dp.toPx()
                        val padBottom = 10.dp.toPx()
                        val plotW = (w - padLeft - padRight).coerceAtLeast(1f)
                        val plotH = (h - padTop - padBottom).coerceAtLeast(1f)

                        // Horizontal gridlines
                        for (g in 0..4) {
                            val y = padTop + (plotH * g / 4f)
                            drawLine(
                                color = gridColor,
                                start = Offset(padLeft, y),
                                end = Offset(w - padRight, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        // Zero baseline
                        if (lo <= 0.0 && hi >= 0.0) {
                            val zeroY = padTop + plotH * (1f - ((0.0 - lo) / rangeY).toFloat())
                            drawLine(
                                color = axisLabelColor.copy(alpha = 0.5f),
                                start = Offset(padLeft, zeroY),
                                end = Offset(w - padRight, zeroY),
                                strokeWidth = 1.5.dp.toPx(),
                            )
                        }

                        val n = spec.points.size
                        fun pxFor(idx: Int): Float =
                            if (n == 1) padLeft + plotW / 2f
                            else padLeft + plotW * (idx.toFloat() / (n - 1).toFloat())

                        fun pyFor(yVal: Double): Float =
                            padTop + plotH * (1f - ((yVal - lo) / rangeY).toFloat().coerceIn(0f, 1f))

                        when (activeType) {
                            "bar" -> {
                                val slotW = plotW / n.coerceAtLeast(1)
                                val barW = (slotW * 0.62f).coerceAtLeast(6.dp.toPx())
                                val baseY = pyFor(if (lo <= 0.0 && hi >= 0.0) 0.0 else lo)
                                spec.points.forEachIndexed { idx, pt ->
                                    val x = padLeft + idx * slotW + (slotW - barW) / 2f
                                    val topY = pyFor(pt.y)
                                    val rectTop = minOf(topY, baseY)
                                    val rectH = abs(baseY - topY).coerceAtLeast(2.dp.toPx())
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            listOf(primaryColor, accentColor.copy(alpha = 0.85f))
                                        ),
                                        topLeft = Offset(x, rectTop),
                                        size = Size(barW, rectH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    )
                                }
                            }

                            "scatter" -> {
                                spec.points.forEachIndexed { idx, pt ->
                                    val cx = pxFor(idx)
                                    val cy = pyFor(pt.y)
                                    drawCircle(
                                        color = primaryColor.copy(alpha = 0.22f),
                                        radius = 10.dp.toPx(),
                                        center = Offset(cx, cy),
                                    )
                                    drawCircle(
                                        color = primaryColor,
                                        radius = 5.dp.toPx(),
                                        center = Offset(cx, cy),
                                    )
                                }
                            }

                            else -> {
                                val linePath = Path()
                                val fillPath = Path()
                                val baseY = padTop + plotH
                                spec.points.forEachIndexed { idx, pt ->
                                    val cx = pxFor(idx)
                                    val cy = pyFor(pt.y)
                                    if (idx == 0) {
                                        linePath.moveTo(cx, cy)
                                        fillPath.moveTo(cx, baseY)
                                        fillPath.lineTo(cx, cy)
                                    } else {
                                        linePath.lineTo(cx, cy)
                                        fillPath.lineTo(cx, cy)
                                    }
                                    if (idx == n - 1) {
                                        fillPath.lineTo(cx, baseY)
                                        fillPath.close()
                                    }
                                }
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        listOf(primaryColor.copy(alpha = 0.28f), primaryColor.copy(alpha = 0.02f))
                                    ),
                                )
                                drawPath(
                                    path = linePath,
                                    color = primaryColor,
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                                spec.points.forEachIndexed { idx, pt ->
                                    drawCircle(color = Color.White, radius = 4.8.dp.toPx(), center = Offset(pxFor(idx), pyFor(pt.y)))
                                    drawCircle(color = primaryColor, radius = 3.2.dp.toPx(), center = Offset(pxFor(idx), pyFor(pt.y)))
                                }
                            }
                        }
                    }
                }

                // X-axis tick labels
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 48.dp, end = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val sampleIndices = if (spec.points.size <= 5) spec.points.indices.toList()
                    else listOf(0, spec.points.size / 4, spec.points.size / 2, (spec.points.size * 3) / 4, spec.points.lastIndex).distinct()
                    sampleIndices.forEach { idx ->
                        Text(
                            text = spec.points[idx].label.take(7),
                            style = MaterialTheme.typography.labelSmall,
                            color = axisLabelColor,
                            maxLines = 1,
                        )
                    }
                }

                Text(
                    text = "X: ${spec.xLabel}   •   Y: ${spec.yLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = axisLabelColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }

            if (spec.keyInsight.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BadgeLavenderBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = CampusPurple, modifier = Modifier.size(16.dp))
                        Text(
                            text = spec.keyInsight,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Compact data table preview
            val previewRows = spec.points.take(6)
            if (previewRows.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    previewRows.forEach { pt ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(pt.label.take(5), style = MaterialTheme.typography.labelSmall, color = axisLabelColor, maxLines = 1)
                                Text(formatAxisVal(pt.y), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatAxisVal(v: Double): String {
    if (abs(v) >= 1000.0) return String.format("%.1fk", v / 1000.0)
    if (abs(v - v.toInt()) < 0.01) return v.toInt().toString()
    return String.format("%.1f", v)
}

@Composable
fun ExplainerPlayerCard(
    topic: String,
    scenes: List<ExplainerScene>,
    currentIndex: Int,
    isPlaying: Boolean,
    isSpeakingThis: Boolean,
    isSynthesizingThis: Boolean,
    voiceLabel: String,
    isGeneratingSceneImage: Boolean,
    onSelectIndex: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onGenerateSceneVisual: (Int) -> Unit,
) {
    val safeIndex = currentIndex.coerceIn(0, (scenes.size - 1).coerceAtLeast(0))
    val scene = scenes.getOrNull(safeIndex) ?: return

    val infinite = rememberInfiniteTransition(label = "ken_burns")
    val zoom by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing), RepeatMode.Reverse),
        label = "zoom",
    )

    CampusCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = topic,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Animated AI Explainer • Scene ${safeIndex + 1}/${scenes.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CampusPurple,
                    )
                }
                if (voiceLabel.isNotBlank() && (isSpeakingThis || isSynthesizingThis)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = BadgeLavenderBg) {
                        Text(
                            text = voiceLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CampusPurple,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // 16:9 Animated Video Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1F1646), Color(0xFF4933A8), Color(0xFF28559A))
                        )
                    ),
            ) {
                AnimatedContent(
                    targetState = scene,
                    transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(320)) },
                    label = "scene_transition",
                ) { activeScene ->
                    val bmp: Bitmap? = activeScene.imageBitmap
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = activeScene.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val s = if (isPlaying) zoom else 1f
                                        scaleX = s
                                        scaleY = s
                                    },
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.78f))
                                        )
                                    )
                            )
                        } else {
                            // Subtle animated geometric backdrop for kinetic text slide
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val s = if (isPlaying) zoom else 1f
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFF8C6EFF).copy(alpha = 0.55f),
                                                Color(0xFF1C163B).copy(alpha = 0.92f),
                                            )
                                        )
                                    )
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = "SCENE ${safeIndex + 1} • ~${activeScene.durationSeconds}s",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = activeScene.title,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                ) {
                                    Text(
                                        text = activeScene.keyBullet,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Progress bar across scenes
            LinearProgressIndicator(
                progress = { (safeIndex + 1).toFloat() / scenes.size.coerceAtLeast(1).toFloat() },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                color = CampusPurple,
                trackColor = BadgeLavenderBg,
            )

            // Playback controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onSelectIndex((safeIndex - 1).coerceAtLeast(0)) },
                        enabled = safeIndex > 0,
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous scene")
                    }
                    Button(
                        onClick = onTogglePlay,
                        colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("explainer_play_button"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause explainer" else "Play explainer",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isPlaying) "Pause" else "Play")
                    }
                    Spacer(Modifier.width(6.dp))
                    if (isPlaying || isSpeakingThis || isSynthesizingThis) {
                        OutlinedButton(
                            onClick = onStop,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("explainer_stop_button"),
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Stop", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Stop", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    IconButton(
                        onClick = { onSelectIndex((safeIndex + 1).coerceAtMost(scenes.lastIndex)) },
                        enabled = safeIndex < scenes.lastIndex,
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next scene")
                    }
                }
            }

            // Active scene narration caption + optional AI scene image generator
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = CampusPurple, modifier = Modifier.size(16.dp))
                        Text("Voiceover Script", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = CampusPurple)
                    }
                    Text(scene.narration, style = MaterialTheme.typography.bodySmall)
                }
            }

            OutlinedButton(
                onClick = { onGenerateSceneVisual(safeIndex) },
                enabled = !isGeneratingSceneImage,
                modifier = Modifier.fillMaxWidth().testTag("explainer_gen_scene_image_button"),
            ) {
                if (isGeneratingSceneImage) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CampusPurple)
                    Spacer(Modifier.width(8.dp))
                    Text("Generating scene visual (30–60s)…")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = CampusPurple)
                    Spacer(Modifier.width(6.dp))
                    Text(if (scene.imageBitmap == null) "Generate AI Visual for Scene ${safeIndex + 1}" else "Regenerate Scene Visual")
                }
            }
        }
    }
}
