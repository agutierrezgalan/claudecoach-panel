package coach.ui.notebook

import coach.data.notebook.Apartado
import coach.feature.notebook.NotebookAction
import coach.ui.dom.queryAll
import coach.ui.dom.required
import org.w3c.dom.Element
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

/** Pestañas de apartado (Calentamiento, Técnica, Recuperación): con clic o con las flechas, como un tablist. */
internal class SectionTabs(private val onAction: (NotebookAction) -> Unit) {
    private val tabs = queryAll("#nb-tabs [role=tab]").filterIsInstance<HTMLButtonElement>()
    private var selected = Apartado.CALENTAMIENTO

    fun bind() {
        for (tab in tabs) {
            tab.addEventListener("click", { _: Event -> onAction(NotebookAction.SelectSection(sectionOf(tab))) })
            tab.addEventListener("keydown", { event: Event -> moveWithArrows(event) })
        }
    }

    /** Marca [section] como elegida; el indicador se mueve con data-pos (styles.css). */
    fun render(section: Apartado) {
        selected = section
        for (tab in tabs) {
            val isSelected = sectionOf(tab) == section
            tab.setAttribute("aria-selected", isSelected.toString())
            tab.tabIndex = if (isSelected) 0 else -1
        }
        required<HTMLElement>("nb-tabs").setAttribute("data-pos", section.ordinal.toString())
    }

    private fun moveWithArrows(event: Event) {
        val step = when ((event as? KeyboardEvent)?.key) {
            "ArrowRight" -> 1
            "ArrowLeft" -> -1
            else -> return
        }
        event.preventDefault()
        val next = Apartado.entries[(selected.ordinal + step).mod(Apartado.entries.size)]
        onAction(NotebookAction.SelectSection(next))
        tabs[next.ordinal].focus()
    }

    private fun sectionOf(tab: Element): Apartado =
        Apartado.entries.firstOrNull { it.name == tab.getAttribute("data-ap") } ?: Apartado.CALENTAMIENTO
}
