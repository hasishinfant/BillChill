package com.billchill.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

enum class Screen { Home, Scan, Watt, Ask, Ac, Settings, Setup }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AppModel.loaded) AppModel.load(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        setContent { BillChillTheme { App() } }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) Speaker.shutdown()
    }

    override fun onPause() {
        super.onPause()
        AppModel.save(this)
    }
}

@Composable
fun App() {
    var screen by rememberSaveable { mutableStateOf(if (AppModel.setupDone) Screen.Home else Screen.Setup) }
    val go: (Screen) -> Unit = { screen = it }
    BackHandler(enabled = screen != Screen.Home && AppModel.setupDone) { screen = Screen.Home }
    Surface(Modifier.fillMaxSize().systemBarsPadding(), color = Paper) {
        when (screen) {
            Screen.Home -> HomeScreen(go)
            Screen.Scan -> ScanScreen(go)
            Screen.Watt -> WattCheckScreen(go)
            Screen.Ask -> AskScreen(go)
            Screen.Ac -> AcScreen(go)
            Screen.Settings -> SettingsScreen(go)
            Screen.Setup -> SetupScreen(go)
        }
    }
}
