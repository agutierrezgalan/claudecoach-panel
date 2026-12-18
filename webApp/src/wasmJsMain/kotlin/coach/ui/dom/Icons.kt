package coach.ui.dom

import org.w3c.dom.Element

/** Iconos dibujados (rejilla de 24, trazo 2, extremos redondos). Nunca glifos ni emojis. */
internal enum class Icon(val paths: List<String>) {
    CHECK(listOf("M5 12.5l4.5 4.5L19 7")),
    ALERT(listOf("M12 4.5l8.5 15h-17z", "M12 10.5v4", "M12 17.4v.1")),
    INFO(listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 11v5.5", "M12 7.6v.1")),
    UP(listOf("M12 19V5", "M6 11l6-6 6 6")),
    DOWN(listOf("M12 5v14", "M6 13l6 6 6-6")),
    FLAT(listOf("M5 12h14")),
    CHEVRON(listOf("M9 5.5l6.5 6.5L9 18.5")),
    CLOCK(listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 7.5V12l3 2")),
    PLUS(listOf("M12 5v14", "M5 12h14")),
    PENCIL(listOf("M4.5 19.5l1-4L15.5 5.5a2.1 2.1 0 0 1 3 3L8.5 18.5z", "M13.5 7.5l3 3")),
    OFFLINE(
        listOf("M3 4l18 16", "M8.5 8.6A9.6 9.6 0 0 0 4.5 11", "M12 8a9.7 9.7 0 0 1 7.5 3", "M8 14.5a5.3 5.3 0 0 1 6.4-.6", "M12 18.5v.1"),
    ),
}

internal fun icon(shape: Icon, cssClass: String = "ico"): Element {
    val root = svg("svg", mapOf("viewBox" to "0 0 24 24", "class" to cssClass, "aria-hidden" to "true"))
    for (path in shape.paths) svg("path", mapOf("d" to path), root)
    return root
}
