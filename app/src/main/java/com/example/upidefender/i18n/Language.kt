package com.example.upidefender.i18n

import java.util.Locale

enum class Language(
    val code: String,
    val languageTag: String,
    val displayName: String,
) {
    EN(code = "en", languageTag = "en-IN", displayName = "English"),
    HI(code = "hi", languageTag = "hi-IN", displayName = "हिन्दी"),
    BN(code = "bn", languageTag = "bn-IN", displayName = "বাংলা");

    val locale: Locale
        get() = Locale.forLanguageTag(languageTag)

    companion object {
        fun fromCode(code: String?): Language =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}
