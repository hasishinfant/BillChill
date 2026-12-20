package com.billchill.app

import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.billchill.core.Energy
import com.billchill.core.PulseDetector
import com.billchill.core.WattPoint
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val COUNT_SECONDS = 60

@Composable
fun WattCheckScreen(go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val camera = rememberCameraPermission()
    var setpoint by remember { mutableIntStateOf(24) }
    var running by remember { mutableStateOf(false) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(0L) }
    var blinks by remember { mutableIntStateOf(0) }
    var watts by remember { mutableStateOf<Double?>(null) }
    var lit by remember { mutableStateOf(false) }
    val trace = remember { mutableStateListOf<Float>() }
    val taps = remember { mutableStateListOf<Long>() }
    val detector = remember { PulseDetector() }
    val main = remember { ContextCompat.getMainExecutor(ctx) }

    val analyzer = remember {
        ImageAnalysis.Analyzer { image ->
            val y = image.planes[0]
            val buf = y.buffer; val rs = y.rowStride; val ps = y.pixelStride
            val cx = image.width / 2; val cy = image.height / 2
            val half = (minOf(image.width, image.height) * 0.04).toInt().coerceAtLeast(6)
            var sum = 0L; var n = 0
            for (yy in cy - half until cy + half step 2) for (xx in cx - half until cx + half step 2) {
                sum += buf.get(yy * rs + xx * ps).toInt() and 0xFF; n++
            }
            val b = sum.toDouble() / n
            val t = SystemClock.elapsedRealtime()
            val blink = detector.feed(t, b)
            val w = detector.watts(AppModel.impPerKwh)
            image.close()
            main.execute {
                trace.add(b.toFloat()); if (trace.size > 120) trace.removeAt(0)
                if (running) { blinks = detector.count; watts = w; if (blink) lit = true }
            }
        }
    }
    LaunchedEffect(lit) { if (lit) { delay(150); lit = false } }
    LaunchedEffect(running) {
        while (running) {
            now = SystemClock.elapsedRealtime()
            if (now - startedAt >= COUNT_SECONDS * 1000) running = false
            delay(200)
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Label("Watt Check")
        Title("What does your AC really use?")
        Text(
            "1. Set the AC to the temperature below with its remote and wait a few minutes.\n" +
                "2. Hold the phone at the meter with the blinking LED inside the circle.\n" +
                "3. Press Start. The camera counts the blinks for $COUNT_SECONDS seconds.",
            color = Grey, fontSize = 14.sp,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { if (setpoint > 16) setpoint-- }) { Text("−", color = Ink) }
            Text("AC at $setpoint°C", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            OutlinedButton(onClick = { if (setpoint < 30) setpoint++ }) { Text("+", color = Ink) }
        }
        Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black)) {
            if (camera) CameraPreview(analyzer, Modifier.fillMaxSize())
            else Text("Camera permission needed", color = Color.White, modifier = Modifier.align(Alignment.Center))
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.08f
                drawCircle(if (lit) Safe else Color.White, r, center, style = Stroke(if (lit) 10f else 5f))
            }
        }
        // brightness trace: the blinks are the spikes
        Canvas(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)) {
            if (trace.size > 1) {
                val lo = trace.min(); val hi = maxOf(trace.max(), lo + 10f)
                val dx = size.width / 119f
                for (i in 1 until trace.size) {
                    val y0 = size.height * (1 - (trace[i - 1] - lo) / (hi - lo)); val y1 = size.height * (1 - (trace[i] - lo) / (hi - lo))
                    drawLine(Ink, Offset((i - 1) * dx, y0), Offset(i * dx, y1), 3f)
                }
            }
        }
        Panel {
            val elapsed = if (startedAt == 0L) 0 else ((if (running) now else now) - startedAt) / 1000
            Row {
                Column(Modifier.weight(1f)) { Label("Blinks"); Text("$blinks", fontSize = 30.sp, fontWeight = FontWeight.SemiBold) }
                Column(Modifier.weight(1f)) { Label("Time"); Text("${elapsed.coerceAtMost(COUNT_SECONDS.toLong())} s", fontSize = 30.sp, fontWeight = FontWeight.SemiBold) }
                Column(Modifier.weight(1.3f)) {
                    Label("AC power")
                    Text(watts?.let { "${it.roundToInt()} W" } ?: "—", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Safe)
                }
            }
            Text("Meter constant: ${AppModel.impPerKwh} imp/kWh (change in Settings)", color = Grey, fontSize = 12.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    detector.reset(); blinks = 0; watts = null; taps.clear()
                    startedAt = SystemClock.elapsedRealtime(); now = startedAt; running = true
                },
                enabled = camera && !running, modifier = Modifier.weight(1f).height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink),
            ) { Text(if (startedAt == 0L) "Start" else "Count again") }
            OutlinedButton(
                onClick = { running = false; watts?.let { AppModel.addWattPoint(WattPoint(setpoint, it)); AppModel.save(ctx); go(Screen.Home) } },
                enabled = watts != null && !running, modifier = Modifier.weight(1f).height(50.dp),
            ) { Text("Save $setpoint°C", color = Ink) }
        }
        // Fallback when the camera can't see the LED: tap on each blink.
        Panel {
            Label("Camera can't see it? Tap on each blink")
            Button(
                onClick = {
                    taps.add(SystemClock.elapsedRealtime())
                    if (taps.size >= 2) watts = Energy.watts(taps.size - 1, AppModel.impPerKwh, (taps.last() - taps.first()) / 1000.0)
                    blinks = taps.size
                },
                modifier = Modifier.fillMaxWidth().height(64.dp), colors = ButtonDefaults.buttonColors(containerColor = Safe),
            ) { Text("Blink", fontSize = 18.sp) }
        }
    }
}
