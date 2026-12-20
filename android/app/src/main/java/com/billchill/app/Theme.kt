package com.billchill.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// A remote-control look: light grey body, white cards, dark round keys, one orange LCD.
val Paper = Color(0xFFECEDF0)
val Ink = Color(0xFF1C1D21)
val Grey = Color(0xFF5E6168)
val Line = Color(0xFFD9DBE0)
val Safe = Color(0xFF1F7A52)
val Over = Color(0xFFC2412D)
val Highlight = Color(0xFFFFF1DC)
val LcdLight = Color(0xFFFFB653)
val LcdDark = Color(0xFFF59A28)
val LcdInk = Color(0xFF1E1A14)

@Composable
fun BillChillTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = lightColorScheme(
        primary = Ink, onPrimary = Color.White, secondary = Safe, background = Paper, surface = Color.White,
        onBackground = Ink, onSurface = Ink, error = Over, outline = Line, surfaceVariant = Color.White,
    ),
    shapes = Shapes(small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp)),
    content = content,
)

@Composable
fun Panel(modifier: Modifier = Modifier, background: Color = Color.White, content: @Composable ColumnScope.() -> Unit) =
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = background),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) { Column(Modifier.padding(18.dp), content = content) }

@Composable
fun Label(text: String) = Text(text.uppercase(), fontSize = 11.sp, letterSpacing = 1.2.sp, color = Grey, fontWeight = FontWeight.SemiBold)

@Composable
fun Title(text: String) = Text(text, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)

/** The orange LCD panel of an AC remote. */
@Composable
fun Lcd(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().shadow(2.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp))
        .background(Brush.linearGradient(listOf(LcdLight, LcdDark))).padding(horizontal = 20.dp, vertical = 16.dp),
    content = content,
)

/** A round dark key with its label underneath, like an AC remote's buttons. */
@Composable
fun RoundKey(glyph: String, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, lit: Boolean = false, onClick: () -> Unit) =
    Column(
        modifier.alpha(if (enabled) 1f else 0.35f).clip(RoundedCornerShape(16.dp)).clickable(enabled = enabled, onClick = onClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(64.dp).shadow(3.dp, CircleShape).clip(CircleShape).background(Ink),
            contentAlignment = Alignment.Center,
        ) { Text(glyph, fontSize = 24.sp, color = if (lit) LcdLight else Color.White, fontWeight = FontWeight.Bold) }
        Text(label.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Ink, letterSpacing = 0.5.sp,
            textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.padding(top = 6.dp).width(84.dp))
    }

/** A row of keys spread evenly across the width. */
@Composable
fun KeyRow(content: @Composable () -> Unit) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { content() }

/** Level bars, like a remote's fan-speed indicator: [filled] of [total] lit. */
@Composable
fun LevelBars(filled: Int, total: Int = 5, over: Boolean = false, height: Dp = 26.dp) =
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
        for (i in 0 until total) Box(
            Modifier.width(9.dp).height(height * (0.4f + 0.6f * (i + 1) / total)).clip(RoundedCornerShape(2.dp))
                .background(if (i < filled) (if (over) Over else LcdInk) else LcdInk.copy(alpha = 0.18f)),
        )
    }

/**
 * Seven-segment text, drawn: digits, '-', ':', '.', ' ', and '°C'. Each character is a cell 0.55 × height wide.
 * Unlit segments show faintly, as on a real LCD.
 */
@Composable
fun Segments(text: String, height: Dp, color: Color = LcdInk, modifier: Modifier = Modifier) {
    val cells = text.sumOf { cellWidth(it).toDouble() }.toFloat()
    Canvas(modifier.width(height * cells).height(height)) {
        var x = 0f
        for (ch in text) { drawChar(ch, x, size.height, color); x += size.height * cellWidth(ch) }
    }
}

private fun cellWidth(c: Char) = when (c) { ':', '.' -> 0.25f; '°' -> 0.35f; ' ' -> 0.3f; else -> 0.74f }

// Segments a..g: top, top-right, bottom-right, bottom, bottom-left, top-left, middle.
private val DIGITS = mapOf(
    '0' to "abcdef", '1' to "bc", '2' to "abdeg", '3' to "abcdg", '4' to "bcfg", '5' to "acdfg",
    '6' to "acdefg", '7' to "abc", '8' to "abcdefg", '9' to "abcdfg", '-' to "g", 'C' to "adef",
)

private fun DrawScope.drawChar(c: Char, x0: Float, h: Float, color: Color) {
    val t = h * 0.1f; val w = h * 0.48f; val x = x0 + h * 0.1f
    when (c) {
        ':' -> { drawCircle(color, t * 0.55f, Offset(x0 + h * 0.12f, h * 0.32f)); drawCircle(color, t * 0.55f, Offset(x0 + h * 0.12f, h * 0.7f)); return }
        '.' -> { drawCircle(color, t * 0.55f, Offset(x0 + h * 0.12f, h * 0.94f)); return }
        '°' -> { drawCircle(color, h * 0.09f, Offset(x0 + h * 0.15f, h * 0.14f), style = Stroke(t * 0.6f)); return }
        ' ' -> return
    }
    val on = DIGITS[c] ?: return
    fun seg(id: Char, x1: Float, y1: Float, x2: Float, y2: Float) {
        val a = if (id in on) color else color.copy(alpha = 0.06f)
        val p = Path()
        if (y1 == y2) { // horizontal, pointed ends
            p.moveTo(x1, y1); p.lineTo(x1 + t / 2, y1 - t / 2); p.lineTo(x2 - t / 2, y1 - t / 2); p.lineTo(x2, y1)
            p.lineTo(x2 - t / 2, y1 + t / 2); p.lineTo(x1 + t / 2, y1 + t / 2); p.close()
        } else { // vertical
            p.moveTo(x1, y1); p.lineTo(x1 + t / 2, y1 + t / 2); p.lineTo(x1 + t / 2, y2 - t / 2); p.lineTo(x1, y2)
            p.lineTo(x1 - t / 2, y2 - t / 2); p.lineTo(x1 - t / 2, y1 + t / 2); p.close()
        }
        drawPath(p, a)
    }
    val g = t * 0.15f; val top = t / 2; val mid = h / 2; val bot = h - t / 2
    seg('a', x + g, top, x + w - g, top)
    seg('b', x + w, top + g, x + w, mid - g)
    seg('c', x + w, mid + g, x + w, bot - g)
    seg('d', x + g, bot, x + w - g, bot)
    seg('e', x, mid + g, x, bot - g)
    seg('f', x, top + g, x, mid - g)
    seg('g', x + g, mid, x + w - g, mid)
}
