package com.remote.control.data.projector

/**
 * Классификатор типов устройств (Телевизоры / Проекторы).
 * Определяет, является ли устройство проектором (например, популярные модели HY300, HY300Pro,
 * Wanbo, XGIMI, Dangbei, Magcubic и др.) по его сетевому имени, модели или UPnP дескриптору.
 */
object DeviceClassifier {

    private val PROJECTOR_KEYWORDS = listOf(
        "projector",
        "проектор",
        "hy300",
        "hy300pro",
        "hy320",
        "hy350",
        "veng",
        "magcubic",
        "transpeed",
        "salange",
        "wanbo",
        "xgimi",
        "dangbei",
        "formovie",
        "touyinger",
        "byintek",
        "nebula",
        "aun",
        "thundeal",
        "wzatco",
        "cheerlux",
        "vankyo",
        "yaber",
        "toptro",
        "blitzwolf",
        "lenovo projector",
        "smart projector"
    )

    fun isProjector(name: String?, model: String? = null, description: String? = null): Boolean {
        val combined = "${name.orEmpty()} ${model.orEmpty()} ${description.orEmpty()}".lowercase()
        return PROJECTOR_KEYWORDS.any { combined.contains(it) }
    }

    /**
     * Форматирует имя устройства для отображения:
     * если устройство проектор, гарантирует понятное название
     */
    fun getDisplayName(name: String, isProjector: Boolean): String {
        if (isProjector && !name.contains("проектор", ignoreCase = true) && !name.contains("projector", ignoreCase = true)) {
            return "$name (Проектор)"
        }
        return name
    }
}
