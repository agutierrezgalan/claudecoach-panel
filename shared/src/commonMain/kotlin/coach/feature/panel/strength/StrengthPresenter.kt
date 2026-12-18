package coach.feature.panel.strength

import coach.core.format.es
import coach.core.format.grouped
import coach.core.format.shortDate
import coach.core.format.weekLabel
import coach.core.ui.Tone
import coach.core.ui.chart.ChartColor
import coach.core.ui.chart.ChartModel
import coach.core.ui.chart.ChartSeries
import coach.core.ui.chart.Mark
import coach.core.ui.chart.Readout
import coach.core.ui.chart.ReadoutItem
import coach.data.panel.E1rm
import coach.data.panel.Fuerza
import coach.data.panel.Metricas
import coach.data.panel.Revision
import kotlin.math.abs
import kotlin.math.roundToInt

private const val PERCENT = 100.0

/** Caída del e1RM (en %) a partir de la cual el cambio sale en rojo; entre esto y 0, en ámbar. */
private const val STRONG_DROP_PCT = -5

/** Cambio de tonelaje frente a la semana anterior, en % entero con signo (sin semana anterior, nada). */
private fun tonnageChange(now: Int, previous: Int?): String? {
    if (previous == null || previous <= 0) return null
    val percent = ((now - previous) * PERCENT / previous).roundToInt()
    return when {
        percent == 0 -> "Mismo tonelaje que la semana anterior"
        else -> (if (percent > 0) "+" else "−") + abs(percent) + " % de tonelaje frente a la semana anterior"
    }
}

/**
 * Pestaña Fuerza: series por músculo frente al objetivo, tono del e1RM y revisión semanal.
 *
 * Funciones puras: datos del contrato -> modelos de vista.
 */
object StrengthPresenter {
    private val MUSCLES = mapOf(
        "pecho" to "Pecho", "espalda" to "Espalda", "hombro_anterior" to "Hombro ant.",
        "hombro_lateral" to "Hombro lat.", "hombro_posterior" to "Hombro post.", "biceps" to "Bíceps",
        "triceps" to "Tríceps", "antebrazo" to "Antebrazo", "trapecio" to "Trapecio",
        "cuadriceps" to "Cuádriceps", "isquios" to "Isquios", "gluteos" to "Glúteos",
        "aductores" to "Aductores", "gemelos" to "Gemelos", "core" to "Core", "lumbar" to "Lumbar",
    )

    fun muscleName(key: String): String = MUSCLES[key] ?: key

    fun muscles(metrics: Metricas, week: String): List<MuscleRow> {
        val strength = metrics.fuerza
        val shown = strength.semanas.firstOrNull { it.semana == week } ?: strength.semanas.lastOrNull() ?: return emptyList()
        val keys = (strength.volumen.keys + shown.porMusculo.keys).distinct()
        return keys.map { muscle ->
            val target = strength.volumen[muscle]?.objetivo
            val low = target?.getOrNull(0)
            val high = target?.getOrNull(1)
            val sets = shown.porMusculo[muscle] ?: 0.0
            val status = when {
                low == null || high == null -> MuscleStatus.NONE
                sets < low -> MuscleStatus.LOW
                sets > high -> MuscleStatus.HIGH
                else -> MuscleStatus.OK
            }
            MuscleRow(muscle, muscleName(muscle), sets, low, high, status)
        }.filter { it.sets > 0 || (it.targetLow ?: 0.0) > 0 }
    }

    fun changeTone(changePct: Double?): Tone = when {
        changePct == null -> Tone.MUTED
        changePct >= 0 -> Tone.GOOD
        changePct <= STRONG_DROP_PCT -> Tone.BAD
        else -> Tone.WARN
    }

