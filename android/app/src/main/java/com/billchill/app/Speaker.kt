package com.billchill.app

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.billchill.core.PlanWords
import java.util.Locale

/** Reads the plan aloud with the phone's own text-to-speech, in the family's language when the phone has that voice. */
object Speaker {
    private var tts: TextToSpeech? = null
    private var ready = false
    var status by mutableStateOf<String?>(null)

    fun say(ctx: Context, text: String, lang: PlanWords.Lang) {
        val engine = tts
        if (engine != null && ready) { speak(engine, text, lang); return }
        tts = TextToSpeech(ctx.applicationContext) { ok ->
            ready = ok == TextToSpeech.SUCCESS
            if (ready) speak(tts!!, text, lang) else status = "This phone has no text-to-speech engine."
        }
    }

    fun shutdown() { tts?.shutdown(); tts = null; ready = false }

    private fun speak(engine: TextToSpeech, text: String, lang: PlanWords.Lang) {
        val r = engine.setLanguage(Locale.forLanguageTag(lang.tag))
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            status = "No ${Locale.forLanguageTag(lang.tag).displayLanguage} voice on this phone; install it in Settings › Text-to-speech."
            return
        }
        status = "Speaking in ${Locale.forLanguageTag(lang.tag).displayLanguage}, on the phone."
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "plan")
    }
}
