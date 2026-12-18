package coach.feature.panel.today

import coach.core.format.es
import coach.core.format.hoursClock
import coach.core.format.hoursMinutes
import coach.core.format.signedEs
import coach.core.format.weekLabel
import coach.core.ui.DateLabels
import coach.core.ui.Tone
import coach.data.panel.Dia
import coach.data.panel.Estado
import coach.data.panel.Metricas
import coach.data.panel.Nivel
import coach.data.panel.Preparacion
import coach.feature.panel.body.BodyPresenter
import coach.feature.panel.strength.StrengthPresenter

/** Días que se ven en las tarjetas de Hoy. */
const val SPARK_DAYS = 14

/** Días del minigráfico de peso (los pesajes son menos frecuentes). */
private const val WEIGHT_SPARK_DAYS = 28

/**
 * Pestaña Hoy: semáforo de preparación, alertas, tarjetas de señales y resumen de la semana.
 *
 * Funciones puras: datos del contrato -> modelos de vista.
 */
object TodayPresenter {
    private val LEVELS = mapOf(
        Nivel.VERDE to ("Verde" to "Todo en tu normalidad"),
        Nivel.AMARILLO to ("Amarillo" to "Una señal fuera de lo normal"),
        Nivel.ROJO to ("Rojo" to "Toca recuperar"),
    )

    private val SIGNALS = listOf("hrv" to "HRV", "sueno" to "Sueño", "fc_reposo" to "FC en reposo")

    private val VOLUME_ALERT = Regex(""" series en \d{4}-W\d{2} """)

    /** Los motivos de la preparación ya salen en el semáforo: no se repiten como alertas. */
    private val READINESS_ALERT = Regex("""^Preparación """)

    private val SERIOUS = Regex("""[Pp]ico|por debajo|Sueño|FC en reposo|e1RM -|kg/semana""")

    fun readiness(p: Preparacion): ReadinessModel {
        val nivel = p.nivel?.takeIf { p.datosSuficientes }
        val (word, title) = nivel?.let { LEVELS.getValue(it) } ?: ("—" to "Sin datos suficientes")
        val bySignal = p.senales.associateBy { it.senal }
        val signals = SIGNALS.map { (key, label) ->
            val s = bySignal[key]
            when {
                s == null -> SignalRow(key, label, SignalState.MISSING, "Sin datos suficientes todavía")
                s.alerta -> SignalRow(key, label, SignalState.ALERT, s.detalle)
                else -> SignalRow(key, label, SignalState.OK, s.detalle)
            }
        }
        return ReadinessModel(
            nivel = nivel,
            word = word,
            title = title,
            advice = p.consejo?.takeIf { nivel != null }
                ?: "Hacen falta al menos dos de estas señales de los últimos días: HRV, sueño y FC en reposo.",
            signals = signals,
            notices = p.avisos.map { it.detalle },
        )
    }

    fun alerts(m: Metricas): List<AlertItem> {
        val items = m.alertas.filterNot { VOLUME_ALERT.containsMatchIn(it) || READINESS_ALERT.containsMatchIn(it) }
            .map { AlertItem(it, if (SERIOUS.containsMatchIn(it)) Tone.WARN else Tone.MUTED) }
            .toMutableList()
        val week = weekLabel(m.fuerza.semanaCompleta)
        for ((estado, label) in listOf("bajo" to "bajo", "alto" to "alto")) {
            val names = m.fuerza.volumen.filterValues { it.estado == estado }.keys.map(StrengthPresenter::muscleName)
            if (names.isNotEmpty()) items += AlertItem("Volumen $label en $week: ${names.joinToString(", ")}", Tone.WARN)
        }
        return items
    }

    /** Señal de la preparación -> tarjeta: lo que dice el semáforo con su cifra y los últimos 14 días. */
    fun signalCards(m: Metricas, days: List<Dia>): List<KpiCard> {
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
                recent.map { it.sueno }, reference = target, isBars = true,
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
    fun weekTiles(m: Metricas, days: List<Dia>): List<KpiCard> {
        val tiles = mutableListOf<KpiCard>()
        val runs = m.carrera.semanas
        runs.lastOrNull()?.let { cur ->
            val prev = runs.getOrNull(runs.size - 2)
            tiles += KpiCard(
                "km", "Carrera", cur.km.es(), "km", null, Tone.MUTED,
                "${cur.salidas} salidas" + prev?.let { " · ${weekLabel(it.semana)}: ${it.km.es()} km" }.orEmpty(),
                runs.map { it.km }, isBars = true,
            )
        }
        val gym = m.fuerza.semanas
        gym.lastOrNull()?.let { cur ->
            val prev = gym.getOrNull(gym.size - 2)
            tiles += KpiCard(
                "series", "Fuerza", cur.series.toString(), "series", null, Tone.MUTED,
                "${cur.sesiones} sesiones" + prev?.let { " · ${weekLabel(it.semana)}: ${it.series}" }.orEmpty(),
                gym.map { it.series.toDouble() }, isBars = true,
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
            val w = BodyPresenter.weightTile(c)
            tiles += KpiCard("peso", "Peso", w.value, w.unit.trim(), null, w.tone ?: Tone.MUTED, w.sub ?: w.label, weightSpark)
        }
        m.energia?.let { e ->
            val mm = e.media7d
            if (mm.gasto != null) {
                tiles += KpiCard(
                    "kcal", "Gasto", mm.gasto.es(0), "kcal/día · ${mm.dias} días", null, Tone.MUTED,
                    mm.plan?.let { "Plan ${it.es(0)}" } ?: "Sin plan de dieta",
                    e.dias.map { it.total }, isBars = true,
                )
            }
        }
        return tiles
    }

    /** «jue, 26 nov · S48», el número de semana para el dorsal y Garmin/Hevy con su última sincronización. */
    fun header(fecha: String, semana: String, estado: Map<String, Estado>, dates: DateLabels): HeaderModel = HeaderModel(
        subtitle = "${dates.day(fecha)} · ${weekLabel(semana)}",
        weekNumber = semana.substringAfter("-W").trimStart('0'),
        sources = SOURCES.map { (key, name) -> syncSource(name, estado[key]) },
    )

    /** Lo último que llegó de cada fuente, con su fecha. */
    fun freshness(frescura: Map<String, String?>, dates: DateLabels): List<FreshnessRow> =
        frescura.map { (key, date) -> FreshnessRow(FRESHNESS_NAMES[key] ?: key, date?.let(dates::day) ?: "—") }

    private fun syncSource(name: String, estado: Estado?): SyncSource {
        val isSynced = estado?.ok == true
        return SyncSource(
            name = name,
            isSynced = isSynced,
            ariaLabel = name + if (isSynced) " sincronizado" else " sin sincronizar",
            title = when {
                estado == null -> "$name: sin datos"
                isSynced -> "$name: última sincronización ${estado.ultimaOk.orEmpty()}"
                else -> "$name: falló (último OK ${estado.ultimaOk ?: "nunca"})"
            },
        )
    }

    private val SOURCES = listOf("garmin" to "Garmin", "hevy" to "Hevy")

    private val FRESHNESS_NAMES = mapOf(
        "hevy_ultimo_entreno" to "Último entreno (Hevy)",
        "garmin_ultima_actividad" to "Última actividad (Garmin)",
        "garmin_ultimo_sueno" to "Último sueño",
        "garmin_ultimo_hrv" to "Último HRV",
        "garmin_ultimo_peso" to "Último peso",
    )
}
