package coach.data

import coach.core.Outcome
import coach.core.flatMap
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Lo que se ve del cuaderno: el del backend (o su copia sin red) con lo pendiente ya aplicado. */
data class CuadernoSnapshot(
    val cuaderno: Cuaderno,
    val pendientes: Int,
    val sinConexion: Boolean,
    /** Casillas «hecho» de hoy (solo en este dispositivo). */
    val hechos: Set<String>,
    /** Recuperación marcada hoy. */
    val recuperacionHoy: Set<String>,
    /** Hoy en el dispositivo (AAAA-MM-DD): el día de las casillas y de la recuperación. */
    val hoy: String,
    /** Cambios que el backend no aceptó y se descartaron en la última sincronización. */
    val descartados: Int = 0,
)

/**
 * Reglas del cuaderno sin conexión:
 * - Con red, se lee SIEMPRE del backend; la copia local solo se usa si no hay conexión.
 * - Cada edición se aplica al momento y entra en una cola persistente; [sync] la envía (primero los cambios,
 *   luego la recuperación) y deja como verdad lo que responde el backend.
 * - Sesión caducada: la cola se conserva para cuando se vuelva a entrar. Rechazo del backend (400/413): esos
 *   cambios se descartan (reintentarlos no serviría) y se avisa. Error del servidor: se reintenta más tarde.
 */
class CuadernoRepository(
    private val api: CuadernoApi,
    private val store: CuadernoStore,
    private val sessions: SessionStore,
    private val clock: Clock,
) {
    private val mutex = Mutex()
    private var loaded = false
    private var copy: Cuaderno? = null
    private var queue = Pendientes()
    private var done: Hechos? = null
    private var offlineNow = false

    private suspend fun ensureLoaded() {
        if (loaded) return
        copy = store.read(LocalKey.COPIA)?.let { (CuadernoCodec.decode(it) as? Outcome.Ok)?.value }
        queue = CuadernoCodec.decodeQueue(store.read(LocalKey.COLA))
        done = CuadernoCodec.decodeDone(store.read(LocalKey.HECHOS))
        loaded = true
    }

    private fun todayDone(): Set<String> = done?.takeIf { it.fecha == clock.today() }?.ids.orEmpty()

    /** Lo que se ve ahora mismo, sin red de por medio; null si aún no hay cuaderno. */
    fun current(sinConexion: Boolean = offlineNow, descartados: Int = 0): CuadernoSnapshot? {
        val base = copy ?: return null
        val shown = CuadernoOps.applyAll(base, queue)
        val today = clock.today()
        return CuadernoSnapshot(
            cuaderno = shown,
            pendientes = queue.size,
            sinConexion = sinConexion,
            hechos = todayDone(),
            recuperacionHoy = shown.recuperacion.firstOrNull { it.fecha == today }?.hechos.orEmpty().toSet(),
            hoy = today,
            descartados = descartados,
        )
    }

    /** Envía lo pendiente y lee el backend; sin red, la copia local con lo pendiente aplicado. */
    suspend fun sync(): Outcome<CuadernoSnapshot, LoadError> = mutex.withLock {
        ensureLoaded()
        val token = sessions.load() ?: return@withLock Outcome.Err(LoadError.Unauthorized)
        var discarded = 0
        var fresh: String? = null

        val cambios = queue.cambios
        if (cambios.isNotEmpty()) {
            when (val r = api.guardar(token, CuadernoCodec.changesBody(cambios))) {
                is Outcome.Ok -> fresh = r.value
                is Outcome.Err -> if (r.error == LoadError.Rejected) discarded += cambios.size else return@withLock offline(r.error)
            }
            queue = queue.copy(cambios = queue.cambios.drop(cambios.size)) // lo añadido mientras tanto se queda
            store.write(LocalKey.COLA, CuadernoCodec.encodeQueue(queue))
        }
        val marcas = queue.marcas
        if (marcas.isNotEmpty()) {
            when (val r = api.recuperacion(token, CuadernoCodec.marksBody(marcas))) {
                is Outcome.Ok -> fresh = r.value
                is Outcome.Err -> if (r.error == LoadError.Rejected) discarded += marcas.size else return@withLock offline(r.error)
            }
            queue = queue.copy(marcas = queue.marcas.drop(marcas.size))
            store.write(LocalKey.COLA, CuadernoCodec.encodeQueue(queue))
        }

        val text = fresh ?: when (val r = api.cuaderno(token)) {
            is Outcome.Ok -> r.value
            is Outcome.Err -> return@withLock offline(r.error)
        }
        CuadernoCodec.decode(text).flatMap { c ->
            copy = c
            offlineNow = false
            store.write(LocalKey.COPIA, text)
            current(sinConexion = false, descartados = discarded)?.let { Outcome.Ok(it) } ?: Outcome.Err(LoadError.Corrupt("vacío"))
        }
    }

    /** Sin red o servidor caído: la copia local; sesión caducada u otros errores, tal cual. */
    private fun offline(error: LoadError): Outcome<CuadernoSnapshot, LoadError> {
        val transient = error is LoadError.Network
        if (transient) offlineNow = true
        val snapshot = if (transient) current(sinConexion = true) else null
        return snapshot?.let { Outcome.Ok(it) } ?: Outcome.Err(error)
    }

    /** Aplica una edición al momento y la deja en la cola (luego hay que llamar a [sync]). */
    suspend fun edit(cambios: List<Edicion>): CuadernoSnapshot? {
        ensureLoaded()
        if (cambios.isNotEmpty()) {
            queue = queue.plus(cambios)
            store.write(LocalKey.COLA, CuadernoCodec.encodeQueue(queue))
        }
        return current()
    }

    /** Marca (o desmarca) una recuperación de hoy. */
    suspend fun mark(ejercicioId: String, hecho: Boolean): CuadernoSnapshot? {
        ensureLoaded()
        queue = queue.plusMark(Marca(clock.today(), ejercicioId, hecho, clock.now()))
        store.write(LocalKey.COLA, CuadernoCodec.encodeQueue(queue))
        return current()
    }

    /** Casilla «hecho» de la sesión: solo local; al día siguiente empieza vacía. */
    suspend fun toggleDone(ejercicioId: String): CuadernoSnapshot? {
        ensureLoaded()
        val ids = todayDone()
        done = Hechos(clock.today(), if (ejercicioId in ids) ids - ejercicioId else ids + ejercicioId)
        done?.let { store.write(LocalKey.HECHOS, CuadernoCodec.encodeDone(it)) }
        return current()
    }

    /** Olvidar el dispositivo: fuera la copia, la cola y las casillas. */
    suspend fun clear() = mutex.withLock {
        store.clear()
        copy = null
        queue = Pendientes()
        done = null
        loaded = true
    }
}
