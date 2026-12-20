package com.billchill.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billchill.core.clock
import com.billchill.core.Money
import kotlin.math.roundToInt

@Composable
fun HomeScreen(go: (Screen) -> Unit) {
    val s = AppModel.status()
    val used = s.unitsSoFar
    val habitEnd = AppModel.projection(AppModel.habit)
    val plan = AppModel.lastPlan
    val ac by AppModel.ac.state.collectAsState()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Title("BillChill")
                Text("Runs on this phone. Works offline.", color = Grey, fontSize = 13.sp)
            }
            TextButton(onClick = { go(Screen.Settings) }) { Text("Settings", color = Grey) }
        }
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val askNotify = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok -> if (ok) Bedtime.show(ctx) }
        androidx.compose.runtime.LaunchedEffect(AppModel.bedtime, AppModel.bedtimeNudge) { Bedtime.schedule(ctx) }

        Panel {
            Label("Bedtime nudge")
            Text("At ${clock((AppModel.bedtime - 15 + 1440) % 1440)} the phone shows tonight's plan with an Apply button.", fontSize = 13.sp, color = Grey)
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Switch(checked = AppModel.bedtimeNudge, onCheckedChange = { AppModel.bedtimeNudge = it; AppModel.save(ctx) })
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    if (android.os.Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                        askNotify.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    else Bedtime.show(ctx)
                }) { Text("Show tonight's nudge now", color = Ink, fontWeight = FontWeight.SemiBold) }
            }
        }

        if (AppModel.isSample) Panel(background = Highlight) {
            Label("Sample home")
            Text("These numbers are made up so you can try the app.", fontSize = 14.sp)
            TextButton(onClick = { go(Screen.Setup) }) { Text("Set up my home", color = Ink, fontWeight = FontWeight.SemiBold) }
        }

        Panel {
            Label("${AppModel.scheme.name} · this cycle")
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${used.roundToInt()}", fontSize = 44.sp, fontWeight = FontWeight.SemiBold)
                Text("  of ${AppModel.limitUnits.roundToInt()} ${AppModel.scheme.limitWord}", color = Grey, modifier = Modifier.padding(bottom = 9.dp))
            }
            LinearProgressIndicator(
                progress = { (used / AppModel.limitUnits).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                color = if (used > AppModel.limitUnits) Over else Safe, trackColor = Line,
            )
            Spacer(Modifier.height(6.dp))
            Text("Day ${s.dayOfCycle} of ${s.cycleDays} · ${s.daysLeft} days left", color = Grey, fontSize = 13.sp)
        }

        Panel(background = if (habitEnd > AppModel.limitUnits) Highlight else androidx.compose.ui.graphics.Color.White) {
            Label("If the AC runs like now")
            Text(
                "${AppModel.habit.setpointC}°C until ${clock(AppModel.habit.offMinutes)} every night",
                color = Grey, fontSize = 13.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Heading for ${habitEnd.roundToInt()} units",
                fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
                color = if (habitEnd > AppModel.limitUnits) Over else Safe,
            )
            if (habitEnd > AppModel.limitUnits) Text(
                "That is ${(habitEnd - AppModel.limitUnits).roundToInt()} units over. ${AppModel.scheme.overNote}".trim(),
                fontSize = 13.sp, color = Ink,
            )
            val perDay = AppModel.baseDailyUnits + AppModel.unitsPerNight(AppModel.habit)
            Money.crossingDay(s, perDay)?.let { d ->
                val date = java.time.LocalDate.ofEpochDay(AppModel.cycleStartEpochDay + d - 1)
                Text("At this pace you cross ${AppModel.limitUnits.roundToInt()} on ${date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM"))}.",
                    fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Over)
            }
            AppModel.rupees(habitEnd)?.let { r ->
                Text("About ₹${r.roundToInt()} this bill" + (if (AppModel.isSample && AppModel.schemeId != "tn") " (sample price ₹6 a unit)" else "") + ".",
                    fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Text("Tonight's AC budget: ${"%.1f".format(Money.nightlyBudget(s))} units. The usual night uses ${"%.1f".format(AppModel.unitsPerNight(AppModel.habit))}.",
                fontSize = 13.sp, color = Ink)
            Text(
                if (AppModel.curve.size >= 2) "Using your AC's measured watts (Watt Check)."
                else "Estimated from the AC's rating. Run Watt Check for real numbers.",
                fontSize = 12.sp, color = Grey,
            )
            val base = "%.1f".format(AppModel.baseDailyUnits)
            Text(
                when {
                    AppModel.learnedBase != null -> "Everything else: $base units a day, learned from your meter readings."
                    AppModel.isSample -> "Everything else: $base units a day (sample, from the CEEW figure)."
                    else -> "Everything else: $base units a day, the typical no-AC day in 84 UP homes (CEEW smart meters), until your own scans on two days replace it."
                },
                fontSize = 12.sp, color = Grey,
            )
            if (plan != null) {
                Spacer(Modifier.height(8.dp))
                Label("With tonight's plan")
                Text(
                    "Ends at ${plan.projectedUnits.roundToInt()} units · ${plan.marginUnits.roundToInt()} under the limit",
                    fontSize = 16.sp, fontWeight = FontWeight.Medium, color = if (plan.marginUnits >= 0) Safe else Over,
                )
            }
        }

        Button(
            onClick = { go(Screen.Ask) }, modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Ink),
        ) { Text("Plan tonight's AC", fontSize = 16.sp) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { go(Screen.Scan) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Scan meter", color = Ink) }
            OutlinedButton(onClick = { go(Screen.Watt) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Watt Check", color = Ink) }
        }

        Panel(Modifier.clickable { go(Screen.Ac) }) {
            Label(if (AppModel.acIsSimulated) "Simulated AC" else "AC over IR")
            Text(
                if (ac.received == 0) "Waiting for a plan"
                else "${ac.setpointC}°C" + (if (ac.sleep) " · SLEEP" else "") + (ac.offMinutes?.let { " · OFF ${clock(it)}" } ?: ""),
                fontSize = 18.sp, fontWeight = FontWeight.Medium,
            )
            Text("This phone has no IR blaster, so the AC is simulated. On an IR phone the same plan goes to the real AC.", fontSize = 12.sp, color = Grey)
        }
        if (AppModel.curve.isNotEmpty()) Panel {
            Label("Your AC, measured")
            AppModel.curve.forEach { Text("${it.setpointC}°C  →  ${it.watts.roundToInt()} W", fontSize = 15.sp) }
        }
    }
}
