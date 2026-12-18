package coach.ui.notebook

import coach.data.notebook.Apartado
import coach.platform.device.later
import org.w3c.dom.HTMLElement

/** Lo que dura la entrada escalonada (styles.css). */
private const val ENTRANCE_MS = 1400
private const val STAGGER = "stagger"
private const val FROM_LEFT = "from-left"
private const val FROM_RIGHT = "from-right"

/** Cómo entra el contenido: en su sitio o deslizándose desde el lado del apartado elegido. */
private enum class Entrance(val cssClass: String?) {
    IN_PLACE(null),
    SLIDING_FROM_LEFT(FROM_LEFT),
    SLIDING_FROM_RIGHT(FROM_RIGHT),
}

/**
 * Entrada animada de la página del Cuaderno: la próxima vez que se construya, y solo esa. Al acabar se quita,
 * para que lo que se repinte después (casillas, mes) no vuelva a entrar.
 */
internal class PageEntrance(private val page: HTMLElement) {
    private var next: Entrance? = Entrance.IN_PLACE
    private var buildCount = 0

    fun inPlace() {
        next = Entrance.IN_PLACE
    }

    fun slide(from: Apartado, to: Apartado) {
        next = if (to.ordinal > from.ordinal) Entrance.SLIDING_FROM_RIGHT else Entrance.SLIDING_FROM_LEFT
    }

    /** Justo después de vaciar la página para construirla de nuevo. */
    fun play() {
        page.classList.remove(STAGGER, FROM_LEFT, FROM_RIGHT)
        val build = ++buildCount
        val entrance = next ?: return
        next = null
        page.getBoundingClientRect() // reinicia las animaciones
        page.classList.add(STAGGER)
        entrance.cssClass?.let { page.classList.add(it) }
        later(ENTRANCE_MS) { if (build == buildCount) page.classList.remove(STAGGER, FROM_LEFT, FROM_RIGHT) }
    }
}
