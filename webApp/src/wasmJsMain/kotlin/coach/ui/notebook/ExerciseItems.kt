package coach.ui.notebook

import coach.feature.notebook.ExerciseRow
import coach.feature.notebook.NotebookAction
import coach.ui.dom.Icon
import coach.ui.dom.add
import coach.ui.dom.button
import coach.ui.dom.el
import coach.ui.dom.icon
import coach.ui.dom.input
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

/**
 * Filas de ejercicio de una tarjeta. Sin editar: casilla «hecho» y, si tiene descripción, se despliega.
 * Al editar: la fila abre su ficha y lleva subir y bajar. Lo desplegado es solo de la vista.
 */
internal class ExerciseItems(private val onAction: (NotebookAction) -> Unit) {
    private val expanded = mutableSetOf<String>()

    fun collapseAll() = expanded.clear()

    fun row(exercise: ExerciseRow, isEditing: Boolean, isFirst: Boolean, isLast: Boolean): HTMLElement {
        val item = el("li", if (exercise.isDone) "nb-ex done" else "nb-ex")
        item.setAttribute("data-id", exercise.id)
        if (!isEditing) item.add(doneCheckbox(exercise, item))
        val isExpandable = exercise.description != null && !isEditing
        val main = item.add(if (isExpandable || isEditing) button("nb-ex-main") else el("div", "nb-ex-main"))
        if (main is HTMLButtonElement) main.type = "button"
        val top = main.add(el("span", "nb-ex-top"))
        top.add(el("span", "nb-name", exercise.name))
        exercise.dose?.let { top.add(el("span", "nb-dose", it)) }
        exercise.note?.let { main.add(el("span", "nb-note", it)) }
        if (isExpandable) addDescription(exercise, item, main)
        if (isEditing) {
            main.setAttribute("aria-label", "Editar ${exercise.name}")
            main.addEventListener("click", { _: Event -> onAction(NotebookAction.EditExercise(exercise.id, null)) })
            val tools = item.add(el("div", "nb-tools"))
            tools.add(toolButton(Icon.UP, "Subir ${exercise.name}", !isFirst) { onAction(NotebookAction.MoveExercise(exercise.id, -1)) })
            tools.add(toolButton(Icon.DOWN, "Bajar ${exercise.name}", !isLast) { onAction(NotebookAction.MoveExercise(exercise.id, 1)) })
        }
        return item
    }

    /** La casilla se marca al momento en la fila; el ViewModel lo guarda en este dispositivo. */
    private fun doneCheckbox(exercise: ExerciseRow, item: HTMLElement): HTMLElement {
        val label = el("label", "nb-check")
        val box = label.add(input("checkbox"))
        box.checked = exercise.isDone
        box.setAttribute("aria-label", "Hecho: ${exercise.name}")
        label.add(el("span", "nb-box")).add(icon(Icon.CHECK, "ico nb-tick"))
        box.addEventListener("change", { _: Event ->
            item.classList.toggle("done", box.checked)
            onAction(NotebookAction.ToggleDone(exercise.id))
        })
        return label
    }

    private fun addDescription(exercise: ExerciseRow, item: HTMLElement, main: HTMLElement) {
        val descriptionId = "d-${exercise.id}"
        main.add(icon(Icon.CHEVRON, "ico nb-chev"))
        val isOpen = exercise.id in expanded
        main.setAttribute("aria-expanded", isOpen.toString())
        main.setAttribute("aria-controls", descriptionId)
        val description = item.add(el("div", "nb-desc"))
        description.id = descriptionId
        description.add(el("div")).add(el("p", null, exercise.description.orEmpty()))
        item.classList.toggle("open", isOpen)
        main.addEventListener("click", { _: Event ->
            val isNowOpen = exercise.id !in expanded
            if (isNowOpen) expanded += exercise.id else expanded -= exercise.id
            main.setAttribute("aria-expanded", isNowOpen.toString())
            item.classList.toggle("open", isNowOpen)
        })
    }
}
