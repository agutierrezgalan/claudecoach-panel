package coach.feature.notebook

import coach.data.notebook.Apartado
import coach.data.notebook.ExerciseForm

/** Gestos del usuario en la pestaña Cuaderno, más dos avisos de fuera: la pestaña se ve y vuelve la red. */
sealed interface NotebookAction {
    /** Cargar en segundo plano (solo la primera vez) para tener la copia local lista sin red. */
    data object Preload : NotebookAction

    /** La pestaña se ve: carga si aún no hay cuaderno; si lo hay, sincroniza. */
    data object Shown : NotebookAction

    /** Reintentar tras un fallo de carga. */
    data object Retry : NotebookAction

    /** Vuelve la red: se envía lo editado sin conexión. */
    data object Reconnected : NotebookAction

    data class SelectSection(val section: Apartado) : NotebookAction

    /** Entra o sale del modo edición. */
    data object ToggleEditing : NotebookAction

    /** Casilla «hecho» de la sesión (solo en este dispositivo). */
    data class ToggleDone(val exerciseId: String) : NotebookAction

    /** Recuperación de hoy: se marca o se desmarca y se guarda con el día. */
    data class ToggleRecovery(val exerciseId: String) : NotebookAction

    /** Sube ([delta] -1) o baja (+1) un bloque dentro de su apartado. */
    data class MoveBlock(val blockId: String, val delta: Int) : NotebookAction

    /** Sube ([delta] -1) o baja (+1) un ejercicio dentro de su bloque. */
    data class MoveExercise(val exerciseId: String, val delta: Int) : NotebookAction

    /** Gestos de la ficha de edición. */
    sealed interface EditorAction : NotebookAction

    /** Abre la ficha de un bloque (null = nuevo, al final del apartado). */
    data class EditBlock(val blockId: String?) : EditorAction

    /** Abre la ficha de un ejercicio (null = nuevo, en [blockId] si se da). */
    data class EditExercise(val exerciseId: String?, val blockId: String?) : EditorAction

    data class SaveBlock(val title: String) : EditorAction

    data class SaveExercise(val form: ExerciseForm) : EditorAction

    /** Borra lo que enseña la ficha abierta (la vista ya pidió confirmarlo). */
    data object DeleteEdited : EditorAction

    data object CloseEditor : EditorAction
}
