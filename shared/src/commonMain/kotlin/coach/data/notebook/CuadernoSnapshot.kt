package coach.data.notebook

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
