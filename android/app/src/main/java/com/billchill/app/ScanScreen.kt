package com.billchill.app

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.billchill.core.MeterText
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

@OptIn(ExperimentalGetImage::class)
@Composable
fun ScanScreen(go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val camera = rememberCameraPermission()
    var reading by remember { mutableStateOf("") }
    var seen by remember { mutableStateOf("Looking for the kWh number…") }
    var warning by remember { mutableStateOf<String?>(null) }
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    DisposableEffect(Unit) { onDispose { recognizer.close() } }
    val main = remember { ContextCompat.getMainExecutor(ctx) }
    val votes = remember { mutableMapOf<Double, Int>() }

    val analyzer = remember {
        ImageAnalysis.Analyzer { proxy ->
            val media = proxy.image
            if (media == null) { proxy.close(); return@Analyzer }
            recognizer.process(InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees))
                .addOnSuccessListener { text ->
                    MeterText.pick(text.text)?.let { v ->
                        val n = (votes[v] ?: 0) + 1; votes[v] = n
                        main.execute {
                            seen = "Seen: %.1f kWh".format(v)
                            // The value read most often across frames wins.
                            if (n >= 3 && reading.isEmpty()) reading = "%.1f".format(v)
                        }
                    }
                }
                .addOnCompleteListener { proxy.close() }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Label("Scan meter")
        Title("Point at the meter's display")
        Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black)) {
            if (camera) CameraPreview(analyzer, Modifier.fillMaxSize())
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width * 0.8f; val h = size.height * 0.3f
                drawRoundRect(Color.White, Offset((size.width - w) / 2, (size.height - h) / 2), Size(w, h), CornerRadius(18f), style = Stroke(5f))
            }
            Text(seen, color = Color.White, fontSize = 13.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp))
        }
        Text("Read on this phone with ML Kit. Check the number and fix it if needed.", color = Grey, fontSize = 13.sp)
        OutlinedTextField(
            value = reading, onValueChange = { reading = it; warning = null }, label = { Text("Meter reading (kWh)") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(),
        )
        warning?.let { Text(it, color = Over, fontSize = 13.sp) }
        Button(
            onClick = {
                val v = reading.toDoubleOrNull()
                when {
                    v == null -> warning = "Enter the number shown on the meter."
                    !MeterText.plausible(v, AppModel.latestReading, (AppModel.today() - AppModel.latestReadingDay).toDouble()) && warning == null ->
                        warning = "That is far from the last reading (%.1f). Press again to keep it.".format(AppModel.latestReading)
                    else -> { AppModel.addReading(v); AppModel.save(ctx); go(Screen.Home) }
                }
            },
            enabled = reading.isNotBlank(), modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Ink),
        ) { Text("Use this reading") }
    }
}