    fun review(review: Revision): ReviewModel {
        val (tone, label) = when (review.tono) {
            "bien" -> Tone.GOOD to "Bien"
            "ojo" -> Tone.WARN to "Ojo"
            "mal" -> Tone.BAD to "A revisar"
            else -> Tone.MUTED to "Revisión"
        }
        return ReviewModel(
            week = "${weekLabel(review.semana)} · ${shortDate(review.desde)}–${shortDate(review.hasta)}",
            title = review.titulo,
            tone = tone,
            toneLabel = label,
            figures = listOf(
                "Sesiones" to "${review.sesiones.hechas}/${review.sesiones.plan}",
                "Series" to review.series.toString(),
                "Tonelaje (kg)" to review.tonelajeKg.grouped(),
            ),
            tonnageChange = tonnageChange(review.tonelajeKg, review.tonelajePrevKg),
            records = review.records,
            good = review.bien,
            changes = review.cambios.map { ChangeModel(it.ejercicio, "${it.antes} → ${it.despues}", it.motivo) },
            focus = review.foco,
            nextWeek = if (review.descarga) "La semana que viene es de descarga" else null,
        )
    }

    /** La revisión más reciente (la que se enseña). */
    fun latestReview(reviews: List<Revision>): ReviewModel? = reviews.maxByOrNull { it.semana }?.let { review(it) }

    /** Semanas del selector, de la más nueva a la más vieja; la actual dice «(en curso)». */
    fun weekOptions(fuerza: Fuerza, currentWeek: String): List<WeekOption> = fuerza.semanas.reversed().map {
        WeekOption(it.semana, weekLabel(it.semana) + if (it.semana == currentWeek) " (en curso)" else "")
    }

    /**
     * Semana que se enseña: la elegida o, si no, la última completa. Si no está entre las opciones, ninguna
     * («»): entonces [muscles] cae en la última semana con datos.
     */
    fun shownWeek(fuerza: Fuerza, selectedWeek: String?): String {
        val wanted = selectedWeek ?: fuerza.semanaCompleta
        return wanted.takeIf { week -> fuerza.semanas.any { it.semana == week } }.orEmpty()
    }

    /** e1RM de cada ejercicio: cifra reciente, último registro, cambio y mejor marca por semana. */
    fun e1rmRows(fuerza: Fuerza): List<E1rmRow> {
        val weeks = fuerza.semanas.map { it.semana }
        return fuerza.e1rm.map { e1rmRow(it, weeks) }
    }

    private fun e1rmRow(e1rm: E1rm, weeks: List<String>): E1rmRow {
        val last = e1rm.ultima
        val weekly = weeks.map { e1rm.porSemana[it] }
        val change = e1rm.cambio
        return E1rmRow(
            exercise = e1rm.ejercicio,
            summary =
            "e1RM ${e1rm.reciente.es(1, " kg")}" + if (last != null) " · últ. ${last.kg.es(1, " kg")} × ${last.reps ?: "—"}" else "",
            weekly = weekly,
            trend = when {
                change == null -> null
                change > 0 -> Trend.UP
                change < 0 -> Trend.DOWN
                else -> null
            },
            change = if (change == null) "—" else abs(change).es(1, " %"),
            changeTone = changeTone(change),
            changeLabel = if (change == null) "sin cambio calculable" else "cambio ${change.es(1)} %",
            chart = e1rmChart(e1rm, weeks, weekly),
        )
    }

    private fun e1rmChart(e1rm: E1rm, weeks: List<String>, weekly: List<Double?>) = ChartModel(
        label = "e1RM de ${e1rm.ejercicio} por semana",
        xLabels = weeks.map(::weekLabel),
        series = listOf(ChartSeries("e1RM", ChartColor.GYM, weekly, Mark.AREA, connectsGaps = true)),
        summary = Readout("Mejor e1RM por semana", listOf(ReadoutItem(ChartColor.GYM, "ahora ${e1rm.reciente.es(1, " kg")}"))),
        readouts = weeks.mapIndexed { index, week ->
            Readout("Semana ${weekLabel(week)}", listOf(ReadoutItem(ChartColor.GYM, weekly[index]?.es(1, " kg") ?: "sin series")))
        },
        height = E1RM_CHART_HEIGHT,
    )

    private const val E1RM_CHART_HEIGHT = 150
}
