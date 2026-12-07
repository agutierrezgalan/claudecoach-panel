package coach.ui

import org.w3c.dom.Element

/** Iconos dibujados (rejilla de 24, trazo 2, extremos redondos). Nunca glifos ni emojis. */
enum class Icon(val paths: List<String>) {
    CHECK(listOf("M5 12.5l4.5 4.5L19 7")),
    ALERT(listOf("M12 4.5l8.5 15h-17z", "M12 10.5v4", "M12 17.4v.1")),
    INFO(listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 11v5.5", "M12 7.6v.1")),
    UP(listOf("M12 19V5", "M6 11l6-6 6 6")),
    DOWN(listOf("M12 5v14", "M6 13l6 6 6-6")),
    FLAT(listOf("M5 12h14")),
    CHEVRON(listOf("M9 5.5l6.5 6.5L9 18.5")),
    CLOCK(listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 7.5V12l3 2")),
}

fun icon(i: Icon, cls: String = "ico"): Element {
    val s = svg("svg", mapOf("viewBox" to "0 0 24 24", "class" to cls, "aria-hidden" to "true"))
    for (d in i.paths) svg("path", mapOf("d" to d), s)
    return s
}
