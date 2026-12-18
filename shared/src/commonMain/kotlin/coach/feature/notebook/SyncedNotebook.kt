package coach.feature.notebook

import coach.core.Outcome
import coach.data.notebook.Cuaderno
import coach.data.notebook.CuadernoRepository
import coach.data.notebook.CuadernoSnapshot
import coach.data.notebook.Edicion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * El cuaderno con su copia local: cada cambio se ve al momento y luego se sincroniza con el backend.
 * Sin red sigue con la copia local y lo cuenta en [NotebookContent.Ready.warning].
 */
internal class SyncedNotebook(private val repository: CuadernoRepository, private val scope: CoroutineScope) {
    private val mutableContent = MutableStateFlow<NotebookContent>(NotebookContent.Idle)
    val content: StateFlow<NotebookContent> = mutableContent.asStateFlow()

    /** El cuaderno que se enseña; null mientras no hay ninguno. */
    val cuaderno: Cuaderno? get() = (content.value as? NotebookContent.Ready)?.snapshot?.cuaderno

    /** Primera carga, con «Cargando…» solo si aún no hay nada que enseñar. */
    fun open() {
        if (content.value !is NotebookContent.Ready) mutableContent.value = NotebookContent.Loading
        sync()
    }

    fun openIfIdle() {
        if (content.value == NotebookContent.Idle) open()
    }

    /** Si ya hay cuaderno (o está llegando), solo sincroniza; si no, lo abre. */
    fun refresh() {
        if (content.value is NotebookContent.Ready || content.value == NotebookContent.Loading) sync() else open()
    }

    /** Envía lo pendiente y relee el backend. */
    fun sync() {
        scope.launch {
            mutableContent.value = when (val result = repository.sync()) {
                is Outcome.Ok -> NotebookContent.Ready(result.value, NotebookPresenter.discarded(result.value.descartados))

                is Outcome.Err -> {
                    val local = repository.current()
                    if (local == null) {
                        NotebookContent.Failed(result.error)
                    } else {
                        NotebookContent.Ready(local, NotebookPresenter.syncWarning(result.error))
                    }
                }
            }
        }
    }

    /** Casilla «hecho»: solo en este dispositivo, no se sincroniza. */
    fun toggleDone(exerciseId: String) = applyLocally { repository.toggleDone(exerciseId) }

    fun toggleRecovery(exerciseId: String) {
        applyLocally { repository.mark(exerciseId, exerciseId !in repository.current()?.recuperacionHoy.orEmpty()) }
        sync()
    }

    fun edit(changes: List<Edicion>) {
        if (changes.isEmpty()) return
        applyLocally { repository.edit(changes) }
        sync()
    }

    /** Olvidar el dispositivo (al cerrar sesión). */
    suspend fun clear() {
        repository.clear()
        mutableContent.value = NotebookContent.Idle
    }

    /** Aplica un cambio en la copia local y lo enseña ya, sin perder el aviso que hubiera. */
    private fun applyLocally(change: suspend () -> CuadernoSnapshot?) {
        scope.launch {
            val snapshot = change() ?: return@launch
            val warning = (content.value as? NotebookContent.Ready)?.warning
            mutableContent.value = NotebookContent.Ready(snapshot, warning)
        }
    }
}
