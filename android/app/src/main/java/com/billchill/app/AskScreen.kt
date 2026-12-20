package com.billchill.app

import com.billchill.core.Calculator
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.billchill.core.PlanResult
import com.billchill.core.clock
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val examples = listOf(
    "Free bill chahiye, par neend kharab nahi honi chahiye",
    "Amma ku kulirudhu",
    "4 gantege off maadi",
)

@Composable
fun AskScreen(go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<AgentResult?>(null) }
    var busy by remember { mutableStateOf(false) }

    val recognizer = remember {
        if (SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx)) SpeechRecognizer.createOnDeviceSpeechRecognizer(ctx)
        else if (SpeechRecognizer.isRecognitionAvailable(ctx)) SpeechRecognizer.createSpeechRecognizer(ctx) else null
    }
    DisposableEffect(Unit) { onDispose { recognizer?.destroy() } }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    fun listen() {
        val r = recognizer ?: return
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            micPermission.launch(Manifest.permission.RECORD_AUDIO); return
        }
        r.setRecognitionListener(object : RecognitionListener {
            override fun onResults(b: Bundle?) {
                listening = false
                b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { text = it }
            }
            override fun onPartialResults(b: Bundle?) {
                b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }?.let { text = it }
            }
            override fun onError(error: Int) { listening = false }
            override fun onReadyForSpeech(p: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        listening = true
        r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        })
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Label("Ask")
        Title("What do you want tonight?")
        OutlinedTextField(
            value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Speak or type, in Hinglish or English") }, minLines = 2,
        )
        examples.forEach { e -> AssistChip(onClick = { text = e }, label = { Text(e, fontSize = 13.sp) }) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { if (listening) { recognizer?.stopListening(); listening = false } else listen() },
                enabled = recognizer != null, modifier = Modifier.weight(1f).height(50.dp),
            ) { Text(if (listening) "Listening… tap to stop" else "Speak", color = Ink) }
            Button(
                onClick = { busy = true; scope.launch { result = Agent.plan(text, LlmEngine.understander(ctx)); busy = false } },
                enabled = text.isNotBlank() && !busy, modifier = Modifier.weight(1f).height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink),
            ) { Text(if (busy) "Thinking…" else "Plan it") }
        }

        result?.let { r ->
            Panel {
                Label("What happened, step by step")
                Text("Understood by: ${r.understoodBy}", fontSize = 12.sp, color = Grey)
                r.steps.forEachIndexed { i, s ->
                    Text("${i + 1}. ${s.tool}", fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("   ${s.detail}", fontSize = 13.sp, color = Grey)
                }
            }
            r.plans.forEachIndexed { i, p -> PlanCard(p, best = i == 0) { apply(ctx, p, scope, go) } }
            r.fallback?.let { p ->
                val margin = Calculator.SAFETY_MARGIN.roundToInt()
                Text(
                    if (p.marginUnits < 0) "With these wishes no plan ${AppModel.scheme.goal}. The closest goes over by ${(-p.marginUnits).roundToInt()} units."
                    else "With these wishes the closest plan stays only ${p.marginUnits.roundToInt()} units under the limit, inside the $margin-unit safety margin.",
                    color = Over, fontSize = 14.sp,
                )
                r.tradeoff?.let { t ->
                    Text("${AppModel.scheme.goalShort}: ${r.tradeoffNote}.", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    PlanCard(t, best = true) { apply(ctx, t, scope, go) }
                }
                Text(if (p.marginUnits < 0) "Or keep your wishes and go over:" else "Or keep your wishes with almost no room to spare:", fontSize = 14.sp, color = Grey)
                PlanCard(p, best = false) { apply(ctx, p, scope, go) }
            }
        }
    }
}

private fun apply(ctx: android.content.Context, p: PlanResult, scope: kotlinx.coroutines.CoroutineScope, go: (Screen) -> Unit) {
    scope.launch { AppModel.ac.apply(p.plan); AppModel.lastPlan = p; AppModel.save(ctx); go(Screen.Ac) }
}

@Composable
fun PlanCard(r: PlanResult, best: Boolean, onApply: () -> Unit) {
    Panel(background = if (best) Highlight else androidx.compose.ui.graphics.Color.White) {
        if (best) Label("Best fit")
        Lcd(Modifier.padding(vertical = 6.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Segments("%2d".format(r.plan.setpointC), 40.dp)
                Segments("°C", 18.dp)
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                    Text(if (r.plan.sleepRamp) "☾ SLEEP" else "STEADY", color = LcdInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("OFF ${clock(r.plan.offMinutes)}", color = LcdInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
        Text(Agent.explain(r), fontSize = 13.sp, color = Grey)
        val habitEnd = AppModel.projection(AppModel.habit)
        Text(
            "Your usual night: ${habitEnd.roundToInt()} units by the end of the cycle. This plan: ${r.projectedUnits.roundToInt()}, " +
                "${(habitEnd - r.projectedUnits).roundToInt()} fewer.",
            fontSize = 13.sp, fontWeight = FontWeight.Medium,
        )
        val usual = AppModel.rupees(habitEnd); val mine = AppModel.rupees(r.projectedUnits)
        if (usual != null && mine != null && usual - mine >= 1) Text(
            "Saves about ₹${(usual - mine).roundToInt()} this bill (₹${mine.roundToInt()} instead of ₹${usual.roundToInt()}).",
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Safe,
        )
        Text(
            if (r.marginUnits >= 0) "${r.marginUnits.roundToInt()} units under the limit" else "${(-r.marginUnits).roundToInt()} units over",
            color = if (r.marginUnits >= 0) Safe else Over, fontWeight = FontWeight.Medium,
        )
        Button(onClick = onApply, colors = ButtonDefaults.buttonColors(containerColor = Ink), modifier = Modifier.fillMaxWidth()) {
            Text("Apply to AC")
        }
    }
}
