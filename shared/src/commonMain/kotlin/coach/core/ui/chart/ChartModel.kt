package coach.core.ui.chart

/** Color por entidad: carrera, fuerza, cuerpo y recuperación, y tinta neutra para medias. */
enum class ChartColor { RUN, GYM, BODY, INK }

/** Cómo se dibuja una serie. */
enum class Mark { LINE, AREA, BARS, DOTS }

/** Una serie: valores alineados con el eje X (null = sin dato ese punto). */
data class ChartSeries(
    val name: String,
    val color: ChartColor,
    val values: List<Double?>,
    val mark: Mark,
    /** Une los puntos aunque haya huecos (mediciones sueltas). */
    val connectsGaps: Boolean = false,
)

/** Un valor de la lectura, con la muestra de color de su serie (null = sin muestra). */
data class ReadoutItem(val color: ChartColor?, val text: String)

/** Lo que se lee encima del gráfico: título (el día o el resumen) y valores. */
data class Readout(val title: String, val items: List<ReadoutItem>)

/** Franja de normalidad (p. ej. HRV): límites bajo y alto de cada punto. */
data class ChartBand(val lows: List<Double?>, val highs: List<Double?>)

/** Línea horizontal de referencia (p. ej. objetivo de sueño). */
data class ChartReference(val value: Double, val label: String)

/**
 * Un gráfico ya calculado: la plataforma solo lo dibuja. Todo lo que se lee (ejes y lecturas) viene hecho,
 * así que dibujarlo no decide nada.
 */
data class ChartModel(
    /** Descripción para lectores de pantalla. */
    val label: String,
    val xLabels: List<String>,
    val series: List<ChartSeries>,
    /** Lectura sin punto elegido. */
    val summary: Readout,
    /** Lectura de cada punto, alineada con [xLabels]. */
    val readouts: List<Readout>,
    val decimals: Int = 0,
    val band: ChartBand? = null,
    val reference: ChartReference? = null,
    /** Las series de barras se apilan en orden. */
    val isStacked: Boolean = false,
    /** Marca horizontal por barra (p. ej. kcal del plan). */
    val targets: List<Double?>? = null,
    /** Puntos aún en curso (semana o día sin acabar): se pintan más claros. */
    val partial: Set<Int> = emptySet(),
    /** Alto en píxeles CSS. */
    val height: Int = DEFAULT_HEIGHT,
    /** Etiquetas del eje X como mucho. */
    val xTicks: Int = DEFAULT_X_TICKS,
    val emptyText: String = "Aún no hay datos suficientes",
) {
    val size: Int get() = xLabels.size

    /** Lectura del punto [index], o el resumen si no hay punto elegido. */
    fun readout(index: Int?): Readout = if (index == null) summary else readouts[index]

    companion object {
        const val DEFAULT_HEIGHT = 176
        const val DEFAULT_X_TICKS = 4
    }
}
