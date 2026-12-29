package com.cmaster.livesubtitles.data

object Languages {
    val AUTO_DETECT = LanguageItem(
        code = "auto",
        bcp47 = "",
        englishName = "Auto Detect",
        nativeName = "Auto Detect",
        flag = "\uD83C\uDF10",
        supportsStt = true
    )

    /**
     * 50+ speech recognition languages + extra translation target languages (74 total),
     * matching the Cmaster / Live Subtitles specification and language grid screenshot.
     */
    val ALL: List<LanguageItem> = listOf(
        // Core 50+ languages supporting both STT & Translation (matching screenshot order)
        LanguageItem("en", "en-US", "English", "English", "\uD83C\uDDFA\uD83C\uDDF8"),
        LanguageItem("zh-CN", "zh-CN", "Chinese (Simplified)", "中文", "\uD83C\uDDE8\uD83C\uDDF3"),
        LanguageItem("es", "es-ES", "Spanish", "Español", "\uD83C\uDDEA\uD83C\uDDF8"),
        LanguageItem("hi", "hi-IN", "Hindi", "हिन्दी", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem("ar", "ar-SA", "Arabic", "العربية", "\uD83C\uDDF8\uD83C\uDDE6", isRtl = true),
        LanguageItem("pt", "pt-BR", "Portuguese", "Português", "\uD83C\uDDE7\uD83C\uDDF7"),
        LanguageItem("ru", "ru-RU", "Russian", "Русский", "\uD83C\uDDF7\uD83C\uDDFA"),
        LanguageItem("ja", "ja-JP", "Japanese", "日本語", "\uD83C\uDDEF\uD83C\uDDF5"),
        LanguageItem("de", "de-DE", "German", "Deutsch", "\uD83C\uDDE9\uD83C\uDDEA"),
        LanguageItem("ko", "ko-KR", "Korean", "한국어", "\uD83C\uDDF0\uD83C\uDDF7"),
        LanguageItem("fr", "fr-FR", "French", "Français", "\uD83C\uDDEB\uD83C\uDDF7"),
        LanguageItem("tr", "tr-TR", "Turkish", "Türkçe", "\uD83C\uDDF9\uD83C\uDDF7"),
        LanguageItem("vi", "vi-VN", "Vietnamese", "Tiếng Việt", "\uD83C\uDDFB\uD83C\uDDF3"),
        LanguageItem("it", "it-IT", "Italian", "Italiano", "\uD83C\uDDEE\uD83C\uDDF9"),
        LanguageItem("pl", "pl-PL", "Polish", "Polski", "\uD83C\uDDF5\uD83C\uDDF1"),
        LanguageItem("uk", "uk-UA", "Ukrainian", "Українська", "\uD83C\uDDFA\uD83C\uDDE6"),
        LanguageItem("id", "id-ID", "Indonesian", "Bahasa Indonesia", "\uD83C\uDDEE\uD83C\uDDE9"),
        LanguageItem("th", "th-TH", "Thai", "ไทย", "\uD83C\uDDF9\uD83C\uDDED"),
        LanguageItem("nl", "nl-NL", "Dutch", "Nederlands", "\uD83C\uDDF3\uD83C\uDDF1"),
        LanguageItem("bn", "bn-IN", "Bengali", "বাংলা", "\uD83C\uDDE7\uD83C\uDDE9"),
        LanguageItem("fa", "fa-IR", "Persian", "فارسی", "\uD83C\uDDEE\uD83C\uDDF7", isRtl = true),
        LanguageItem("ur", "ur-PK", "Urdu", "اردو", "\uD83C\uDDF5\uD83C\uDDF0", isRtl = true),
        LanguageItem("ta", "ta-IN", "Tamil", "தமிழ்", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem("te", "te-IN", "Telugu", "తెలుగు", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem("mr", "mr-IN", "Marathi", "मराठी", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem("kn", "kn-IN", "Kannada", "ಕನ್ನಡ", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem("ms", "ms-MY", "Malay", "Bahasa Melayu", "\uD83C\uDDF2\uD83C\uDDFE"),
        LanguageItem("tl", "fil-PH", "Filipino", "Filipino", "\uD83C\uDDF5\uD83C\uDDED"),
        LanguageItem("zh-TW", "zh-TW", "Chinese (Traditional)", "繁體中文", "\uD83C\uDDF9\uD83C\uDDFC"),
        LanguageItem("he", "he-IL", "Hebrew", "עברית", "\uD83C\uDDEE\uD83C\uDDF1", isRtl = true),
        LanguageItem("el", "el-GR", "Greek", "Ελληνικά", "\uD83C\uDDEC\uD83C\uDDF7"),
        LanguageItem("cs", "cs-CZ", "Czech", "Čeština", "\uD83C\uDDE8\uD83C\uDDFF"),
        LanguageItem("sv", "sv-SE", "Swedish", "Svenska", "\uD83C\uDDF8\uD83C\uDDEA"),
        LanguageItem("ro", "ro-RO", "Romanian", "Română", "\uD83C\uDDF7\uD83C\uDDF4"),
        LanguageItem("hu", "hu-HU", "Hungarian", "Magyar", "\uD83C\uDDED\uD83C\uDDFA"),
        LanguageItem("da", "da-DK", "Danish", "Dansk", "\uD83C\uDDE9\uD83C\uDDF0"),
        LanguageItem("fi", "fi-FI", "Finnish", "Suomi", "\uD83C\uDDEB\uD83C\uDDEE"),
        LanguageItem("no", "nb-NO", "Norwegian", "Norsk", "\uD83C\uDDF3\uD83C\uDDF4"),
        LanguageItem("sk", "sk-SK", "Slovak", "Slovenčina", "\uD83C\uDDF8\uD83C\uDDF0"),
        LanguageItem("bg", "bg-BG", "Bulgarian", "Български", "\uD83C\uDDE7\uD83C\uDDEC"),
        LanguageItem("hr", "hr-HR", "Croatian", "Hrvatski", "\uD83C\uDDED\uD83C\uDDF7"),
        LanguageItem("sr", "sr-RS", "Serbian", "Srpski", "\uD83C\uDDF7\uD83C\uDDF8"),
        LanguageItem("bs", "bs-BA", "Bosnian", "Bosanski", "\uD83C\uDDE7\uD83C\uDDE6"),
        LanguageItem("sl", "sl-SI", "Slovenian", "Slovenščina", "\uD83C\uDDF8\uD83C\uDDEE"),
        LanguageItem("mk", "mk-MK", "Macedonian", "Македонски", "\uD83C\uDDF2\uD83C\uDDF0"),
        LanguageItem("be", "be-BY", "Belarusian", "Беларуская", "\uD83C\uDDE7\uD83C\uDDFE"),
        LanguageItem("lt", "lt-LT", "Lithuanian", "Lietuvių", "\uD83C\uDDF1\uD83C\uDDF9"),
        LanguageItem("lv", "lv-LV", "Latvian", "Latviešu", "\uD83C\uDDF1\uD83C\uDDFB"),
        LanguageItem("et", "et-EE", "Estonian", "Eesti", "\uD83C\uDDEA\uD83C\uDDEA"),
        LanguageItem("ca", "ca-ES", "Catalan", "Català", "\uD83C\uDDEA\uD83C\uDDF8"),
        LanguageItem("gu", "gu-IN", "Gujarati", "ગુજરાતી", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem("ml", "ml-IN", "Malayalam", "മലയാളം", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem("pa", "pa-IN", "Punjabi", "ਪੰਜਾਬੀ", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem("sw", "sw-KE", "Swahili", "Kiswahili", "\uD83C\uDDF0\uD83C\uDDEA"),

        // Additional translation languages (70+ total targets)
        LanguageItem("af", "af-ZA", "Afrikaans", "Afrikaans", "\uD83C\uDDFF\uD83C\uDDE6", supportsStt = false),
        LanguageItem("sq", "sq-AL", "Albanian", "Shqip", "\uD83C\uDDE6\uD83C\uDDF1", supportsStt = false),
        LanguageItem("am", "am-ET", "Amharic", "አማርኛ", "\uD83C\uDDEA\uD83C\uDDF9", supportsStt = false),
        LanguageItem("hy", "hy-AM", "Armenian", "Հայերեն", "\uD83C\uDDE6\uD83C\uDDF2", supportsStt = false),
        LanguageItem("az", "az-AZ", "Azerbaijani", "Azərbaycanca", "\uD83C\uDDE6\uD83C\uDDFF", supportsStt = false),
        LanguageItem("eu", "eu-ES", "Basque", "Euskara", "\uD83C\uDDEA\uD83C\uDDF8", supportsStt = false),
        LanguageItem("my", "my-MM", "Burmese", "မြန်မာ", "\uD83C\uDDF2\uD83C\uDDF2", supportsStt = false),
        LanguageItem("gl", "gl-ES", "Galician", "Galego", "\uD83C\uDDEA\uD83C\uDDF8", supportsStt = false),
        LanguageItem("ka", "ka-GE", "Georgian", "ქართული", "\uD83C\uDDEC\uD83C\uDDEA", supportsStt = false),
        LanguageItem("is", "is-IS", "Icelandic", "Íslenska", "\uD83C\uDDEE\uD83C\uDDF8", supportsStt = false),
        LanguageItem("ga", "ga-IE", "Irish", "Gaeilge", "\uD83C\uDDEE\uD83C\uDDEA", supportsStt = false),
        LanguageItem("kk", "kk-KZ", "Kazakh", "Қазақ", "\uD83C\uDDF0\uD83C\uDDFF", supportsStt = false),
        LanguageItem("km", "km-KH", "Khmer", "ខ្មែរ", "\uD83C\uDDF0\uD83C\uDDED", supportsStt = false),
        LanguageItem("lo", "lo-LA", "Lao", "ລາວ", "\uD83C\uDDF1\uD83C\uDDE6", supportsStt = false),
        LanguageItem("mt", "mt-MT", "Maltese", "Malti", "\uD83C\uDDF2\uD83C\uDDF9", supportsStt = false),
        LanguageItem("mn", "mn-MN", "Mongolian", "Монгол", "\uD83C\uDDF2\uD83C\uDDF3", supportsStt = false),
        LanguageItem("ne", "ne-NP", "Nepali", "नेपाली", "\uD83C\uDDF3\uD83C\uDDF5", supportsStt = false),
        LanguageItem("ps", "ps-AF", "Pashto", "پښتو", "\uD83C\uDDE6\uD83C\uDDEB", supportsStt = false, isRtl = true),
        LanguageItem("si", "si-LK", "Sinhala", "සිංහල", "\uD83C\uDDF1\uD83C\uDDF0", supportsStt = false),
        LanguageItem("uz", "uz-UZ", "Uzbek", "Oʻzbek", "\uD83C\uDDFA\uD83C\uDDFF", supportsStt = false),
        LanguageItem("cy", "cy-GB", "Welsh", "Cymraeg", "\uD83C\uDDEC\uD83C\uDDE7", supportsStt = false)
    )

    val SPEECH_LANGUAGES: List<LanguageItem> = listOf(AUTO_DETECT) + ALL.filter { it.supportsStt }

    val INTERFACE_LANGUAGES: List<LanguageItem> = ALL.filter {
        it.code in listOf("en", "es", "fr", "de", "pt", "ru", "zh-CN", "ja", "ko", "hi", "ar", "tr", "it")
    }

    fun byCode(code: String): LanguageItem {
        if (code.equals("auto", ignoreCase = true) || code.isBlank()) return AUTO_DETECT
        return ALL.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: ALL.firstOrNull { it.code.startsWith(code.substringBefore("-"), ignoreCase = true) }
            ?: ALL.first()
    }
}
