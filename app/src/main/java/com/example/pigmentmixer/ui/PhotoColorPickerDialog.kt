package com.example.pigmentmixer.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Загружает фото из галереи с уменьшением размера и учётом поворота (EXIF), в цветовом пространстве sRGB. */
fun loadBitmapForSampling(context: Context, uri: Uri, maxSide: Int = 1600): Bitmap? {
    return try {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
        }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val orientation = try {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }
        if (matrix.isIdentity) {
            bitmap
        } else {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }
}

/** Среднее значение цвета в небольшой области вокруг точки (fx, fy — доли от размера фото). */
private fun sampleAverage(bitmap: Bitmap, fx: Float, fy: Float): Triple<Int, Int, Int> {
    val cx = (fx * (bitmap.width - 1)).roundToInt().coerceIn(0, bitmap.width - 1)
    val cy = (fy * (bitmap.height - 1)).roundToInt().coerceIn(0, bitmap.height - 1)
    val radius = max(3, (min(bitmap.width, bitmap.height) * 0.015f).roundToInt())

    val x0 = max(0, cx - radius)
    val y0 = max(0, cy - radius)
    val x1 = min(bitmap.width - 1, cx + radius)
    val y1 = min(bitmap.height - 1, cy + radius)
    val w = x1 - x0 + 1
    val h = y1 - y0 + 1

    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, x0, y0, w, h)

    var sumR = 0L
    var sumG = 0L
    var sumB = 0L
    for (p in pixels) {
        sumR += (p shr 16) and 0xFF
        sumG += (p shr 8) and 0xFF
        sumB += p and 0xFF
    }
    val n = pixels.size
    return Triple((sumR / n).toInt(), (sumG / n).toInt(), (sumB / n).toInt())
}

/** Коррекция по белому, как при калибровке камерой: белый участок приводится к 245. */
private fun applyWhiteReference(
    rgb: Triple<Int, Int, Int>,
    white: Triple<Int, Int, Int>?
): Triple<Int, Int, Int> {
    if (white == null) return rgb
    val target = 245.0
    fun fix(value: Int, whiteValue: Int): Int =
        (value * target / whiteValue.coerceAtLeast(10)).roundToInt().coerceIn(0, 255)
    return Triple(
        fix(rgb.first, white.first),
        fix(rgb.second, white.second),
        fix(rgb.third, white.third)
    )
}

@Composable
fun PhotoColorPickerDialog(
    bitmap: Bitmap,
    title: String,
    onUse: (Triple<Int, Int, Int>) -> Unit,
    onDismiss: () -> Unit
) {
    var colorPoint by remember { mutableStateOf<Offset?>(null) }
    var whitePoint by remember { mutableStateOf<Offset?>(null) }
    var selectingWhite by remember { mutableStateOf(false) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    val bw = bitmap.width.toFloat()
    val bh = bitmap.height.toFloat()
    val scale = if (boxSize.width > 0 && boxSize.height > 0) {
        min(boxSize.width / bw, boxSize.height / bh)
    } else {
        1f
    }
    val dispW = bw * scale
    val dispH = bh * scale
    val left = (boxSize.width - dispW) / 2f
    val top = (boxSize.height - dispH) / 2f

    val measured = colorPoint?.let { sampleAverage(bitmap, it.x, it.y) }
    val white = whitePoint?.let { sampleAverage(bitmap, it.x, it.y) }
    val result = measured?.let { applyWhiteReference(it, white) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "Коснитесь фото в точке нужного цвета. Если на фото есть белый лист, " +
                        "выберите «Белое» и коснитесь его: цвета будут скорректированы по белому.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !selectingWhite,
                        onClick = { selectingWhite = false },
                        label = { Text("Цвет") }
                    )
                    FilterChip(
                        selected = selectingWhite,
                        onClick = { selectingWhite = true },
                        label = { Text("Белое") }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .onSizeChanged { boxSize = it }
                        .pointerInput(boxSize, selectingWhite) {
                            detectTapGestures { tap ->
                                if (dispW > 0f && dispH > 0f) {
                                    val fx = (tap.x - left) / dispW
                                    val fy = (tap.y - top) / dispH
                                    if (fx in 0f..1f && fy in 0f..1f) {
                                        if (selectingWhite) {
                                            whitePoint = Offset(fx, fy)
                                        } else {
                                            colorPoint = Offset(fx, fy)
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        fun marker(p: Offset?, color: Color) {
                            if (p == null) return
                            val center = Offset(left + p.x * dispW, top + p.y * dispH)
                            drawCircle(Color.Black, radius = 16f, center = center, style = Stroke(width = 6f))
                            drawCircle(color, radius = 16f, center = center, style = Stroke(width = 3f))
                        }
                        marker(whitePoint, Color(0xFF00E5FF))
                        marker(colorPoint, Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (result != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(result.first, result.second, result.third), CircleShape)
                                .border(1.dp, Color.Gray, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("RGB: ${result.first}, ${result.second}, ${result.third}")
                            if (white != null && measured != null) {
                                Text(
                                    text = "до коррекции: ${measured.first}, ${measured.second}, ${measured.third}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Точка цвета пока не выбрана.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Цвет на фото зависит от освещения и обработки камерой, поэтому точность ниже, " +
                        "чем при съёмке в приложении.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { result?.let(onUse) },
                enabled = result != null
            ) {
                Text("Использовать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
