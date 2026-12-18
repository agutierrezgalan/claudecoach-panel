package coach.feature.panel.strength

import coach.core.format.grouped
import coach.core.format.shortDate
import coach.core.format.weekLabel
import coach.core.ui.Tone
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

    fun review(r: Revision): ReviewView {
        val (tone, label) = when (r.tono) {
            "bien" -> Tone.GOOD to "Bien"
            "ojo" -> Tone.WARN to "Ojo"
            "mal" -> Tone.BAD to "A revisar"
            else -> Tone.MUTED to "Revisión"
        }
        return ReviewView(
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
            changes = r.cambios.map { ChangeView(it.ejercicio, "${it.antes} → ${it.despues}", it.motivo) },
            focus = r.foco,
            nextWeek = if (r.descarga) "La semana que viene es de descarga" else null,
        )
    }

    /** La revisión más reciente (la que se enseña). */
    fun latestReview(revs: List<Revision>): ReviewView? = revs.maxByOrNull { it.semana }?.let { review(it) }
}
