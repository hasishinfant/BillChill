package com.billchill.app

import com.billchill.core.clock
import com.billchill.core.Household
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val m = AppModel
    // Fields are found by name when saving, never by position, so adding one cannot shift the others.
    val fields = remember {
        linkedMapOf(
            CYCLE to mutableStateOf(m.cycleDays.toString()),
            LIMIT to mutableStateOf("%.0f".format(m.limitUnits)),
            RATED to mutableStateOf("%.0f".format(m.ratedWatts)),
            IMP to mutableStateOf(m.impPerKwh.toString()),
            DAYS to mutableStateOf((m.today() - m.cycleStartEpochDay).toString()),
            BILL to mutableStateOf(m.cycleStartReading.toString()),
            NOW to mutableStateOf(m.latestReading.toString()),
            BASE to mutableStateOf(m.baseDailyManual.toString()),
            TEMP to mutableStateOf(m.habitSetpoint.toString()),
            OFF to mutableStateOf(clock(m.habitOff)),
            BED to mutableStateOf(clock(m.bedtime)),
            PRICE to mutableStateOf(m.pricePerUnit?.toString() ?: ""),
        )
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Title("Your home")
        Text("${m.scheme.name}. Change the state with Set up from scratch.", fontSize = 13.sp, color = Grey)
        if (m.isSample) Text("This is the made-up sample home. Saving here turns it into yours.", fontSize = 13.sp, color = Grey)
        fields.forEach { (label, state) ->
            var v by state
            OutlinedTextField(
                value = v, onValueChange = { v = it }, label = { Text(label) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = if (label == OFF || label == BED) KeyboardType.Text else KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Button(
            onClick = {
                fun v(k: String) = fields.getValue(k).value.trim()
                v(CYCLE).toIntOrNull()?.takeIf { it in 7..92 }?.let { m.cycleDays = it }
                v(LIMIT).toDoubleOrNull()?.takeIf { it > 0 }?.let { m.limitUnits = it }
                v(RATED).toDoubleOrNull()?.takeIf { it > 0 }?.let { m.ratedWatts = it }
                v(IMP).toIntOrNull()?.takeIf { it > 0 }?.let { m.impPerKwh = it }
                v(DAYS).toIntOrNull()?.takeIf { it in 0 until m.cycleDays }?.let { m.cycleStartEpochDay = m.today() - it }
                v(BILL).toDoubleOrNull()?.takeIf { it >= 0 }?.let { m.cycleStartReading = it }
                v(NOW).toDoubleOrNull()?.takeIf { it >= m.cycleStartReading && it != m.latestReading }?.let { m.addReading(it) }
                v(BASE).toDoubleOrNull()?.takeIf { it >= 0 }?.let { m.baseDailyManual = it }
                v(TEMP).toIntOrNull()?.takeIf { it in 16..30 }?.let { m.habitSetpoint = it }
                Household.parseClock(v(OFF))?.let { m.habitOff = it }
                Household.parseClock(v(BED))?.let { m.bedtime = it }
                m.pricePerUnit = v(PRICE).toDoubleOrNull()?.takeIf { it > 0 }
                m.isSample = false
                m.save(ctx); go(Screen.Home)
            },
            modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Ink),
        ) { Text("Save") }

        OutlinedButton(onClick = { go(Screen.Setup) }, modifier = Modifier.fillMaxWidth()) { Text("Set up from scratch", color = Ink) }

        // On-device language model
        val scope = rememberCoroutineScope()
        var progress by remember { mutableStateOf<Int?>(null) }
        var error by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(Unit) { LlmEngine.refresh(ctx) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) scope.launch {
                progress = 0; error = null
                error = LlmEngine.import(ctx, uri) { progress = it }
                progress = null; LlmEngine.refresh(ctx)
            }
        }
        Title("On-device model")
        Text("Optional. A small language model (Qwen2.5 0.5B, a .task file) reads each request as a check on the keyword parser, which decides. It stays on this phone.", fontSize = 13.sp)
        Text(LlmEngine.status, fontSize = 13.sp)
        LlmEngine.lastMillis?.let { Text("Last request took ${it} ms.", fontSize = 13.sp) }
        progress?.let { Text("Importing… $it%", fontSize = 13.sp) }
        error?.let { Text(it, fontSize = 13.sp) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = progress == null) { Text("Import model file", color = Ink) }
            if (LlmEngine.installed(ctx)) OutlinedButton(onClick = { LlmEngine.remove(ctx) }) { Text("Remove", color = Ink) }
        }
    }
}

private const val CYCLE = "Billing cycle (days)"
private const val LIMIT = "Limit to stay under (units)"
private const val RATED = "AC rated power (W)"
private const val IMP = "Meter constant (imp/kWh)"
private const val DAYS = "Days since the bill's meter reading"
private const val BILL = "Meter reading on the bill (kWh)"
private const val NOW = "Meter reading now (kWh)"
private const val BASE = "Everything else per day (units), until learned"
private const val TEMP = "Usual AC temperature (°C)"
private const val OFF = "Usual switch-off time"
private const val BED = "Bedtime"
private const val PRICE = "Price per unit above the limit (₹), from your bill"
