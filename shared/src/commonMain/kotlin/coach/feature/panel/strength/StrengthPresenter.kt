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

/** Cambio de tonelaje frente a la semana anterior, en % entero con signo (sin semana anterior, nada). */
private fun tonnageChange(now: Int, prev: Int?): String? {
    if (prev == null || prev <= 0) return null
    val pct = ((now - prev) * 100.0 / prev).roundToInt()
    if (pct == 0) return "Mismo tonelaje que la semana anterior"
    return (if (pct > 0) "+" else "−") + abs(pct) + " % de tonelaje frente a la semana anterior"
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

    fun muscles(m: Metricas, week: String): List<MuscleRow> {
        val w = m.fuerza.semanas.firstOrNull { it.semana == week } ?: m.fuerza.semanas.lastOrNull() ?: return emptyList()
        val keys = (m.fuerza.volumen.keys + w.porMusculo.keys).distinct()
        return keys.map { k ->
            val target = m.fuerza.volumen[k]?.objetivo
            val lo = target?.getOrNull(0)
            val hi = target?.getOrNull(1)
            val sets = w.porMusculo[k] ?: 0.0
            val status = when {
                lo == null || hi == null -> MuscleStatus.NONE
                sets < lo -> MuscleStatus.LOW
                sets > hi -> MuscleStatus.HIGH
                else -> MuscleStatus.OK
            }
            MuscleRow(k, muscleName(k), sets, lo, hi, status)
        }.filter { it.sets > 0 || (it.targetLow ?: 0.0) > 0 }
    }

    fun changeTone(changePct: Double?): Tone = when {
        changePct == null -> Tone.MUTED
        changePct >= 0 -> Tone.GOOD
        changePct <= -5 -> Tone.BAD
        else -> Tone.WARN
    }

    fun review(r: Revision): ReviewModel {
        val (tone, label) = when (r.tono) {
            "bien" -> Tone.GOOD to "Bien"
            "ojo" -> Tone.WARN to "Ojo"
            "mal" -> Tone.BAD to "A revisar"
            else -> Tone.MUTED to "Revisión"
        }
        return ReviewModel(
            week = "${weekLabel(r.semana)} · ${shortDate(r.desde)}–${shortDate(r.hasta)}",
            title = r.titulo,
            tone = tone,
            toneLabel = label,
            figures = listOf(
                "Sesiones" to "${r.sesiones.hechas}/${r.sesiones.plan}",
                "Series" to r.series.toString(),
                "Tonelaje (kg)" to r.tonelajeKg.grouped(),
            ),
            tonnageChange = tonnageChange(r.tonelajeKg, r.tonelajePrevKg),
            records = r.records,
            good = r.bien,
            changes = r.cambios.map { ChangeModel(it.ejercicio, "${it.antes} → ${it.despues}", it.motivo) },
            focus = r.foco,
            nextWeek = if (r.descarga) "La semana que viene es de descarga" else null,
        )
    }

    /** La revisión más reciente (la que se enseña). */
    fun latestReview(revs: List<Revision>): ReviewModel? = revs.maxByOrNull { it.semana }?.let { review(it) }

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

    private fun e1rmRow(e: E1rm, weeks: List<String>): E1rmRow {
        val last = e.ultima
        val weekly = weeks.map { e.porSemana[it] }
        val change = e.cambio
        return E1rmRow(
            exercise = e.ejercicio,
            summary = "e1RM ${e.reciente.es(1, " kg")}" + if (last != null) " · últ. ${last.kg.es(1, " kg")} × ${last.reps ?: "—"}" else "",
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
            chart = e1rmChart(e, weeks, weekly),
        )
    }

    private fun e1rmChart(e: E1rm, weeks: List<String>, weekly: List<Double?>) = ChartModel(
        label = "e1RM de ${e.ejercicio} por semana",
        xLabels = weeks.map(::weekLabel),
        series = listOf(ChartSeries("e1RM", ChartColor.GYM, weekly, Mark.AREA, connectsGaps = true)),
        summary = Readout("Mejor e1RM por semana", listOf(ReadoutItem(ChartColor.GYM, "ahora ${e.reciente.es(1, " kg")}"))),
        readouts = weeks.mapIndexed { index, week ->
            Readout("Semana ${weekLabel(week)}", listOf(ReadoutItem(ChartColor.GYM, weekly[index]?.es(1, " kg") ?: "sin series")))
        },
        height = E1RM_CHART_HEIGHT,
    )

    private const val E1RM_CHART_HEIGHT = 150
}
