package com.dalmia.anicca.domain

/**
 * One language the app can be shown in. [ownName] is the name in that language, [englishName] in English.
 * Both are fixed names, the same in every language, so they live here and not in the string files.
 */
data class Language(
    val code: String,
    val ownName: String,
    val englishName: String,
)

object Languages {
    const val ENGLISH = "en"

    /** Every language, sorted by English name. */
    val all: List<Language> =
        listOf(
            Language("en", "English", "English"),
            Language("as", "অসমীয়া", "Assamese"),
            Language("bn", "বাংলা", "Bengali"),
            Language("brx", "बड़ो", "Bodo"),
            Language("my", "မြန်မာ", "Burmese"),
            Language("zh", "中文", "Chinese"),
            Language("doi", "डोगरी", "Dogri"),
            Language("fr", "Français", "French"),
            Language("de", "Deutsch", "German"),
            Language("gu", "ગુજરાતી", "Gujarati"),
            Language("hi", "हिन्दी", "Hindi"),
            Language("ja", "日本語", "Japanese"),
            Language("kn", "ಕನ್ನಡ", "Kannada"),
            Language("ks", "کٲشُر", "Kashmiri"),
            Language("kok", "कोंकणी", "Konkani"),
            Language("ko", "한국어", "Korean"),
            Language("mai", "मैथिली", "Maithili"),
            Language("ml", "മലയാളം", "Malayalam"),
            Language("mni", "মৈতৈলোন্", "Manipuri"),
            Language("mr", "मराठी", "Marathi"),
            Language("ne", "नेपाली", "Nepali"),
            Language("or", "ଓଡ଼ିଆ", "Odia"),
            Language("pt", "Português", "Portuguese"),
            Language("pa", "ਪੰਜਾਬੀ", "Punjabi"),
            Language("ru", "Русский", "Russian"),
            Language("sa", "संस्कृतम्", "Sanskrit"),
            Language("sat", "ᱥᱟᱱᱛᱟᱲᱤ", "Santali"),
            Language("sd", "سنڌي", "Sindhi"),
            Language("es", "Español", "Spanish"),
            Language("ta", "தமிழ்", "Tamil"),
            Language("te", "తెలుగు", "Telugu"),
            Language("th", "ไทย", "Thai"),
            Language("ur", "اردو", "Urdu"),
        ).sortedBy { it.englishName }

    /** The first of the phone's languages ([phoneCodes], in the phone's order) the app has, else English. */
    fun defaultFor(phoneCodes: List<String>): String =
        phoneCodes.firstOrNull { code -> all.any { it.code == code } } ?: ENGLISH

    /** [first] at the top, then the rest by English name. */
    fun ordered(first: String): List<Language> = all.sortedBy { it.code != first }

    /** The languages whose English or own name starts with [query], ignoring case. A blank query keeps them all. */
    fun search(
        languages: List<Language>,
        query: String,
    ): List<Language> {
        val q = query.trim()
        return languages.filter {
            it.englishName.startsWith(q, ignoreCase = true) ||
                it.ownName.startsWith(q, ignoreCase = true)
        }
    }

    /** The language to switch the app to: [saved] when it is set and not already [applied]. Null changes nothing. */
    fun toApply(
        saved: String?,
        applied: String,
    ): String? = saved?.takeIf { it != applied }
}
