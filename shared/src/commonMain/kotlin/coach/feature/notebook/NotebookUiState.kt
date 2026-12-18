package coach.feature.notebook

import coach.core.ui.Messages
import coach.data.LoadError
import coach.data.notebook.Apartado
import coach.data.notebook.Bloque
import coach.data.notebook.CuadernoSnapshot

/** Lo que enseña la pestaña Cuaderno: el contenido y lo que eligió el usuario (apartado, edición y ficha abierta). */
data class NotebookUiState(
    val content: NotebookContent = NotebookContent.Idle,
    val section: Apartado = Apartado.CALENTAMIENTO,
    val isEditing: Boolean = false,
    /** Ficha de edición abierta; null = ninguna. */
    val editor: Editor? = null,
)

/** El cuaderno en sí: aún sin pedir, cargando, listo (con su copia local) o sin poder cargarse. */
sealed interface NotebookContent {
    data object Idle : NotebookContent

    data object Loading : NotebookContent

    /** [warning]: algo que contar sin quitar el cuaderno (sesión caducada, cambios rechazados…). */
    data class Ready(val snapshot: CuadernoSnapshot, val warning: String? = null) : NotebookContent {
        /** Lo pendiente de enviar, si no hay conexión y el aviso; null si no hay nada que contar. */
        val status: String?
            get() = listOfNotNull(NotebookPresenter.status(snapshot.pendientes, snapshot.sinConexion), warning)
                .joinToString(" · ")
                .ifEmpty { null }

        val isOffline: Boolean get() = snapshot.sinConexion

        val recoveryOptions: List<RecoveryOption>
            get() = RecoveryCalendar.options(snapshot.cuaderno, snapshot.recuperacionHoy, snapshot.hoy)

        val recoveryMonth: RecoveryMonth get() = RecoveryCalendar.month(snapshot.cuaderno, snapshot.hoy)

        fun blocks(section: Apartado): List<Bloque> = snapshot.cuaderno.apartados[section]

        fun cards(section: Apartado): List<BlockCard> = NotebookPresenter.blocks(snapshot.cuaderno, section, snapshot.hechos)

        fun isDone(exerciseId: String?): Boolean = exerciseId in snapshot.hechos
    }

    data class Failed(val error: LoadError) : NotebookContent {
        val message: String get() = Messages.of(error)
    }
}
