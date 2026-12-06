package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.R
import kotlin.random.Random

private val MATRIX_CHARS = listOf(
    "0", "1", "ｱ", "ｲ", "ｳ", "ｴ", "ｵ", "ｶ", "ｷ", "ｸ",
    "ｹ", "ｺ", "ｻ", "ｼ", "ｽ", "ｾ", "ｿ", "ﾀ", "ﾁ", "ﾂ",
    "$", "#", "9", "7", "5"
)

private class RainColumn(
    var headRow: Float,
    val speedRowsPerSec: Float,
    val trailLength: Int,
    var seed: Int
)

@Composable
fun MatrixRainScreen(
    modifier: Modifier = Modifier
) {
    var frameNanos by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { nanos ->
                frameNanos = nanos
            }
        }
    }

    val columns = remember {
        val rng = Random(System.currentTimeMillis())
        List(28) {
            RainColumn(
                headRow = rng.nextFloat() * 40f - 20f,
                speedRowsPerSec = 10f + rng.nextFloat() * 14f,
                trailLength = 10 + rng.nextInt(12),
                seed = rng.nextInt(10000)
            )
        }
    }

    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("matrix_rain_fullscreen")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_matrix_rain),
            contentDescription = stringResource(id = R.string.cd_matrix_rain),
            contentScale = ContentScale.Crop,
            alpha = 0.72f,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = frameNanos / 1_000_000_000f
            val colWidth = size.width / columns.size
            val rowHeight = colWidth * 1.18f
            val totalRows = (size.height / rowHeight).toInt() + 4
            textPaint.textSize = colWidth * 0.82f

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                columns.forEachIndexed { colIndex, col ->
                    val currentHead = ((col.headRow + t * col.speedRowsPerSec) % (totalRows + col.trailLength)) - 2f
                    val x = colWidth * (colIndex + 0.5f)
                    val headInt = currentHead.toInt()

                    for (offset in 0..col.trailLength) {
                        val row = headInt - offset
                        if (row in 0..totalRows) {
                            val y = row * rowHeight
                            val charIndex = kotlin.math.abs(col.seed + row * 31 + (t * 8).toInt()) % MATRIX_CHARS.size
                            val glyph = MATRIX_CHARS[charIndex]
                            if (offset == 0) {
                                textPaint.setARGB(255, 210, 255, 220)
                            } else {
                                val alpha = ((1f - offset.toFloat() / col.trailLength) * 235f).toInt().coerceIn(0, 235)
                                textPaint.setARGB(alpha, 0, 255, 90)
                            }
                            native.drawText(glyph, x, y, textPaint)
                        }
                    }
                }
            }
        }
    }
}
