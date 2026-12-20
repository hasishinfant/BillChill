package com.billchill.app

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
            "Free limit (units)" to mutableStateOf(m.limitUnits.toString()),
            "AC rated power (W)" to mutableStateOf(m.ratedWatts.toString()),
            "Meter constant (imp/kWh)" to mutableStateOf(m.impPerKwh.toString()),
            "Day of billing cycle" to mutableStateOf(m.dayOfCycle.toString()),
            "Meter reading at cycle start (kWh)" to mutableStateOf(m.cycleStartReading.toString()),
            "Latest meter reading (kWh)" to mutableStateOf(m.latestReading.toString()),
            "Non-AC use per day (units)" to mutableStateOf(m.baseDailyUnits.toString()),
            "Bedtime (hour, 24h)" to mutableStateOf((m.bedtime / 60).toString()),
        )
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Title("Your home")
        fields.forEach { (label, state) ->
            var v by state
            OutlinedTextField(
                value = v, onValueChange = { v = it }, label = { Text(label) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(),
            )
        }
        Button(
            onClick = {
                val n = fields.map { it.second.value.toDoubleOrNull() }
                n[0]?.let { m.limitUnits = it }; n[1]?.let { m.ratedWatts = it }; n[2]?.let { m.impPerKwh = it.toInt() }
                n[3]?.let { m.dayOfCycle = it.toInt().coerceIn(1, AppModel.CYCLE_DAYS) }
                n[4]?.let { m.cycleStartReading = it }; n[5]?.let { m.latestReading = it }
                n[6]?.let { m.baseDailyUnits = it }; n[7]?.let { m.bedtime = (it.toInt() % 24) * 60 }
                m.save(ctx); go(Screen.Home)
            },
            modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Ink),
        ) { Text("Save") }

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
