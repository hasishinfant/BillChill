package com.billchill.core

/** Says a plan in the family's language, for the phone's text-to-speech and for sharing. */
object PlanWords {
    enum class Lang(val tag: String) { EN("en-IN"), HI("hi-IN"), TA("ta-IN"), KN("kn-IN") }

    private val tamil = Regex("""\b(mani\w*|pannu\w*|kulir\w*|venam|vendam|vendaam|irukk\w*|nirut\w*|niruth\w*|anach\w*|anaich\w*|varaikkum|kaalai\w*|thoong\w*|maath\w*|podu\w*|vechu|vai)\b""")
    private val kannada = Regex("""\b(gantege|maadi|beda|bedi|beligge|varege|irali|thumba|bekilla|aagbedi)\b""")
    private val hindi = Regex("""\b(chahiye|baje|bajey|band|kar|nahi|nahin|thand|raat|subah|neend|kam|karo|do)\b""")

    /** The language a request was written in, by its words. English when nothing else matches. */
    fun detect(text: String): Lang {
        val t = text.lowercase()
        return when {
            tamil.containsMatchIn(t) -> Lang.TA
            kannada.containsMatchIn(t) -> Lang.KN
            hindi.containsMatchIn(t) -> Lang.HI
            else -> Lang.EN
        }
    }

    /** One or two short sentences: tonight's setting, and the line it keeps the family under. */
    fun say(p: Plan, limit: Int, lang: Lang): String {
        val off = clock(p.offMinutes)
        val t = p.setpointC
        return when (lang) {
            Lang.EN -> "Tonight: $t degrees" + (if (p.sleepRamp) ", sleep mode on" else "") + ", off at $off. The bill stays under $limit units."
            Lang.HI -> "आज रात $t डिग्री" + (if (p.sleepRamp) ", स्लीप मोड चालू" else "") + ", $off बजे बंद। बिल $limit यूनिट के अंदर रहेगा।"
            Lang.TA -> "இன்று இரவு $t டிகிரி" + (if (p.sleepRamp) ", ஸ்லீப் மோட் ஆன்" else "") + ", $off மணிக்கு ஆஃப். பில் $limit யூனிட்டுக்குள் இருக்கும்."
            Lang.KN -> "ಇಂದು ರಾತ್ರಿ $t ಡಿಗ್ರಿ" + (if (p.sleepRamp) ", ಸ್ಲೀಪ್ ಮೋಡ್ ಆನ್" else "") + ", $off ಕ್ಕೆ ಆಫ್. ಬಿಲ್ $limit ಯೂನಿಟ್ ಒಳಗೆ ಇರುತ್ತದೆ."
        }
    }
}
