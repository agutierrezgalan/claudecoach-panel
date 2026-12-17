package coach.feature.panel.today

import coach.core.format.es
import coach.core.format.hoursClock
import coach.core.format.hoursMinutes
import coach.core.format.signedEs
import coach.core.format.weekLabel
import coach.core.ui.Tone
import coach.data.panel.Dia
import coach.data.panel.Metricas
import coach.feature.panel.Presenters
/** Tarjeta de cifra con su tendencia: valor grande, estado (icono + palabra), detalle y minigráfico. */
data class KpiCard(
    val key: String,
    val label: String,
    val value: String,
    val unit: String,
    val state: String?,
    val tone: Tone,
    val caption: String,
    /** Valores del minigráfico, del más viejo al más nuevo (null = sin dato ese día). */
    val spark: List<Double?>,
    /** Franja de tu normalidad (HRV). */
    val band: Pair<Double, Double>? = null,
    /** Línea de referencia (objetivo de sueño). */
    val reference: Double? = null,
    /** Minigráfico de barras (volúmenes) en vez de línea (estados). */
    val bars: Boolean = false,
)

/** Días que se ven en las tarjetas de Hoy. */
const val SPARK_DAYS = 14

/** Días del minigráfico de peso (los pesajes son menos frecuentes). */
private const val WEIGHT_SPARK_DAYS = 28

/** Señal de la preparación -> tarjeta: lo que dice el semáforo con su cifra y los últimos 14 días. */
fun Presenters.signalCards(m: Metricas, days: List<Dia>): List<KpiCard> {
    val bySignal = m.preparacion.senales.associateBy { it.senal }
    fun state(key: String): Pair<String, Tone> = when (bySignal[key]?.alerta) {
        null -> "Sin datos" to Tone.MUTED
        true -> "Fuera de tu normalidad" to Tone.WARN
        false -> "En tu normalidad" to Tone.GOOD
    }
    val recent = days.takeLast(SPARK_DAYS)
    val r = m.recuperacion
    val lo = r.hrv.base?.getOrNull(0)
    val hi = r.hrv.base?.getOrNull(1)
    val target = m.umbrales.suenoObjetivo
    val (hrvState, hrvTone) = state("hrv")
    val (sleepState, sleepTone) = state("sueno")
    val (rhrState, rhrTone) = state("fc_reposo")
    return listOf(
        KpiCard(
            "hrv", "HRV", r.hrv.m7.es(0), "ms · media 7 noches", hrvState, hrvTone,
            if (lo != null && hi != null) "Tu rango base ${lo.es(0)}-${hi.es(0)} ms" else "Aún sin rango base",
            recent.map { it.hrv }, band = if (lo != null && hi != null) lo to hi else null,
        ),
        KpiCard(
            "sueno", "Sueño", hoursClock(r.sueno.h7), "h · media 7 noches", sleepState, sleepTone,
            listOfNotNull(
                "${r.sueno.nochesCortas} noches por debajo de ${target.es()} h",
                r.sueno.h28?.let { "28 días: ${hoursMinutes(it)}" },
            ).joinToString(" · "),
            recent.map { it.sueno }, reference = target, bars = true,
        ),
        KpiCard(
            "fc_reposo",
            "FC en reposo",
            r.fcReposo.m7.es(0),
            "ppm · media 7 días",
            rhrState,
            rhrTone,
            r.fcReposo.m28?.let { "28 días: ${it.es()} ppm" } ?: "Sin media de 28 días",
            recent.map { it.fcr },
        ),
    )
}

/** La semana en cuatro cifras: km, series de fuerza, peso y gasto, cada una con su tendencia. */
fun Presenters.weekTiles(m: Metricas, days: List<Dia>): List<KpiCard> {
    val tiles = mutableListOf<KpiCard>()
    val runs = m.carrera.semanas
    runs.lastOrNull()?.let { cur ->
        val prev = runs.getOrNull(runs.size - 2)
        tiles += KpiCard(
            "km", "Carrera", cur.km.es(), "km", null, Tone.MUTED,
            "${cur.salidas} salidas" + prev?.let { " · ${weekLabel(it.semana)}: ${it.km.es()} km" }.orEmpty(),
            runs.map { it.km }, bars = true,
        )
    }
    val gym = m.fuerza.semanas
    gym.lastOrNull()?.let { cur ->
        val prev = gym.getOrNull(gym.size - 2)
        tiles += KpiCard(
            "series", "Fuerza", cur.series.toString(), "series", null, Tone.MUTED,
            "${cur.sesiones} sesiones" + prev?.let { " · ${weekLabel(it.semana)}: ${it.series}" }.orEmpty(),
            gym.map { it.series.toDouble() }, bars = true,
        )
    }
    val c = m.composicion
    val r = c.ritmo
    val rate = (r?.kgSemana ?: c.kgSemana)?.let { signedEs(it, 2) + " kg/sem" }
    val range = when (r?.enRango) {
        true -> "en rango"
        false -> "fuera de rango"
        null -> null
    }
    val weightSpark = days.takeLast(WEIGHT_SPARK_DAYS).map { it.peso }
    if (c.peso7 != null) {
        tiles += KpiCard(
            "peso",
            "Peso",
            c.peso7.es(),
            "kg · media 7 días",
            null,
            when (r?.enRango) {
                true -> Tone.GOOD
                false -> Tone.WARN
                null -> Tone.MUTED
            },
            listOfNotNull(rate, range).joinToString(" · ").ifEmpty { "Sin ritmo calculable" },
            weightSpark,
        )
    } else {
        val w = weightTile(c)
        tiles += KpiCard("peso", "Peso", w.value, w.unit.trim(), null, w.tone ?: Tone.MUTED, w.sub ?: w.label, weightSpark)
    }
    m.energia?.let { e ->
        val mm = e.media7d
        if (mm.gasto != null) {
            tiles += KpiCard(
                "kcal", "Gasto", mm.gasto.es(0), "kcal/día · ${mm.dias} días", null, Tone.MUTED,
                mm.plan?.let { "Plan ${it.es(0)}" } ?: "Sin plan de dieta",
                e.dias.map { it.total }, bars = true,
            )
        }
    }
    return tiles
}
