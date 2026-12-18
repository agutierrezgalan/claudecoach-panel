package coach.feature.panel.today

import coach.core.format.es
import coach.core.format.signedEs
import coach.core.format.weekLabel
import coach.core.ui.Tone
import coach.data.panel.Composicion
import coach.data.panel.Dia
import coach.data.panel.Energia
import coach.data.panel.Metricas
import coach.data.panel.SemanaCarrera
import coach.data.panel.SemanaFuerza
import coach.feature.panel.body.BodyPresenter

/** Días del minigráfico de peso (los pesajes son menos frecuentes). */
private const val WEIGHT_SPARK_DAYS = 28

/** La semana en cuatro cifras de Hoy: km, series de fuerza, peso y gasto, cada una con su tendencia. */
object WeekSummary {
    /** Sin semanas de carrera o de fuerza, o sin gasto, esa tarjeta no sale; la de peso sale siempre. */
    fun tiles(metrics: Metricas, days: List<Dia>): List<KpiCard> = listOfNotNull(
        runTile(metrics.carrera.semanas),
        strengthTile(metrics.fuerza.semanas),
        weightTile(metrics.composicion, days.takeLast(WEIGHT_SPARK_DAYS).map { it.peso }),
        metrics.energia?.let(::energyTile),
    )

    private fun runTile(weeks: List<SemanaCarrera>): KpiCard? {
        val current = weeks.lastOrNull() ?: return null
        val previous = weeks.getOrNull(weeks.size - 2)
        return KpiCard(
            "km", "Carrera", current.km.es(), "km", null, Tone.MUTED,
            "${current.salidas} salidas" + previous?.let { " · ${weekLabel(it.semana)}: ${it.km.es()} km" }.orEmpty(),
            weeks.map { it.km }, isBars = true,
        )
    }

    private fun strengthTile(weeks: List<SemanaFuerza>): KpiCard? {
        val current = weeks.lastOrNull() ?: return null
        val previous = weeks.getOrNull(weeks.size - 2)
        return KpiCard(
            "series", "Fuerza", current.series.toString(), "series", null, Tone.MUTED,
            "${current.sesiones} sesiones" + previous?.let { " · ${weekLabel(it.semana)}: ${it.series}" }.orEmpty(),
            weeks.map { it.series.toDouble() }, isBars = true,
        )
    }

    /** Con media de 7 días, su ritmo y si está en rango; sin ella, lo mismo que la tarjeta de Cuerpo. */
    private fun weightTile(composicion: Composicion, spark: List<Double?>): KpiCard {
        val average = composicion.peso7
        if (average == null) {
            val tile = BodyPresenter.weightTile(composicion)
            return KpiCard("peso", "Peso", tile.value, tile.unit.trim(), null, tile.tone ?: Tone.MUTED, tile.sub ?: tile.label, spark)
        }
        val rate = composicion.ritmo
        val perWeek = (rate?.kgSemana ?: composicion.kgSemana)?.let { signedEs(it, 2) + " kg/sem" }
        val (range, tone) = when (rate?.enRango) {
            true -> "en rango" to Tone.GOOD
            false -> "fuera de rango" to Tone.WARN
            null -> null to Tone.MUTED
        }
        val detail = listOfNotNull(perWeek, range).joinToString(" · ").ifEmpty { "Sin ritmo calculable" }
        return KpiCard("peso", "Peso", average.es(), "kg · media 7 días", null, tone, detail, spark)
    }

    private fun energyTile(energy: Energia): KpiCard? {
        val average = energy.media7d
        val burned = average.gasto ?: return null
        return KpiCard(
            "kcal", "Gasto", burned.es(0), "kcal/día · ${average.dias} días", null, Tone.MUTED,
            average.plan?.let { "Plan ${it.es(0)}" } ?: "Sin plan de dieta",
            energy.dias.map { it.total }, isBars = true,
        )
    }
}
