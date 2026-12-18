package coach.core.format

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/** Cifras a partir de las cuales se agrupan los miles (norma RAE). */
private const val GROUPING_FROM_DIGITS = 5
private const val DIGITS_PER_GROUP = 3

/** Posiciones del día y del mes en «2026-11-04». */
private const val ISO_DATE_LENGTH = 10

@Suppress("MagicNumber") // las posiciones son la definición del formato ISO
private val ISO_DAY = 8 until 10

@Suppress("MagicNumber") // ídem
private val ISO_MONTH = 5 until 7

/** Formato numérico español (coma decimal), en Kotlin puro para que sea determinista y testeable. */
fun Double?.es(maxDecimals: Int = 1, suffix: String = ""): String {
    if (this == null || isNaN() || isInfinite()) return "—"
    val factor = 10.0.pow(maxDecimals).roundToLong()
    val scaled = (abs(this) * factor).roundToLong()
    val whole = scaled / factor
    val fraction = (scaled % factor).toString().padStart(maxDecimals, '0').trimEnd('0')
    val sign = if (this < 0 && scaled != 0L) "-" else ""
    return sign + whole + (if (fraction.isEmpty()) "" else ",$fraction") + suffix
}

/** Miles con punto a partir de 5 cifras (norma RAE: 9500, pero 24.457). */
fun Int.grouped(): String {
    val digits = abs(this).toString()
    if (digits.length < GROUPING_FROM_DIGITS) return toString()
    val body = digits.reversed().chunked(DIGITS_PER_GROUP).joinToString(".").reversed()
    return (if (this < 0) "-" else "") + body
}

fun weekLabel(isoWeek: String): String = "S" + isoWeek.substringAfter("-W")

/** "2026-11-04" -> "04/11" (sin depender de Intl, para poder testearlo). */
fun shortDate(iso: String): String = if (iso.length >= ISO_DATE_LENGTH) "${iso.substring(ISO_DAY)}/${iso.substring(ISO_MONTH)}" else iso

/** Con signo: «+0,11», «-1». */
fun signedEs(value: Double, decimals: Int = 1): String {
    val text = value.es(decimals)
    return if (value > 0 && text != "0") "+$text" else text
}
