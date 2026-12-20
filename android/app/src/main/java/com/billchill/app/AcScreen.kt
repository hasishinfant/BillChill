package com.billchill.app

import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billchill.core.PlanWords
import com.billchill.core.clock
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** The AC, shown as its remote: the LCD sets itself when a plan arrives. */
@Composable
fun AcScreen(go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val m = AppModel
    val ac by m.ac.state.collectAsState()
    val flash = remember { Animatable(0f) }
    LaunchedEffect(ac.received) {
        if (ac.received == 0) return@LaunchedEffect
        val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 250)
        flash.snapTo(1f); flash.animateTo(0f, tween(900))
        delay(400); tone.release()
    }
    val plan = m.lastPlan

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.shadow(1.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(if (ac.received > 0) Safe else Grey))
                Text(if (m.acIsSimulated) "  Simulated AC · 2 ton" else "  AC over IR · 2 ton", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
            Spacer(Modifier.weight(1f))
            Text(if (ac.received == 0) "Waiting for a plan" else "Plan received", fontSize = 13.sp, color = Grey)
        }

        Lcd(Modifier.shadow((12 * flash.value).dp, RoundedCornerShape(22.dp))) {
            Row(verticalAlignment = Alignment.Top) {
                Spacer(Modifier.weight(1f))
                Segments(if (ac.received == 0) "--" else "%2d".format(ac.setpointC).replace(' ', '-'), 96.dp)
                Segments("°C", 40.dp, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(LcdInk.copy(alpha = 0.25f)))
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                LcdTag("\u2744\uFE0E COOL", on = ac.received > 0)
                LcdTag("☾ SLEEP", on = ac.sleep)
                Spacer(Modifier.weight(1f))
                Text("OFF ", color = LcdInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Segments(ac.offMinutes?.let { clock(it) } ?: "--:--", 26.dp)
            }
        }

        val r = plan
        if (r != null) {
            Panel {
                Label("Why this setting")
                Text(
                    if (r.plan.sleepRamp) "Starts at ${r.plan.setpointC}°C and warms 1°C after an hour, 2°C after two, then switches off at ${clock(r.plan.offMinutes)}."
                    else "Holds ${r.plan.setpointC}°C, then switches off at ${clock(r.plan.offMinutes)}.",
                    fontSize = 14.sp,
                )
                Text("About ${"%.1f".format(r.acUnitsPerNight)} units a night · the cycle ends at ${r.projectedUnits.roundToInt()} of ${m.limitUnits.roundToInt()}",
                    fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (r.marginUnits >= 0) Safe else Over, modifier = Modifier.padding(top = 6.dp))
                val usual = m.rupees(m.projection(m.habit)); val mine = m.rupees(r.projectedUnits)
                if (usual != null && mine != null && usual - mine >= 1)
                    Text("Saves about ₹${(usual - mine).roundToInt()} this bill", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Safe)
            }
            val lang = m.speakLang
            val words = PlanWords.say(r.plan, m.limitUnits.roundToInt(), lang)
            Panel { Label("In your language"); Text(words, fontSize = 16.sp, fontWeight = FontWeight.Medium) }
            KeyRow {
                RoundKey("\u266A\uFE0E", "Read aloud") { Speaker.say(ctx, words, lang) }
                RoundKey("↗", "Share") {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "BillChill · $words")
                    ctx.startActivity(Intent.createChooser(send, "Share tonight's AC plan"))
                }
                RoundKey("⌂", "Home") { go(Screen.Home) }
            }
            Speaker.status?.let { Text(it, color = Grey, fontSize = 12.sp) }
        } else KeyRow {
            RoundKey("❝", "Ask") { go(Screen.Ask) }
            RoundKey("⌂", "Home") { go(Screen.Home) }
        }

        Text(
            if (m.acIsSimulated) "Simulated: this phone has no IR blaster. On a phone with one, like the iQOO 16, the same plan goes to the real AC over IR."
            else "Sent over IR using the Hitachi AC1 protocol. York's own protocol is not confirmed, so the AC may ignore it.",
            color = Grey, fontSize = 12.sp,
        )
    }
}

@Composable
private fun LcdTag(text: String, on: Boolean) = Text(
    text, color = LcdInk.copy(alpha = if (on) 1f else 0.2f), fontWeight = FontWeight.Bold, fontSize = 13.sp,
    modifier = Modifier.padding(end = 14.dp),
)
