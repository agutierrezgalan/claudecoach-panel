package coach.ui.components

import coach.core.ui.Tone
import coach.ui.dom.Icon

/** Clase CSS del tono (styles.css). */
internal val Tone.cssClass: String
    get() = when (this) {
        Tone.GOOD -> "t-good"
        Tone.WARN -> "t-warn"
        Tone.BAD -> "t-bad"
        Tone.MUTED -> "muted"
    }

/** Icono que acompaña al tono: el color nunca va solo. */
internal val Tone.icon: Icon
    get() = when (this) {
        Tone.GOOD -> Icon.CHECK
        Tone.WARN, Tone.BAD -> Icon.ALERT
        Tone.MUTED -> Icon.INFO
    }

/** [cssClass] con la clase del tono detrás, si hay tono. */
internal fun withTone(cssClass: String, tone: Tone?): String = if (tone == null) cssClass else "$cssClass ${tone.cssClass}"
