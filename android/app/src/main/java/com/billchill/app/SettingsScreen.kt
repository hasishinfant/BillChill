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
    val fields = remember {
        listOf(
            "Billing cycle (days)" to mutableStateOf(m.cycleDays.toString()),
            "Limit to stay under (units)" to mutableStateOf("%.0f".format(m.limitUnits)),
            "AC rated power (W)" to mutableStateOf("%.0f".format(m.ratedWatts)),
            "Meter constant (imp/kWh)" to mutableStateOf(m.impPerKwh.toString()),
            "Days since the bill's meter reading" to mutableStateOf((m.today() - m.cycleStartEpochDay).toString()),
            "Meter reading on the bill (kWh)" to mutableStateOf(m.cycleStartReading.toString()),
            "Meter reading now (kWh)" to mutableStateOf(m.latestReading.toString()),
            "Everything else per day (units), until learned" to mutableStateOf(m.baseDailyManual.toString()),
            "Usual AC temperature (°C)" to mutableStateOf(m.habitSetpoint.toString()),
            "Usual switch-off time" to mutableStateOf(clock(m.habitOff)),
            "Bedtime" to mutableStateOf(clock(m.bedtime)),
            "Price per unit above the limit (₹), from your bill" to mutableStateOf(m.pricePerUnit?.toString() ?: ""),
        )
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Title("Your home")
        Text("${m.scheme.name}. Change the state with Set up from scratch.", fontSize = 13.sp, color = Grey)
        if (m.isSample) Text("This is the made-up sample home. Saving here turns it into yours.", fontSize = 13.sp, color = Grey)
        fields.forEachIndexed { i, (label, state) ->
            var v by state
            OutlinedTextField(
                value = v, onValueChange = { v = it }, label = { Text(label) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = if (i in 9..10) KeyboardType.Text else KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Button(
            onClick = {
                val v = fields.map { it.second.value.trim() }
                v[0].toIntOrNull()?.takeIf { it in 7..92 }?.let { m.cycleDays = it }
                v[1].toDoubleOrNull()?.takeIf { it > 0 }?.let { m.limitUnits = it }
                v[2].toDoubleOrNull()?.takeIf { it > 0 }?.let { m.ratedWatts = it }
                v[3].toIntOrNull()?.takeIf { it > 0 }?.let { m.impPerKwh = it }
                v[4].toIntOrNull()?.takeIf { it in 0 until m.cycleDays }?.let { m.cycleStartEpochDay = m.today() - it }
                v[5].toDoubleOrNull()?.takeIf { it >= 0 }?.let { m.cycleStartReading = it }
                v[6].toDoubleOrNull()?.takeIf { it >= m.cycleStartReading && it != m.latestReading }?.let { m.addReading(it) }
                v[7].toDoubleOrNull()?.takeIf { it >= 0 }?.let { m.baseDailyManual = it }
                v[8].toIntOrNull()?.takeIf { it in 16..30 }?.let { m.habitSetpoint = it }
                Household.parseClock(v[9])?.let { m.habitOff = it }
                Household.parseClock(v[10])?.let { m.bedtime = it }
                m.pricePerUnit = v[11].toDoubleOrNull()?.takeIf { it > 0 }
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
