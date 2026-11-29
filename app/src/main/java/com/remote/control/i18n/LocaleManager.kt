package com.remote.control.i18n

import java.util.Locale

enum class AppLanguage(
    val code: String,
    val flag: String,
    val nativeName: String,
    val englishName: String
) {
    SYSTEM("system", "🌐", "По языку системы", "System default"),
    RU("ru", "🇷🇺", "Русский", "Russian"),
    EN("en", "🇺🇸", "English", "English");

    fun getDisplayName(isRussian: Boolean): String {
        return if (isRussian) nativeName else englishName
    }

    companion object {
        fun fromCode(code: String): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
        }
    }
}

object LocaleManager {

    /**
     * Определяет, должен ли сейчас использоваться русский язык
     * с учетом настройки (system / ru / en).
     */
    fun isRussian(languageCode: String): Boolean {
        val selected = AppLanguage.fromCode(languageCode)
        return when (selected) {
            AppLanguage.RU -> true
            AppLanguage.EN -> false
            AppLanguage.SYSTEM -> {
                val sysLang = Locale.getDefault().language.lowercase()
                sysLang.startsWith("ru") || sysLang.startsWith("be") || sysLang.startsWith("uk")
            }
        }
    }

    /**
     * Возвращает набор локализованных строк по коду языка.
     */
    fun getStrings(languageCode: String): AppStrings {
        return if (isRussian(languageCode)) RuStrings else EnStrings
    }
}
