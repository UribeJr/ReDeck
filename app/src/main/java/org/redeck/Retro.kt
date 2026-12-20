package org.redeck

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp

internal val RetroCream = Color(0xFFF7F4E7)
internal val RetroNavy = Color(0xFF142444)
internal val RetroBlue = Color(0xFF1644D6)
internal val RetroOrange = Color(0xFFF64B23)
internal val RetroGold = Color(0xFFFFB62B)

@Composable
internal fun RetroStripes() {
    Canvas(Modifier.size(90.dp, 18.dp)) {
        val stripe = Path().apply {
            moveTo(0f, size.height)
            lineTo(size.width * .17f, 0f)
            lineTo(size.width * .37f, 0f)
            lineTo(size.width * .2f, size.height)
            close()
        }
        drawPath(stripe, RetroBlue)
        translate(left = size.width * .315f) { drawPath(stripe, RetroOrange) }
        translate(left = size.width * .63f) { drawPath(stripe, RetroGold) }
    }
}

@Composable
internal fun RetroShelf(modifier: Modifier) {
    Canvas(modifier) {
        val floor = size.height - 38.dp.toPx()
        val step = 8.dp.toPx()
        val dots = RetroNavy.copy(alpha = .2f)
        for (row in 4..(floor / step).toInt()) {
            for (col in 0..(size.width / step).toInt()) {
                drawCircle(dots, .75.dp.toPx(), Offset(col * step, row * step))
            }
        }
        drawRect(Color(0xFFE5E1D5), Offset(0f, floor), Size(size.width, size.height - floor))
    }
}

// Match the 240 × 280 label coordinates used by the other cartridge faces.
// The shell changes color on focus, leaving imported artwork untouched.
@Composable
internal fun BoxScope.RetroShell(focused: Boolean, custom: Color? = null) {
    Canvas(Modifier.matchParentSize()) {
        val body = custom ?: if (focused) RetroBlue else Color(0xFFD6D3C9)
        val rim = if (focused) RetroNavy else Color(0xFF77776F)
        val mark = if (focused || custom != null) Color.White else Color(0xFF464D60)
        scale(size.width / 240, size.height / 280, pivot = Offset.Zero) {
            val face = Path().apply {
                moveTo(12f, 1f)
                lineTo(208f, 1f)
                lineTo(239f, 32f)
                lineTo(239f, 269f)
                quadraticTo(239f, 279f, 229f, 279f)
                lineTo(11f, 279f)
                quadraticTo(1f, 279f, 1f, 269f)
                lineTo(1f, 12f)
                quadraticTo(1f, 1f, 12f, 1f)
                close()
            }
            translate(top = 6f) { drawPath(face, rim) }
            drawPath(face, body)
            drawPath(face, rim, style = Stroke(2.5f))
            drawRoundRect(rim, Offset(11f, 36f), Size(218f, 218f), CornerRadius(8f))
            drawRoundRect(RetroCream, Offset(14f, 39f), Size(212f, 212f), CornerRadius(5f))
            for (x in listOf(22f, 158f)) {
                for (y in listOf(12f, 19f, 26f)) {
                    drawRoundRect(Color.White.copy(.5f), Offset(x, y + 1.5f), Size(56f, 5f), CornerRadius(3f))
                    drawRoundRect(rim.copy(.84f), Offset(x, y), Size(56f, 5f), CornerRadius(3f))
                }
            }
            for (y in listOf(20f, 14f, 8f)) {
                val layer = Path().apply {
                    moveTo(106f, y + 7f)
                    lineTo(120f, y)
                    lineTo(134f, y + 7f)
                    lineTo(120f, y + 14f)
                    close()
                }
                drawPath(layer, body, style = Stroke(4f))
                drawPath(layer, mark)
            }
            drawPath(Path().apply {
                moveTo(111f, 262f)
                lineTo(129f, 262f)
                lineTo(120f, 271f)
                close()
            }, mark)
            for (x in listOf(17f, 223f)) {
                drawCircle(rim, 4.5f, Offset(x, 266f))
                drawLine(body, Offset(x - 2.5f, 266f), Offset(x + 2.5f, 266f), 1.5f)
            }
        }
    }
}
