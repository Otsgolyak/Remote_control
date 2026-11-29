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
    EN("en", "🇺🇸", "English", "English"),
    DE("de", "🇩🇪", "Deutsch", "German"),
    ES("es", "🇪🇸", "Español", "Spanish"),
    PT("pt", "🇧🇷", "Português", "Portuguese"),
    KO("ko", "🇰🇷", "한국어", "Korean"),
    FR("fr", "🇫🇷", "Français", "French"),
    IT("it", "🇮🇹", "Italiano", "Italian"),
    ZH("zh", "🇨🇳", "简体中文", "Chinese"),
    JA("ja", "🇯🇵", "日本語", "Japanese"),
    PL("pl", "🇵🇱", "Polski", "Polish"),
    KK("kk", "🇰🇿", "Қазақша", "Kazakh"),
    HU("hu", "🇭🇺", "Magyar", "Hungarian"),
    RO("ro", "🇷🇴", "Română", "Romanian"),
    MO("mo", "🇲🇩", "Moldovenească", "Moldavian"),
    SV("sv", "🇸🇪", "Svenska", "Swedish"),
    LT("lt", "🇱🇹", "Lietuvių", "Lithuanian"),
    UK("uk", "🇺🇦", "Українська", "Ukrainian"),
    AR("ar", "🇸🇦", "العربية", "Arabic");

    fun getDisplayName(isRussian: Boolean): String {
        return when (this) {
            SYSTEM -> if (isRussian) "По языку системы" else "System default"
            else -> nativeName
        }
    }

    companion object {
        fun fromCode(code: String): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
        }
    }
}

object LocaleManager {

    /**
     * Разрешает фактический язык приложения с учетом выбранной настройки.
     */
    fun resolveLanguage(languageCode: String): AppLanguage {
        val selected = AppLanguage.fromCode(languageCode)
        if (selected != AppLanguage.SYSTEM) {
            return selected
        }
        val sysLang = Locale.getDefault().language.lowercase()
        return when {
            sysLang.startsWith("uk") -> AppLanguage.UK
            sysLang.startsWith("ru") || sysLang.startsWith("be") || sysLang.startsWith("ky") -> AppLanguage.RU
            sysLang.startsWith("kk") -> AppLanguage.KK
            sysLang.startsWith("zh") -> AppLanguage.ZH
            sysLang.startsWith("ja") -> AppLanguage.JA
            sysLang.startsWith("pl") -> AppLanguage.PL
            sysLang.startsWith("hu") -> AppLanguage.HU
            sysLang.startsWith("ro") -> AppLanguage.RO
            sysLang.startsWith("mo") -> AppLanguage.MO
            sysLang.startsWith("sv") -> AppLanguage.SV
            sysLang.startsWith("lt") -> AppLanguage.LT
            sysLang.startsWith("ar") -> AppLanguage.AR
            sysLang.startsWith("de") -> AppLanguage.DE
            sysLang.startsWith("es") -> AppLanguage.ES
            sysLang.startsWith("pt") -> AppLanguage.PT
            sysLang.startsWith("ko") -> AppLanguage.KO
            sysLang.startsWith("fr") -> AppLanguage.FR
            sysLang.startsWith("it") -> AppLanguage.IT
            else -> AppLanguage.EN
        }
    }

    /**
     * Проверяет, активен ли русский интерфейс (для обратной совместимости).
     */
    fun isRussian(languageCode: String): Boolean {
        return resolveLanguage(languageCode) == AppLanguage.RU
    }

    /**
     * Возвращает набор локализованных строк по коду языка.
     */
    fun getStrings(languageCode: String): AppStrings {
        return when (resolveLanguage(languageCode)) {
            AppLanguage.RU -> RuStrings
            AppLanguage.EN -> EnStrings
            AppLanguage.DE -> DeStrings
            AppLanguage.ES -> EsStrings
            AppLanguage.PT -> PtStrings
            AppLanguage.KO -> KoStrings
            AppLanguage.FR -> FrStrings
            AppLanguage.IT -> ItStrings
            AppLanguage.ZH -> ZhStrings
            AppLanguage.JA -> JaStrings
            AppLanguage.PL -> PlStrings
            AppLanguage.KK -> KkStrings
            AppLanguage.HU -> HuStrings
            AppLanguage.RO -> RoStrings
            AppLanguage.MO -> MoStrings
            AppLanguage.SV -> SvStrings
            AppLanguage.LT -> LtStrings
            AppLanguage.UK -> UkStrings
            AppLanguage.AR -> ArStrings
            AppLanguage.SYSTEM -> EnStrings
        }
    }
}
