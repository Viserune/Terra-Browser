package com.terra.browser.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.liquidkit.LiquidKitSymbol
import kotlin.math.roundToInt

internal data class OverviewPagePose(val bounds: Rect, val cornerDp: Float, val progress: Float)

internal enum class OverviewForeground { Page, MovingCard, Grid }

internal fun overviewForeground(open: Boolean, progress: Float, manipulatingCard: Boolean): OverviewForeground = when {
    manipulatingCard -> OverviewForeground.MovingCard
    open && progress >= 0.994f -> OverviewForeground.Grid
    !open && progress <= 0.003f -> OverviewForeground.Page
    else -> OverviewForeground.MovingCard
}

internal fun overviewPageBounds(full: Rect, card: Rect, progress: Float): Rect {
    val t = progress.coerceIn(0f, 1f)
    val left = lerp(full.left, card.left, t)
    val top = lerp(full.top, card.top, t)
    // In the Safari recording, height leads horizontal travel by about two percent at mid-flight.
    val height = lerp(full.height, card.height, t + 0.09f * t * (1f - t))
    return Rect(left, top, lerp(full.right, card.right, t), top + height)
}

internal fun overviewPageCorner(progress: Float, end: Float): Float {
    val t = progress.coerceIn(0f, 1f)
    return lerp(48f, end, t) * (t / 0.045f).coerceIn(0f, 1f)
}

private data class CroppedPageOutline(val height: Float, val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(Rect(0f, 0f, size.width, height), CornerRadius(radius)))
}

// The page is laid out at its normal width. Only its layer transform and crop follow the finger or spring.
internal fun Modifier.overviewPageLayer(
    aspect: Float,
    pose: () -> OverviewPagePose,
    alpha: () -> Float = { 1f },
    elevation: (OverviewPagePose) -> Float = { it.progress * 4f },
): Modifier = fillMaxSize()
    .layout { measurable, constraints ->
        val pageHeight = maxOf(constraints.maxHeight, (constraints.maxWidth / aspect).roundToInt())
        val page = measurable.measure(Constraints.fixed(constraints.maxWidth, pageHeight))
        layout(constraints.maxWidth, constraints.maxHeight) { page.place(0, 0) }
    }
    .graphicsLayer {
        val frame = pose()
        applyOverviewPose(frame, elevation(frame))
        this.alpha = alpha()
    }

internal fun GraphicsLayerScope.applyOverviewPose(frame: OverviewPagePose, elevationDp: Float = frame.progress * 4f) {
    if (size.isEmpty()) return
    val rect = frame.bounds
    val scale = (rect.width / size.width).coerceAtLeast(0.001f)
    transformOrigin = TransformOrigin(0f, 0f)
    translationX = rect.left
    translationY = rect.top
    scaleX = scale
    scaleY = scale
    clip = true
    shape = CroppedPageOutline((rect.height / scale).coerceIn(1f, size.height), frame.cornerDp.dp.toPx() / scale)
    shadowElevation = elevationDp.dp.toPx() / scale
}

@Composable
internal fun Modifier.overviewGridMotion(progress: () -> Float): Modifier {
    val latestProgress by rememberUpdatedState(progress)
    val gridLayer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val sampling = 0.5f
    val blur = remember(density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) List(25) { step ->
            val radius = with(density) { (0.75f * step * sampling).dp.toPx() }
            if (step == 0) null else BlurEffect(radius, radius, TileMode.Clamp)
        } else emptyList()
    }
    val useLayer by remember { derivedStateOf { latestProgress() < 0.94f } }
    return graphicsLayer {
        val p = ((latestProgress() - 0.02f) / 0.98f).coerceIn(0f, 1f)
        scaleX = lerp(0.83f, 1f, p)
        scaleY = scaleX
        alpha = p * lerp(0.80f, 1f, p)
        // The translucent grid is a single texture here. Its text returns to display resolution at rest.
        compositingStrategy = if (useLayer) CompositingStrategy.ModulateAlpha else CompositingStrategy.Auto
        if (blur.isNotEmpty()) {
            gridLayer.renderEffect = blur[(blur.lastIndex * (1f - p)).roundToInt()]
        }
    }.drawWithContent {
        if (useLayer && size.width >= 2f && size.height >= 2f) {
            val pixels = IntSize((size.width * sampling).roundToInt(), (size.height * sampling).roundToInt())
            val sx = pixels.width / size.width
            val sy = pixels.height / size.height
            gridLayer.record(size = pixels) {
                scale(sx, sy, Offset.Zero) { this@drawWithContent.drawContent() }
            }
            scale(1f / sx, 1f / sy, Offset.Zero) { drawLayer(gridLayer) }
        } else drawContent()
    }
}

@Composable
internal fun OverviewCloseButtonFace(dark: Boolean, modifier: Modifier) {
    Box(
        modifier.background(if (dark) Color(0xDB343438) else Color(0xD9FFFFFF), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        TerraSymbolIcon(
            symbol = LiquidKitSymbol.Close,
            tint = if (dark) Color(0xFFF2F2F7) else Color(0xFF65666C),
            modifier = Modifier.size(12.dp),
        )
    }
}
