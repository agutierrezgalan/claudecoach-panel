package coach.feature.notebook

import coach.core.Outcome
import coach.core.format.clock
import coach.core.ui.Messages
import coach.data.DeviceClock
import coach.data.LoadError
import coach.data.notebook.Apartado
import coach.data.notebook.Cuaderno
import coach.data.notebook.CuadernoEdits
import coach.data.notebook.CuadernoRepository
import coach.data.notebook.CuadernoRules
import coach.data.notebook.CuadernoSnapshot
import coach.data.notebook.Edicion
import coach.data.notebook.ExerciseForm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CuadernoState {
    data object Idle : CuadernoState
    data object Loading : CuadernoState

    /** `aviso`: algo que contar sin quitar el cuaderno (sesión caducada, cambios rechazados…). */
    data class Ready(val snapshot: CuadernoSnapshot, val aviso: String? = null) : CuadernoState

    data class Failed(val error: LoadError) : CuadernoState
}

/** Cuaderno: cada gesto se ve al momento y luego se sincroniza (flujo unidireccional, como el panel). */
class CuadernoController(
    private val repo: CuadernoRepository,
    private val scope: CoroutineScope,
    private val clock: DeviceClock,
    private val newId: () -> String,
) {
    private val _state = MutableStateFlow<CuadernoState>(CuadernoState.Idle)
    val state: StateFlow<CuadernoState> = _state.asStateFlow()

    private val cuaderno: Cuaderno? get() = (_state.value as? CuadernoState.Ready)?.snapshot?.cuaderno

    /** Primera carga (con «Cargando…» solo si aún no hay nada que enseñar). */
    fun open() {
        if (_state.value !is CuadernoState.Ready) _state.value = CuadernoState.Loading
        sync()
    }

    /** Envía lo pendiente y relee el backend (al abrir, tras cada gesto y al volver la red). */
    fun sync() {
        scope.launch {
            _state.value = when (val r = repo.sync()) {
                is Outcome.Ok -> CuadernoState.Ready(r.value, discardedNote(r.value.descartados))

                is Outcome.Err -> {
                    val shown = repo.current()
                    if (shown == null) CuadernoState.Failed(r.error) else CuadernoState.Ready(shown, warning(r.error))
                }
            }
        }
    }

    /** Guarda la ficha de un ejercicio (`id` null = nuevo). Devuelve el error del formulario, si lo hay. */
    fun saveExercise(id: String?, form: ExerciseForm): String? {
        CuadernoRules.check(form)?.let { return it }
        edit { CuadernoEdits.saveExercise(it, id, form, newId(), clock.now()) }
        return null
    }

    fun deleteExercise(id: String) = edit { CuadernoEdits.deleteExercise(it, id, clock.now()) }

    fun moveExercise(id: String, delta: Int) = edit { CuadernoEdits.moveExercise(it, id, delta, clock.now()) }

    /** Guarda un bloque (`id` null = nuevo, al final del apartado). Devuelve el error del formulario, si lo hay. */
    fun saveBlock(id: String?, apartado: Apartado, titulo: String): String? {
        CuadernoRules.checkTitle(titulo)?.let { return it }
        edit { CuadernoEdits.saveBlock(it, id, apartado, titulo, newId(), clock.now()) }
        return null
    }

    fun deleteBlock(id: String) = edit { CuadernoEdits.deleteBlock(it, id, clock.now()) }

    fun moveBlock(id: String, delta: Int) = edit { CuadernoEdits.moveBlock(it, id, delta, clock.now()) }

    /** Casilla «hecho» durante la sesión (solo en este dispositivo). */
    fun toggleDone(id: String) = local { repo.toggleDone(id) }

    /** Recuperación de hoy: se marca o se desmarca y se guarda en el backend con el día. */
    fun toggleRecovery(id: String) {
        local { repo.mark(id, id !in repo.current()?.recuperacionHoy.orEmpty()) }
        sync()
    }

    /** Olvidar el dispositivo. */
    suspend fun clear() {
        repo.clear()
        _state.value = CuadernoState.Idle
    }

    private fun edit(build: (Cuaderno) -> List<Edicion>) {
        val c = cuaderno ?: return
        val cambios = build(c)
        if (cambios.isEmpty()) return
        local { repo.edit(cambios) }
        sync()
    }

    private fun local(action: suspend () -> CuadernoSnapshot?) {
        scope.launch {
            val s = action() ?: return@launch
            val aviso = (_state.value as? CuadernoState.Ready)?.aviso
            _state.value = CuadernoState.Ready(s, aviso)
        }
    }

    private fun discardedNote(n: Int): String? = when (n) {
        0 -> null
        1 -> "Un cambio no se pudo guardar: el servidor no lo aceptó."
        else -> "$n cambios no se pudieron guardar: el servidor no los aceptó."
    }

    private fun warning(e: LoadError): String = when (e) {
        LoadError.Unauthorized ->
            "La sesión ha caducado. Tus cambios se guardan en este móvil y se enviarán cuando " +
                "vuelvas a entrar con Face ID."

        else -> Messages.of(e)
    }
}
