package com.cmaster.livesubtitles.data

import com.google.mlkit.nl.translate.TranslateLanguage

/**
 * Offline ML Kit supported languages (59 total, 100% on-device after one-time model download).
 */
object Languages {
    val ALL: List<LanguageItem> = listOf(
        LanguageItem(TranslateLanguage.ENGLISH, "English", "English", "\uD83C\uDDFA\uD83C\uDDF8"),
        LanguageItem(TranslateLanguage.CHINESE, "Chinese", "中文", "\uD83C\uDDE8\uD83C\uDDF3"),
        LanguageItem(TranslateLanguage.JAPANESE, "Japanese", "日本語", "\uD83C\uDDEF\uD83C\uDDF5"),
        LanguageItem(TranslateLanguage.KOREAN, "Korean", "한국어", "\uD83C\uDDF0\uD83C\uDDF7"),
        LanguageItem(TranslateLanguage.HINDI, "Hindi", "हिन्दी", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem(TranslateLanguage.SPANISH, "Spanish", "Español", "\uD83C\uDDEA\uD83C\uDDF8"),
        LanguageItem(TranslateLanguage.FRENCH, "French", "Français", "\uD83C\uDDEB\uD83C\uDDF7"),
        LanguageItem(TranslateLanguage.GERMAN, "German", "Deutsch", "\uD83C\uDDE9\uD83C\uDDEA"),
        LanguageItem(TranslateLanguage.PORTUGUESE, "Portuguese", "Português", "\uD83C\uDDE7\uD83C\uDDF7"),
        LanguageItem(TranslateLanguage.RUSSIAN, "Russian", "Русский", "\uD83C\uDDF7\uD83C\uDDFA"),
        LanguageItem(TranslateLanguage.ARABIC, "Arabic", "العربية", "\uD83C\uDDF8\uD83C\uDDE6"),
        LanguageItem(TranslateLanguage.ITALIAN, "Italian", "Italiano", "\uD83C\uDDEE\uD83C\uDDF9"),
        LanguageItem(TranslateLanguage.TURKISH, "Turkish", "Türkçe", "\uD83C\uDDF9\uD83C\uDDF7"),
        LanguageItem(TranslateLanguage.VIETNAMESE, "Vietnamese", "Tiếng Việt", "\uD83C\uDDFB\uD83C\uDDF3"),
        LanguageItem(TranslateLanguage.THAI, "Thai", "ไทย", "\uD83C\uDDF9\uD83C\uDDED"),
        LanguageItem(TranslateLanguage.INDONESIAN, "Indonesian", "Indonesia", "\uD83C\uDDEE\uD83C\uDDE9"),
        LanguageItem(TranslateLanguage.MALAY, "Malay", "Melayu", "\uD83C\uDDF2\uD83C\uDDFE"),
        LanguageItem(TranslateLanguage.TAGALOG, "Filipino", "Filipino", "\uD83C\uDDF5\uD83C\uDDED"),
        LanguageItem(TranslateLanguage.DUTCH, "Dutch", "Nederlands", "\uD83C\uDDF3\uD83C\uDDF1"),
        LanguageItem(TranslateLanguage.POLISH, "Polish", "Polski", "\uD83C\uDDF5\uD83C\uDDF1"),
        LanguageItem(TranslateLanguage.UKRAINIAN, "Ukrainian", "Українська", "\uD83C\uDDFA\uD83C\uDDE6"),
        LanguageItem(TranslateLanguage.BENGALI, "Bengali", "বাংলা", "\uD83C\uDDE7\uD83C\uDDE9"),
        LanguageItem(TranslateLanguage.TAMIL, "Tamil", "தமிழ்", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem(TranslateLanguage.TELUGU, "Telugu", "తెలుగు", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem(TranslateLanguage.MARATHI, "Marathi", "मराठी", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem(TranslateLanguage.KANNADA, "Kannada", "ಕನ್ನಡ", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem(TranslateLanguage.GUJARATI, "Gujarati", "ગુજરાતી", "\uD83C\uDDEE\uD83C\uDDF3"),
        LanguageItem(TranslateLanguage.URDU, "Urdu", "اردو", "\uD83C\uDDF5\uD83C\uDDF0"),
        LanguageItem(TranslateLanguage.PERSIAN, "Persian", "فارسی", "\uD83C\uDDEE\uD83C\uDDF7"),
        LanguageItem(TranslateLanguage.HEBREW, "Hebrew", "עברית", "\uD83C\uDDEE\uD83C\uDDF1"),
        LanguageItem(TranslateLanguage.GREEK, "Greek", "Ελληνικά", "\uD83C\uDDEC\uD83C\uDDF7"),
        LanguageItem(TranslateLanguage.CZECH, "Czech", "Čeština", "\uD83C\uDDE8\uD83C\uDDFF"),
        LanguageItem(TranslateLanguage.SWEDISH, "Swedish", "Svenska", "\uD83C\uDDF8\uD83C\uDDEA"),
        LanguageItem(TranslateLanguage.ROMANIAN, "Romanian", "Română", "\uD83C\uDDF7\uD83C\uDDF4"),
        LanguageItem(TranslateLanguage.HUNGARIAN, "Hungarian", "Magyar", "\uD83C\uDDED\uD83C\uDDFA"),
        LanguageItem(TranslateLanguage.DANISH, "Danish", "Dansk", "\uD83C\uDDE9\uD83C\uDDF0"),
        LanguageItem(TranslateLanguage.FINNISH, "Finnish", "Suomi", "\uD83C\uDDEB\uD83C\uDDEE"),
        LanguageItem(TranslateLanguage.NORWEGIAN, "Norwegian", "Norsk", "\uD83C\uDDF3\uD83C\uDDF4"),
        LanguageItem(TranslateLanguage.SLOVAK, "Slovak", "Slovenčina", "\uD83C\uDDF8\uD83C\uDDF0"),
        LanguageItem(TranslateLanguage.BULGARIAN, "Bulgarian", "Български", "\uD83C\uDDE7\uD83C\uDDEC"),
        LanguageItem(TranslateLanguage.CROATIAN, "Croatian", "Hrvatski", "\uD83C\uDDED\uD83C\uDDF7"),
        LanguageItem(TranslateLanguage.SLOVENIAN, "Slovenian", "Slovenščina", "\uD83C\uDDF8\uD83C\uDDEE"),
        LanguageItem(TranslateLanguage.CATALAN, "Catalan", "Català", "\uD83C\uDDEA\uD83C\uDDF8"),
        LanguageItem(TranslateLanguage.LITHUANIAN, "Lithuanian", "Lietuvių", "\uD83C\uDDF1\uD83C\uDDF9"),
        LanguageItem(TranslateLanguage.LATVIAN, "Latvian", "Latviešu", "\uD83C\uDDF1\uD83C\uDDFB"),
        LanguageItem(TranslateLanguage.ESTONIAN, "Estonian", "Eesti", "\uD83C\uDDEA\uD83C\uDDEA"),
        LanguageItem(TranslateLanguage.SWAHILI, "Swahili", "Kiswahili", "\uD83C\uDDF0\uD83C\uDDEA"),
        LanguageItem(TranslateLanguage.AFRIKAANS, "Afrikaans", "Afrikaans", "\uD83C\uDDFF\uD83C\uDDE6"),
        LanguageItem(TranslateLanguage.ALBANIAN, "Albanian", "Shqip", "\uD83C\uDDE6\uD83C\uDDF1"),
        LanguageItem(TranslateLanguage.BELARUSIAN, "Belarusian", "Беларуская", "\uD83C\uDDE7\uD83C\uDDFE"),
        LanguageItem(TranslateLanguage.WELSH, "Welsh", "Cymraeg", "\uD83C\uDDEC\uD83C\uDDE7"),
        LanguageItem(TranslateLanguage.IRISH, "Irish", "Gaeilge", "\uD83C\uDDEE\uD83C\uDDEA"),
        LanguageItem(TranslateLanguage.ICELANDIC, "Icelandic", "Íslenska", "\uD83C\uDDEE\uD83C\uDDF8"),
        LanguageItem(TranslateLanguage.GEORGIAN, "Georgian", "ქართული", "\uD83C\uDDEC\uD83C\uDDEA"),
        LanguageItem(TranslateLanguage.GALICIAN, "Galician", "Galego", "\uD83C\uDDEA\uD83C\uDDF8"),
        LanguageItem(TranslateLanguage.MALTESE, "Maltese", "Malti", "\uD83C\uDDF2\uD83C\uDDF9"),
        LanguageItem(TranslateLanguage.ESPERANTO, "Esperanto", "Esperanto", "\uD83C\uDF10")
    )

    fun byCode(code: String): LanguageItem {
        return ALL.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ALL.first()
    }
}
