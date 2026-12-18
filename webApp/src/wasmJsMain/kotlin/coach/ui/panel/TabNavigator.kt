package coach.ui.panel

import coach.ui.chart.Charts
import coach.ui.dom.required
import coach.ui.notebook.NotebookScreen
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

/** Pestañas en el orden de la barra; [id] es el de index.html (botón t-<id> y pantalla tab-<id>). */
internal enum class Tab(val id: String) {
    TODAY("hoy"),
    RUNNING("carrera"),
    STRENGTH("fuerza"),
    BODY("cuerpo"),
    NOTEBOOK("cuaderno"),
}

/** Entrada animada de la pestaña que se muestra (styles.css). */
private const val ENTERING = "enter"

/** Destello del gráfico al que se llega desde una tarjeta de Hoy. */
private const val FLASH = "flash"

/**
 * Navegación entre pestañas: estado solo de interfaz, como la navegación de Compose. Al cambiar, arriba del todo
 * y una entrada corta. Sin conexión solo se abre el Cuaderno; el resto enseña «Sin red».
 */
internal class TabNavigator(private val charts: Charts, private val notebook: NotebookScreen) {
    private val offlineScreen = required<HTMLElement>("tab-offline")
    private var current = Tab.TODAY
    private var isOffline = false

    fun bind() {
        for (tab in Tab.entries) tabButton(tab).addEventListener("click", { _: Event -> select(tab) })
        required<HTMLButtonElement>("go-run").addEventListener("click", { _: Event -> select(Tab.RUNNING) })
        required<HTMLButtonElement>("go-nb").addEventListener("click", { _: Event -> select(Tab.NOTEBOOK) })
    }

    /** De una tarjeta de Hoy ([cardKey], la de KpiCard) a su pestaña o a su gráfico completo en Cuerpo. */
    fun open(cardKey: String) {
        when (cardKey) {
            "km" -> select(Tab.RUNNING)
            "series" -> select(Tab.STRENGTH)
            "kcal" -> openFigure("kcal-chart-card")
            else -> openFigure("fig-$cardKey")
        }
    }

    /** Sin conexión (con sesión de antes): solo el Cuaderno con su copia local. */
    fun enterOffline() {
        isOffline = true
        select(Tab.NOTEBOOK, isForced = true)
    }

    /** Vuelve la red: la pestaña en la que estaba, ya con datos. */
    fun leaveOffline() {
        if (!isOffline) return
        isOffline = false
        select(current, isForced = true)
    }

    private fun select(tab: Tab, isForced: Boolean = false) {
        charts.clearAll()
        if (tab == current && !isForced) {
            window.scrollTo(0.0, 0.0)
            return
        }
        current = tab
        val isBlocked = isOffline && tab != Tab.NOTEBOOK
        for (each in Tab.entries) {
            val isSelected = each == tab
            tabButton(each).setAttribute("aria-selected", isSelected.toString())
            val screen = required<HTMLElement>("tab-${each.id}")
            screen.hidden = !isSelected || isBlocked
            screen.classList.remove(ENTERING)
            if (isSelected && !isBlocked) {
                screen.getBoundingClientRect() // reinicia la animación de entrada
                screen.classList.add(ENTERING)
            }
        }
        offlineScreen.hidden = !isBlocked
        if (tab == Tab.NOTEBOOK) notebook.shown()
        window.scrollTo(0.0, 0.0)
        charts.refresh() // los gráficos de una pestaña oculta se dibujan al mostrarse
        updateThemeColor()
    }

    /** Lleva a Cuerpo, centra el gráfico y lo hace destellar. */
    private fun openFigure(id: String) {
        select(Tab.BODY)
        val target = document.getElementById(id) as? HTMLElement ?: return
        window.requestAnimationFrame {
            val top = target.getBoundingClientRect().top + window.scrollY - (window.innerHeight - target.offsetHeight) / 2.0
            window.scrollTo(0.0, maxOf(0.0, top))
            target.classList.remove(FLASH)
            target.getBoundingClientRect() // reinicia el destello
            target.classList.add(FLASH)
        }
    }

    private fun tabButton(tab: Tab) = required<HTMLButtonElement>("t-${tab.id}")
}
