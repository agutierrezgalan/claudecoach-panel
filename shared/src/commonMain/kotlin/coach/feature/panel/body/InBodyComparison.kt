package coach.feature.panel.body

import coach.core.format.es
import coach.core.format.shortDate
import coach.core.ui.Tone
import coach.data.panel.Inbody
import coach.data.panel.Medicion
import kotlin.math.abs

private val SEGMENTS = listOf("magro_brazos_kg" to "Brazos", "magro_piernas_kg" to "Piernas", "magro_tronco_kg" to "Tronco")

private const val MUSCLE_LOSS_KG = -0.5 // misma regla que la alerta de ClaudeCoach
private const val MUSCLE_STABLE_KG = -0.2 // por debajo de esto es ruido de medida
private const val FAT_GAIN_WHILE_CUTTING_KG = 0.3
private const val FAT_SWING_KG = 1.0

/**
 * La última medición InBody frente a la anterior. Un cambio solo lleva color si las dos se pueden comparar (hay
 * anterior y es el mismo equipo), y el color de la grasa depende de la fase.
 */
internal class InBodyComparison(private val inbody: Inbody, private val latest: Medicion, private val fase: String?) {
    private val previous = inbody.anterior
    private val isComparable = previous != null && inbody.mismoEquipo != false

    /** Las mediciones del mismo equipo que la última: las únicas que se dibujan juntas. */
    val sameDeviceScans: List<Medicion> = inbody.serie.filter { it.equipo == latest.equipo }

    val title: String
        get() = buildString {
            append("InBody ").append(shortDate(latest.fecha))
            latest.equipo?.let { append(" · ").append(it) }
            previous?.let { append(" · vs ").append(shortDate(it.fecha)) }
            inbody.diasEntre?.takeIf { previous != null }?.let { append(" ($it días)") }
        }

    val stats: List<StatDelta>
        get() {
            val muscle = change("masa_muscular_kg")
            val fat = change("masa_grasa_kg")
            val fatLabel = "Grasa" + latest.grasaPct?.let { " · ${it.es(1, " %")}" }.orEmpty()
            return listOf(
                StatDelta("Peso", latest.peso.es(1, " kg"), signed(change("peso_kg")), Tone.MUTED),
                StatDelta("Masa muscular", latest.musculo.es(1, " kg"), signed(muscle), toneOf(muscle, ::muscleTone)),
                StatDelta(fatLabel, latest.grasa.es(1, " kg"), signed(fat), toneOf(fat) { fatTone(it, fase) }),
            )
        }

    /** Músculo de brazos, piernas y tronco: solo los que vienen en la medición. */
    val segments: List<StatDelta>
        get() = SEGMENTS.mapNotNull { (key, label) ->
            change(key)?.let { StatDelta(label, "", signed(it, 2) + " kg", toneOf(it, ::muscleTone)) }
        }

    val note: String?
        get() = when {
            previous == null -> "Primera medición: aún no hay con qué comparar."
            inbody.mismoEquipo == false -> "Equipo distinto al de la medición anterior: compara con cautela."
            else -> null
        }

    /** Aviso bajo las gráficas cuando se han dejado fuera mediciones de otro equipo. */
    val seriesNote: String?
        get() = latest.equipo
            ?.takeIf { sameDeviceScans.size < inbody.serie.size }
            ?.let { "Gráficas: solo mediciones del $it (mismo equipo)" }

    private fun change(key: String): Double? = inbody.cambios?.get(key)

    private fun toneOf(delta: Double?, rule: (Double) -> Tone): Tone = if (isComparable && delta != null) rule(delta) else Tone.MUTED
}

private fun muscleTone(delta: Double): Tone = when {
    delta <= MUSCLE_LOSS_KG -> Tone.WARN
    delta >= MUSCLE_STABLE_KG -> Tone.GOOD
    else -> Tone.MUTED
}

/** En definición o recomposición, bajar grasa es bueno; en volumen o mantenimiento solo avisan los saltos grandes. */
private fun fatTone(delta: Double, fase: String?): Tone = when (fase) {
    "definicion", "recomposicion" -> when {
        delta < 0 -> Tone.GOOD
        delta > FAT_GAIN_WHILE_CUTTING_KG -> Tone.WARN
        else -> Tone.MUTED
    }

    "volumen" -> if (delta > FAT_SWING_KG) Tone.WARN else Tone.MUTED

    else -> if (abs(delta) > FAT_SWING_KG) Tone.WARN else Tone.MUTED
}
