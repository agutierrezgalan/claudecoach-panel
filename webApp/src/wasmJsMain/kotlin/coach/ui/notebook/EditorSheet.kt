package coach.ui.notebook

import coach.data.notebook.ExerciseForm
import coach.feature.notebook.Editor
import coach.feature.notebook.NotebookAction
import coach.platform.device.later
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.option
import coach.ui.dom.required
import kotlinx.browser.document
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLFormElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLSelectElement
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

private const val NEW_EXERCISE = "Nuevo ejercicio"
private const val EDIT_EXERCISE = "Editar ejercicio"
private const val NEW_BLOCK = "Nuevo bloque"
private const val EDIT_BLOCK = "Editar bloque"
private const val EXERCISE_NAME = "Nombre"
private const val BLOCK_NAME = "Título del bloque"
private const val DELETE = "Borrar"
private const val CONFIRM_DELETE_BLOCK = "¿Borrar el bloque y sus ejercicios?"
private const val CONFIRM_DELETE_EXERCISE = "¿Seguro? Toca otra vez"
private const val EXERCISE_NAME_MAX_LENGTH = 80

/** Tras la animación de apertura se enfoca el nombre; borrar se desarma solo si no llega el segundo toque. */
private const val FOCUS_DELAY_MS = 60
private const val DISARM_DELAY_MS = 3500

/**
 * Ficha de edición (bloque o ejercicio) que sube desde abajo. Se abre, se cierra y enseña su problema según el
 * `editor` del estado; borrar pide un segundo toque. Al cerrarse, el foco vuelve a quien la abrió.
 */
internal class EditorSheet(private val onAction: (NotebookAction) -> Unit) {
    private val root = required<HTMLElement>("nb-sheet")
    private val form = required<HTMLFormElement>("nb-form")
    private val heading = required<HTMLElement>("nb-form-title")
    private val nameLabel = required<HTMLElement>("f-nombre-label")
    private val name = required<HTMLInputElement>("f-nombre")
    private val exerciseFields = required<HTMLElement>("f-ex")
    private val dose = required<HTMLInputElement>("f-dosis")
    private val block = required<HTMLSelectElement>("f-bloque")
    private val notes = required<HTMLInputElement>("f-notas")
    private val description = required<HTMLTextAreaElement>("f-desc")
    private val problem = required<HTMLElement>("f-error")
    private val delete = required<HTMLButtonElement>("f-delete")

    private var editor: Editor? = null
    private var isDeleteArmed = false
    private var opener: HTMLElement? = null

    fun bind() {
        form.addEventListener("submit", { event: Event ->
            event.preventDefault()
            save()
        })
        required<HTMLButtonElement>("f-cancel").addEventListener("click", { _: Event -> onAction(NotebookAction.CloseEditor) })
        required<HTMLElement>("nb-scrim").addEventListener("click", { _: Event -> onAction(NotebookAction.CloseEditor) })
        root.addEventListener("keydown", { event: Event ->
            if ((event as? KeyboardEvent)?.key == "Escape") onAction(NotebookAction.CloseEditor)
        })
        delete.addEventListener("click", { _: Event -> deleteOnSecondTap() })
    }

    fun render(next: Editor?) {
        val current = editor
        editor = next
        when {
            next == current -> Unit
            next == null -> close()
            current == null || !next.isSameFormAs(current) -> open(next)
            else -> problem.textContent = next.error.orEmpty()
        }
    }

    /** La misma ficha, quizá con otro problema al guardar. */
    private fun Editor.isSameFormAs(other: Editor): Boolean = when (this) {
        is Editor.Block -> other is Editor.Block && copy(error = null) == other.copy(error = null)
        is Editor.Exercise -> other is Editor.Exercise && copy(error = null) == other.copy(error = null)
    }

    private fun open(editor: Editor) {
        when (editor) {
            is Editor.Exercise -> fillExercise(editor)
            is Editor.Block -> fillBlock(editor)
        }
        opener = document.activeElement as? HTMLElement
        problem.textContent = ""
        disarmDelete()
        root.hidden = false
        document.body?.classList?.add("sheet-open")
        root.getBoundingClientRect() // para que la apertura se anime
        root.classList.add("open")
        later(FOCUS_DELAY_MS) { name.focus() }
    }

    private fun fillExercise(editor: Editor.Exercise) {
        heading.textContent = if (editor.isNew) NEW_EXERCISE else EDIT_EXERCISE
        nameLabel.textContent = EXERCISE_NAME
        exerciseFields.hidden = false
        name.maxLength = EXERCISE_NAME_MAX_LENGTH
        name.value = editor.draft.nombre
        dose.value = editor.draft.dosis
        notes.value = editor.draft.notas
        description.value = editor.draft.descripcion
        block.clear()
        for (choice in editor.blocks) block.add(option(choice.label, choice.id))
        block.value = editor.draft.bloqueId
        delete.hidden = editor.isNew
    }

    private fun fillBlock(editor: Editor.Block) {
        heading.textContent = if (editor.isNew) NEW_BLOCK else EDIT_BLOCK
        nameLabel.textContent = BLOCK_NAME
        exerciseFields.hidden = true
        name.value = editor.title
        delete.hidden = editor.isNew
    }

    private fun close() {
        root.classList.remove("open")
        document.body?.classList?.remove("sheet-open")
        root.hidden = true
        opener?.focus()
    }

    private fun save() {
        val action = when (editor) {
            is Editor.Block -> NotebookAction.SaveBlock(name.value)

            is Editor.Exercise -> NotebookAction.SaveExercise(
                ExerciseForm(name.value, dose.value, notes.value, description.value, block.value),
            )

            null -> return
        }
        onAction(action)
    }

    private fun deleteOnSecondTap() {
        if (isDeleteArmed) return onAction(NotebookAction.DeleteEdited)
        isDeleteArmed = true
        delete.classList.add("armed")
        delete.textContent = if (editor is Editor.Block) CONFIRM_DELETE_BLOCK else CONFIRM_DELETE_EXERCISE
        later(DISARM_DELAY_MS) { disarmDelete() }
    }

    private fun disarmDelete() {
        isDeleteArmed = false
        delete.classList.remove("armed")
        delete.textContent = DELETE
    }
}
