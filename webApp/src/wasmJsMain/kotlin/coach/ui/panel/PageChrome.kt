package coach.ui.panel

import coach.data.panel.Nivel
import kotlinx.browser.document
import kotlinx.browser.window

/** Atributo de body con el que styles.css colorea la página según la preparación del día. */
private const val READINESS_LEVEL = "data-nivel"

/** Barra de estado del iPhone: del color del fondo de la página (el dorsal va dentro, con margen). */
internal fun updateThemeColor() {
    val meta = document.getElementById("theme-color") ?: return
    val page = document.body ?: return
    meta.setAttribute("content", window.getComputedStyle(page).backgroundColor)
}

/** Colorea la página con la preparación del día; sin nivel (o en la pantalla de acceso), el color neutro. */
internal fun showReadinessLevel(level: Nivel?) {
    if (level == null) {
        document.body?.removeAttribute(READINESS_LEVEL)
    } else {
        document.body?.setAttribute(READINESS_LEVEL, level.name.lowercase())
    }
}
