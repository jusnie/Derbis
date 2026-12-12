package com.yasuda.derbis.ui.i18n

/** Feed filter copy, separate from "Mix for you" which launches an actual mix. */
internal val DerbisStrings.tidalForYou: String
    get() = when (code) {
        "it" -> "Per te"
        "es" -> "Para ti"
        "fr" -> "Pour vous"
        "de" -> "Für dich"
        "pt" -> "Para você"
        "nl" -> "Voor jou"
        "pl" -> "Dla Ciebie"
        "ro" -> "Pentru tine"
        "el" -> "Για εσένα"
        "sv" -> "För dig"
        "da" -> "Til dig"
        "cs" -> "Pro tebe"
        "uk" -> "Для вас"
        "ru" -> "Для вас"
        "tr" -> "Senin için"
        "ar" -> "من أجلك"
        "zh" -> "为你推荐"
        "ja" -> "あなたにおすすめ"
        "ko" -> "추천"
        "hi" -> "आपके लिए"
        "id" -> "Untukmu"
        "vi" -> "Dành cho bạn"
        "th" -> "สำหรับคุณ"
        "fil" -> "Para sa iyo"
        "he" -> "בשבילך"
        "fi" -> "Sinulle"
        "et" -> "Sulle"
        else -> "For you"
    }
