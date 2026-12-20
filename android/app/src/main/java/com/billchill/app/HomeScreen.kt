package com.billchill.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billchill.core.Money
import com.billchill.core.clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val DAY = DateTimeFormatter.ofPattern("d MMM")

@Composable
fun HomeScreen(go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val m = AppModel
    val s = m.status()
    val used = s.unitsSoFar
    val habitNight = m.unitsPerNight(m.habit)
    val habitEnd = m.projection(m.habit)
    val plan = m.lastPlan
    val ac by m.ac.state.collectAsState()
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) Bedtime.show(ctx) }
    LaunchedEffect(m.bedtime, m.bedtimeNudge) { Bedtime.schedule(ctx) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top bar: the home's state, like the remote's "Toshiba AC" pill.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.shadow(1.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(if (used > m.limitUnits) Over else Safe))
                Text("  BillChill · ${m.scheme.name.substringBefore(" ·")}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("Offline · on this phone", fontSize = 11.sp, color = Grey)
        }

        if (m.cycleOver) Panel(background = Highlight) {
            Label("This cycle has ended")
            Text("New bill? Start the new cycle with its meter reading.", fontSize = 14.sp)
            Text("Start the new cycle", color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp).clickable { go(Screen.Setup) })
        }
        if (m.isSample) Panel(background = Highlight) {
            Label("Sample home")
            Text("These numbers are made up so you can try the app.", fontSize = 14.sp)
            Text("Set up my home", color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp).clickable { go(Screen.Setup) })
        }

        // The LCD: units this cycle.
        Lcd {
            Row(verticalAlignment = Alignment.Bottom) {
                Segments("%d".format(used.roundToInt()), 64.dp)
                Text(" / ${m.limitUnits.roundToInt()} ${m.scheme.limitWord}", color = LcdInk, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(bottom = 6.dp))
                Spacer(Modifier.weight(1f))
                LevelBars(((used / m.limitUnits) * 5).roundToInt().coerceIn(0, 5), over = used > m.limitUnits)
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(LcdInk.copy(alpha = 0.25f)))
            Row(Modifier.padding(top = 8.dp)) {
                Text("DAY ${s.dayOfCycle}/${s.cycleDays}", color = LcdInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                val cross = Money.crossingDay(s, m.baseDailyUnits + habitNight)
                Text(
                    cross?.let { "AT THIS PACE: OVER ON ${LocalDate.ofEpochDay(m.cycleStartEpochDay + it - 1).format(DAY).uppercase()}" } ?: "${s.daysLeft} DAYS LEFT",
                    color = LcdInk, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                )
            }
        }

        // Keys.
        KeyRow {
            RoundKey("❝", "Ask") { go(Screen.Ask) }
            RoundKey("▦", "Scan meter") { go(Screen.Scan) }
            RoundKey("\u26A1\uFE0E", "Watt Check") { go(Screen.Watt) }
        }
        KeyRow {
            RoundKey("\u2744\uFE0E", "AC remote", lit = ac.received > 0) { go(Screen.Ac) }
            RoundKey("☾", "Nudge now") {
                if (android.os.Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    askNotify.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                else Bedtime.show(ctx)
            }
            RoundKey("\u2699\uFE0E", "Settings") { go(Screen.Settings) }
        }

        // What the usual night costs, in units and rupees, and what tonight can afford.
        Panel {
            Label("If the AC runs like now · ${m.habit.setpointC}°C until ${clock(m.habit.offMinutes)}")
            Text("Heading for ${habitEnd.roundToInt()} units", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                color = if (habitEnd > m.limitUnits) Over else Safe, modifier = Modifier.padding(top = 4.dp))
            if (habitEnd > m.limitUnits) Text("${(habitEnd - m.limitUnits).roundToInt()} units over. ${m.scheme.overNote}".trim(), fontSize = 14.sp)
            m.rupees(habitEnd)?.let { r ->
                Text("About ₹${r.roundToInt()} this bill" + (if (m.isSample && m.schemeId != "tn") " (sample price ₹6 a unit)" else ""),
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
            }
            Text("Tonight's AC budget: ${"%.1f".format(Money.nightlyBudget(s))} units · usual night ${"%.1f".format(habitNight)}",
                fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
            Text(
                (if (m.curve.size >= 2) "AC watts measured with Watt Check. " else "AC watts estimated from its rating until Watt Check measures it. ") +
                    when {
                        m.learnedBase != null -> "Everything else: ${"%.1f".format(m.baseDailyUnits)} units a day, learned from your meter."
                        m.isSample -> "Everything else: ${"%.1f".format(m.baseDailyUnits)} units a day (sample, the CEEW figure)."
                        else -> "Everything else: ${"%.1f".format(m.baseDailyUnits)} units a day from CEEW smart-meter data, until two scans on different days replace it."
                    },
                fontSize = 12.sp, color = Grey, modifier = Modifier.padding(top = 6.dp),
            )
        }

        if (plan != null) Panel(Modifier.clickable { go(Screen.Ac) }) {
            Label("Tonight's plan")
            Text("${plan.plan.setpointC}°C" + (if (plan.plan.sleepRamp) " · sleep" else "") + " · off ${clock(plan.plan.offMinutes)}",
                fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Ends the cycle at ${plan.projectedUnits.roundToInt()} · ${plan.marginUnits.roundToInt()} under the limit",
                color = if (plan.marginUnits >= 0) Safe else Over, fontWeight = FontWeight.Medium)
        }

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Label("Bedtime nudge")
                    Text("At ${clock((m.bedtime - 15 + 1440) % 1440)} the phone shows tonight's plan with an Apply button.", fontSize = 13.sp, color = Grey)
                }
                Switch(checked = m.bedtimeNudge, onCheckedChange = { m.bedtimeNudge = it; m.save(ctx) },
                    colors = SwitchDefaults.colors(checkedTrackColor = Ink))
            }
        }

        if (m.curve.isNotEmpty()) Panel {
            Label("Your AC, measured")
            m.curve.forEach { Text("${it.setpointC}°C  →  ${it.watts.roundToInt()} W", fontSize = 15.sp) }
        }
        Spacer(Modifier.width(1.dp))
    }
}
