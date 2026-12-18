package coach.ui.notebook

import coach.feature.notebook.MonthCell
import coach.feature.notebook.NotebookAction
import coach.feature.notebook.NotebookContent
import coach.feature.notebook.RecoveryMonth
import coach.feature.notebook.RecoveryOption
import coach.ui.dom.Icon
import coach.ui.dom.add
import coach.ui.dom.button
import coach.ui.dom.css
import coach.ui.dom.el
import coach.ui.dom.icon
import coach.ui.dom.queryAll
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

private const val TODAY = "Hoy"
private const val TODAY_HINT = " · después de entrenar, elige"
private const val NO_OPTIONS = "Sin opciones de recuperación. Toca «Editar» para añadirlas."
private val WEEKDAY_INITIALS = listOf("L", "M", "X", "J", "V", "S", "D")

/** El mes entra después de las opciones de hoy en la animación escalonada. */
private const val MONTH_ENTRANCE_ORDER = "3"

/**
 * Apartado Recuperación (sin editar): las opciones de hoy, que se marcan con un toque, y el mes en curso.
 * Tocar un día lo lee debajo; ese día elegido es solo de la vista.
 */
internal class RecoveryPage(private val page: HTMLElement, private val onAction: (NotebookAction) -> Unit) {
    private var dayShown: String? = null

    fun forgetDay() {
        dayShown = null
    }

    fun build(ready: NotebookContent.Ready) {
        val today = el("section", "nb-today")
        today.add(el("h2", "kicker", TODAY)).add(el("span", null, TODAY_HINT))
        val grid = today.add(el("div", "nb-recs"))
        val options = ready.recoveryOptions
        options.forEachIndexed { index, option -> grid.add(optionButton(option, index)) }
        if (options.isEmpty()) today.add(el("p", "nb-empty", NO_OPTIONS))
        page.add(today)
        page.add(month(ready.recoveryMonth))
    }

    /** Marcas y cuentas al día sin reconstruir; el mes se cambia entero. */
    fun patch(ready: NotebookContent.Ready) {
        for (option in ready.recoveryOptions) {
            val button = page.querySelector("[data-rec=\"${option.id}\"]") ?: continue
            button.setAttribute("aria-pressed", option.isDoneToday.toString())
            button.querySelector(".nb-rec-count")?.textContent = option.daysLabel
        }
        page.querySelector(".nb-month")?.let { old -> page.replaceChild(month(ready.recoveryMonth), old) }
    }

    /** Se marca al momento; el ViewModel lo guarda con el día. */
    private fun optionButton(option: RecoveryOption, index: Int): HTMLButtonElement {
        val choice = button("nb-rec")
        choice.type = "button"
        choice.css("--i", index.toString())
        choice.setAttribute("data-rec", option.id)
        choice.setAttribute("aria-pressed", option.isDoneToday.toString())
        choice.add(el("span", "nb-rec-mark")).add(icon(Icon.CHECK, "ico"))
        choice.add(el("span", "nb-rec-name", option.name))
        choice.add(el("span", "nb-rec-count", option.daysLabel))
        choice.addEventListener("click", { _: Event ->
            choice.setAttribute("aria-pressed", (choice.getAttribute("aria-pressed") != "true").toString())
            onAction(NotebookAction.ToggleRecovery(option.id))
        })
        return choice
    }

    private fun month(month: RecoveryMonth): HTMLElement {
        val box = el("section", "nb-month card")
        box.css("--i", MONTH_ENTRANCE_ORDER)
        val head = box.add(el("div", "nb-month-head"))
        head.add(el("h2", "kicker", month.title))
        head.add(legend(month.legend))
        val calendar = box.add(el("div", "nb-cal"))
        for (initial in WEEKDAY_INITIALS) calendar.add(el("span", "nb-wd", initial)).setAttribute("aria-hidden", "true")
        repeat(month.leadingBlanks) { calendar.add(el("span", "nb-blank")) }
        val readout = el("p", "nb-readout")
        readout.setAttribute("aria-live", "polite")
        val shown = month.cells.firstOrNull { it.date == dayShown } ?: month.cells.firstOrNull { it.isToday }
        readout.textContent = shown?.label.orEmpty()
        for (cell in month.cells) calendar.add(dayButton(cell, isShown = cell == shown, readout))
        box.add(readout)
        return box
    }

    /** Una fila por opción, con su punto encendido en la posición que ocupa en cada día. */
    private fun legend(names: List<String>): HTMLElement {
        val legend = el("ol", "nb-legend")
        names.forEachIndexed { index, name ->
            val item = legend.add(el("li"))
            item.add(dots(names.indices.map { it == index }))
            item.add(el("span", null, name))
        }
        return legend
    }

    private fun dayButton(cell: MonthCell, isShown: Boolean, readout: HTMLElement): HTMLButtonElement {
        val day = button("nb-day")
        day.type = "button"
        day.disabled = cell.isFuture
        day.classList.toggle("hoy", cell.isToday)
        day.classList.toggle("sel", isShown)
        day.css("--k", cell.fill?.toString() ?: "0")
        day.classList.toggle("ink", cell.isDense)
        day.setAttribute("aria-label", cell.label)
        day.add(el("span", "nb-dn", cell.day.toString())).setAttribute("aria-hidden", "true")
        day.add(dots(cell.done))
        day.addEventListener("click", { _: Event ->
            dayShown = cell.date
            readout.textContent = cell.label
            for (selected in queryAll("#nb-page .nb-day.sel")) selected.classList.remove("sel")
            day.classList.add("sel")
        })
        return day
    }

    private fun dots(isOn: List<Boolean>): HTMLElement {
        val dots = el("span", "nb-dots")
        dots.setAttribute("aria-hidden", "true")
        for (on in isOn) dots.add(el("i", if (on) "on" else null))
        return dots
    }
}
