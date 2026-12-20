package com.billchill.app

import kotlin.math.roundToInt

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billchill.core.clock
import kotlinx.coroutines.delay

@Composable
fun AcScreen(go: (Screen) -> Unit) {
    val ac by AppModel.ac.state.collectAsState()
    val flash = remember { Animatable(0f) }
    LaunchedEffect(ac.received) {
        if (ac.received == 0) return@LaunchedEffect
        val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 250)
        flash.snapTo(1f); flash.animateTo(0f, tween(900))
        delay(400); tone.release()
    }
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Label(if (AppModel.acIsSimulated) "Simulated AC" else "AC over IR")
        Title(if (ac.received == 0) "Waiting for a plan" else "Plan received")
        BoxWithConstraints(Modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
            val bw = maxWidth; val bh = maxHeight
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                // indoor unit body
                drawRoundRect(Color.White, Offset(0f, h * 0.1f), Size(w, h * 0.62f), CornerRadius(28f))
                drawRoundRect(Line, Offset(0f, h * 0.1f), Size(w, h * 0.62f), CornerRadius(28f), style = Stroke(3f))
                // vent
                drawRoundRect(Color(0xFFF1EFEA), Offset(w * 0.05f, h * 0.6f), Size(w * 0.9f, h * 0.07f), CornerRadius(12f))
                // LCD
                val lcd = Color(0xFFEAF3EE).copy(alpha = 1f)
                drawRoundRect(lcd, Offset(w * 0.64f, h * 0.2f), Size(w * 0.3f, h * 0.3f), CornerRadius(14f))
                drawRoundRect(Safe.copy(alpha = flash.value * 0.5f), Offset(w * 0.64f, h * 0.2f), Size(w * 0.3f, h * 0.3f), CornerRadius(14f))
                // airflow
                for (i in 0..2) drawLine(Line, Offset(w * (0.2f + i * 0.25f), h * 0.8f), Offset(w * (0.15f + i * 0.25f), h * 0.97f), 4f)
            }
            // The reading sits inside the LCD drawn above (64% across, 20% down, 30% by 30% of the box).
            Box(
                Modifier.align(Alignment.TopStart).offset(x = bw * 0.64f, y = bh * 0.2f).size(bw * 0.3f, bh * 0.3f),
                contentAlignment = Alignment.Center,
            ) {
                Text("${ac.setpointC}°", fontSize = 26.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Ink)
            }
            Text(
                "SPLIT AC · 2 TON", fontSize = 10.sp, color = Grey, letterSpacing = 2.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 30.dp),
            )
        }
        Panel {
            Row2("Setpoint", "${ac.setpointC}°C")
            Row2("Sleep mode", if (ac.sleep) "On (+1°C after 1 h, +2°C after 2 h)" else "Off")
            Row2("Off timer", ac.offMinutes?.let { clock(it) } ?: "None")
        }
        AppModel.lastPlan?.let {
            Text(
                "This plan uses about ${"%.1f".format(it.acUnitsPerNight)} units a night and ends the cycle at " +
                    "${it.projectedUnits.roundToInt()} of ${AppModel.limitUnits.roundToInt()} units.",
                color = Grey, fontSize = 14.sp,
            )
        }
        Text(
            if (AppModel.acIsSimulated) "Simulated: this phone has no IR blaster. On a phone with one, like the iQOO 16, the same plan is sent to the real AC over IR."
            else "Sent over IR using the Hitachi AC1 protocol. York's own protocol is not confirmed, so the AC may ignore it.",
            color = Grey, fontSize = 12.sp,
        )
        AppModel.lastPlan?.let { r ->
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val lang = AppModel.speakLang
            val words = com.billchill.core.PlanWords.say(r.plan, AppModel.limitUnits.roundToInt(), lang)
            Text(words, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.OutlinedButton(onClick = { Speaker.say(ctx, words, lang) }, modifier = Modifier.weight(1f)) { Text("Read aloud", color = Ink) }
                androidx.compose.material3.OutlinedButton(onClick = {
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(android.content.Intent.EXTRA_TEXT, "BillChill · $words")
                    ctx.startActivity(android.content.Intent.createChooser(send, "Share tonight's AC plan"))
                }, modifier = Modifier.weight(1f)) { Text("Share with family", color = Ink) }
            }
            Speaker.status?.let { Text(it, color = Grey, fontSize = 12.sp) }
        }
        Button(onClick = { go(Screen.Home) }, colors = ButtonDefaults.buttonColors(containerColor = Ink), modifier = Modifier.fillMaxWidth()) {
            Text("Back to home")
        }
    }
}

@Composable
fun Row2(k: String, v: String) = androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
    Text(k, color = Grey, modifier = Modifier.weight(1f), fontSize = 14.sp)
    Text(v, fontSize = 14.sp, fontWeight = FontWeight.Medium)
}
