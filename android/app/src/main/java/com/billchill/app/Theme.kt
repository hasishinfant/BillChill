package com.billchill.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Paper = Color(0xFFFBFAF7)
val Ink = Color(0xFF141414)
val Grey = Color(0xFF6B6B6B)
val Line = Color(0xFFE4E2DC)
val Safe = Color(0xFF2F7D5B)
val Over = Color(0xFFC2412D)
val Highlight = Color(0xFFFFF4C7)

@Composable
fun BillChillTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = lightColorScheme(
        primary = Ink, onPrimary = Paper, secondary = Safe, background = Paper, surface = Color.White,
        onBackground = Ink, onSurface = Ink, error = Over, outline = Line,
    ),
    content = content,
)

@Composable
fun Panel(modifier: Modifier = Modifier, background: Color = Color.White, content: @Composable ColumnScope.() -> Unit) =
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = background),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line),
    ) { Column(Modifier.padding(18.dp), content = content) }

@Composable
fun Label(text: String) = Text(text.uppercase(), fontSize = 11.sp, letterSpacing = 1.sp, color = Grey, fontWeight = FontWeight.Medium)

@Composable
fun Title(text: String) = Text(text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = Ink)
