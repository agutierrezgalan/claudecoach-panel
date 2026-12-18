package coach.feature.notebook

import coach.data.DeviceClock
import coach.data.notebook.Cuaderno
import coach.data.notebook.CuadernoEdits
import coach.data.notebook.CuadernoRepository
import coach.data.notebook.CuadernoRules
import coach.data.notebook.Edicion
import coach.data.notebook.ExerciseForm
import coach.feature.notebook.NotebookAction.EditorAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * Pantalla del Cuaderno: apartado, modo edición y ficha abierta, sobre el cuaderno sincronizado.
 *
 * Estado: [uiState]. Gestos: [onAction]. Datos: [SyncedNotebook] sobre [CuadernoRepository].
 */
class NotebookViewModel(
    repository: CuadernoRepository,
    scope: CoroutineScope,
    private val clock: DeviceClock,
    private val newId: () -> String,
) {
    private val notebook = SyncedNotebook(repository, scope)
    private val choices = MutableStateFlow(NotebookUiState())

    val uiState: StateFlow<NotebookUiState> = combine(notebook.content, choices) { content, choices -> choices.copy(content = content) }
        .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NotebookUiState())

    private val section get() = choices.value.section

    fun onAction(action: NotebookAction) {
        when (action) {
            NotebookAction.Preload -> notebook.openIfIdle()
            NotebookAction.Shown -> notebook.refresh()
            NotebookAction.Retry -> notebook.open()
            NotebookAction.Reconnected -> notebook.sync()
            is NotebookAction.SelectSection -> choices.update { it.copy(section = action.section) }
            NotebookAction.ToggleEditing -> choices.update { it.copy(isEditing = !it.isEditing) }
            is NotebookAction.ToggleDone -> notebook.toggleDone(action.exerciseId)
            is NotebookAction.ToggleRecovery -> notebook.toggleRecovery(action.exerciseId)
            is NotebookAction.MoveBlock -> edit { CuadernoEdits.moveBlock(it, action.blockId, action.delta, clock.now()) }
            is NotebookAction.MoveExercise -> edit { CuadernoEdits.moveExercise(it, action.exerciseId, action.delta, clock.now()) }
            is EditorAction -> onEditorAction(action)
        }
    }

    /** Olvidar el dispositivo (al cerrar sesión): no es un gesto, lo espera el cierre de sesión. */
    suspend fun clear() = notebook.clear()

    private fun onEditorAction(action: EditorAction) {
        when (action) {
            is NotebookAction.EditBlock -> openEditor { Editor.Block.of(it.apartados[section], action.blockId) }
            is NotebookAction.EditExercise -> openEditor { Editor.Exercise.of(it.apartados[section], action.exerciseId, action.blockId) }
            is NotebookAction.SaveBlock -> saveBlock(action.title)
            is NotebookAction.SaveExercise -> saveExercise(action.form)
            NotebookAction.DeleteEdited -> deleteEdited()
            NotebookAction.CloseEditor -> closeEditor()
        }
    }

    /** Solo con cuaderno: sin él no hay nada que editar. */
    private fun openEditor(editorFor: (Cuaderno) -> Editor) {
        val cuaderno = notebook.cuaderno ?: return
        choices.update { it.copy(editor = editorFor(cuaderno)) }
    }

    /** Con un problema, la ficha sigue abierta y lo enseña; si no, se cierra y el cambio se ve al momento. */
    private fun saveBlock(title: String) {
        val editor = choices.value.editor as? Editor.Block ?: return
        val problem = CuadernoRules.checkTitle(title)
        if (problem != null) return choices.update { it.copy(editor = editor.copy(error = problem)) }
        val section = section
        closeEditor()
        edit { CuadernoEdits.saveBlock(it, editor.id, section, title, newId(), clock.now()) }
    }

    private fun saveExercise(form: ExerciseForm) {
        val editor = choices.value.editor as? Editor.Exercise ?: return
        val problem = CuadernoRules.check(form)
        if (problem != null) return choices.update { it.copy(editor = editor.copy(error = problem)) }
        closeEditor()
        edit { CuadernoEdits.saveExercise(it, editor.id, form, newId(), clock.now()) }
    }

    private fun deleteEdited() {
        val editor = choices.value.editor ?: return
        closeEditor()
        val id = editor.id ?: return
        when (editor) {
            is Editor.Block -> edit { CuadernoEdits.deleteBlock(it, id, clock.now()) }
            is Editor.Exercise -> edit { CuadernoEdits.deleteExercise(it, id, clock.now()) }
        }
    }

    private fun closeEditor() = choices.update { it.copy(editor = null) }

    private fun edit(changesFor: (Cuaderno) -> List<Edicion>) {
        val cuaderno = notebook.cuaderno ?: return
        notebook.edit(changesFor(cuaderno))
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
