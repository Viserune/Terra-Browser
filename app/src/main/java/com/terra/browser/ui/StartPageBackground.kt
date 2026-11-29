package com.terra.browser.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.AtomicFile
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal val LocalStartBackground = staticCompositionLocalOf<StartBackgroundModel> {
    error("Start page background is missing")
}

internal class StartArtwork(
    val original: ImageBitmap,
    val soft: ImageBitmap,
    val top: Color,
    val bottom: Color,
) {
    fun wantsLightText(dark: Boolean): Boolean = dark || top.compositeOver(Color.White).luminance() < 0.22f
}

internal class StartBackgroundModel(application: Application) : AndroidViewModel(application) {
    private val file = AtomicFile(File(application.filesDir, "start-background.png"))
    private val updates = Mutex()
    var artwork by mutableStateOf<StartArtwork?>(null)
        private set

    init {
        viewModelScope.launch {
            updates.withLock {
                artwork = withContext(Dispatchers.IO) {
                    try {
                        file.openRead().use { BitmapFactory.decodeStream(it) }?.let(::prepareArtwork)
                    } catch (_: IOException) {
                        null
                    }
                }
            }
        }
    }

    fun select(uri: Uri) {
        viewModelScope.launch {
            updates.withLock {
                try {
                    artwork = withContext(Dispatchers.IO) {
                        val image = readPhoto(uri)
                        val result = prepareArtwork(image)
                        val output = file.startWrite()
                        try {
                            if (!image.compress(Bitmap.CompressFormat.PNG, 100, output)) throw IOException()
                            file.finishWrite(output)
                        } catch (e: Throwable) {
                            file.failWrite(output)
                            throw e
                        }
                        result
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    Toast.makeText(getApplication(), "无法读取这张图片，请选择其他照片", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun reset() {
        viewModelScope.launch {
            updates.withLock {
                withContext(Dispatchers.IO) { file.delete() }
                artwork = null
            }
        }
    }

    private fun readPhoto(uri: Uri): Bitmap {
        val resolver = getApplication<Application>().contentResolver
        val limit = 2048
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val ratio = min(1f, limit.toFloat() / maxOf(info.size.width, info.size.height))
                decoder.setTargetSize(maxOf(1, (info.size.width * ratio).roundToInt()),
                    maxOf(1, (info.size.height * ratio).roundToInt()))
                decoder.setTargetColorSpace(android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB))
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException()
        val options = BitmapFactory.Options().apply {
            inSampleSize = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > limit) inSampleSize *= 2
        }
        val photo = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException()
        val orientation = resolver.openInputStream(uri)?.use {
            try { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) } catch (_: IOException) { 1 }
        }
        val matrix = Matrix()
        when (orientation) {
            2 -> matrix.setScale(-1f, 1f)
            3 -> matrix.setRotate(180f)
            4 -> matrix.setScale(1f, -1f)
            5 -> { matrix.setRotate(90f); matrix.postScale(-1f, 1f) }
            6 -> matrix.setRotate(90f)
            7 -> { matrix.setRotate(-90f); matrix.postScale(-1f, 1f) }
            8 -> matrix.setRotate(-90f)
        }
        return if (matrix.isIdentity) photo else Bitmap.createBitmap(photo, 0, 0, photo.width, photo.height, matrix, true)
    }
}

private fun prepareArtwork(photo: Bitmap): StartArtwork {
    val scale = min(1f, 128f / maxOf(photo.width, photo.height))
    val w = maxOf(1, (photo.width * scale).roundToInt())
    val h = maxOf(1, (photo.height * scale).roundToInt())
    val small = Bitmap.createScaledBitmap(photo, w, h, true)
    val pixels = IntArray(w * h)
    small.getPixels(pixels, 0, w, 0, 0, w, h)
    val scratch = IntArray(pixels.size)
    val radius = maxOf(1, (minOf(w, h) * 0.055f).roundToInt())
    fun blurLine(input: IntArray, output: IntArray, offset: Int, step: Int, length: Int) {
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        fun accumulate(index: Int, sign: Int) {
            val c = input[offset + index.coerceIn(0, length - 1) * step]
            a += (c ushr 24) * sign
            r += (c ushr 16 and 255) * sign
            g += (c ushr 8 and 255) * sign
            b += (c and 255) * sign
        }
        for (i in -radius..radius) accumulate(i, 1)
        val n = 2 * radius + 1
        for (i in 0 until length) {
            output[offset + i * step] = android.graphics.Color.argb(a / n, r / n, g / n, b / n)
            accumulate(i - radius, -1)
            accumulate(i + radius + 1, 1)
        }
    }
    repeat(3) {
        for (y in 0 until h) blurLine(pixels, scratch, y * w, 1, w)
        for (x in 0 until w) blurLine(scratch, pixels, x, w, h)
    }
    val soft = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    return StartArtwork(photo.asImageBitmap(), soft.asImageBitmap(),
        Color(soft.getPixel(w / 2, h / 8)), Color(soft.getPixel(w / 2, h * 7 / 8)))
}

@Composable
internal fun StartPageBackdrop(dark: Boolean, blurred: Boolean, modifier: Modifier = Modifier) {
    val artwork = LocalStartBackground.current.artwork
    Canvas(modifier) {
        if (size.width < 1f || size.height < 1f) return@Canvas
        val top = if (dark) Color(0xFF1B191D) else Color(0xFFE8DACF)
        val middle = if (dark) Color(0xFF141519) else Color(0xFFE5DDD7)
        val bottom = if (dark) Color(0xFF101318) else Color(0xFFCCCCD0)
        drawRect(Brush.verticalGradient(0f to top, 0.5f to middle, 0.92f to bottom))
        if (artwork == null) {
            if (!dark) {
                drawRect(Brush.horizontalGradient(0.14f to Color.Transparent, 1f to Color.White.copy(alpha = 0.34f)))
            }
        } else {
            val image = if (blurred) artwork.soft else artwork.original
            val crop = min(image.width / size.width, image.height / size.height)
            val w = (size.width * crop).roundToInt().coerceIn(1, image.width)
            val h = (size.height * crop).roundToInt().coerceIn(1, image.height)
            drawImage(image, srcOffset = IntOffset((image.width - w) / 2, (image.height - h) / 2),
                srcSize = IntSize(w, h), dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.Low)
            if (dark) drawRect(Color.Black.copy(alpha = 0.48f))
            else if (blurred) drawRect(Color.White.copy(alpha = 0.12f))
        }
    }
}
