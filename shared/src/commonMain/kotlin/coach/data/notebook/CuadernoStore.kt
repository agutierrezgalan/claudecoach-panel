package coach.data.notebook

/** Qué guarda el cuaderno en el dispositivo. */
enum class LocalKey {
    /** Última copia del backend: SOLO se usa sin conexión. */
    COPIA,

    /** Cambios hechos sin red, pendientes de enviar. */
    COLA,

    /** Casillas «hecho» de hoy. */
    HECHOS,
}

/** Almacén local del cuaderno (texto JSON por clave). Si falla, se comporta como vacío. */
interface CuadernoStore {
    suspend fun read(key: LocalKey): String?
    suspend fun write(key: LocalKey, value: String)
    suspend fun clear()
}
