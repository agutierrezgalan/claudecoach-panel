package coach.core.format

import kotlin.math.roundToInt

private const val MINUTES_PER_HOUR = 60
private const val SECONDS_PER_MINUTE = 60
private const val SECONDS_PER_HOUR = 3600

/** 6,61 h -> «6:37» (la cifra grande del sueño, como un crono). */
fun hoursClock(hours: Double?): String {
    if (hours == null || hours.isNaN()) return "—"
    val totalMinutes = (hours * MINUTES_PER_HOUR).roundToInt()
    return "${totalMinutes / MINUTES_PER_HOUR}:${twoDigits(totalMinutes % MINUTES_PER_HOUR)}"
}

/** 6,61 h -> «6 h 37 min» (el sueño se lee en horas y minutos). */
fun hoursMinutes(hours: Double?): String {
    if (hours == null || hours.isNaN()) return "—"
    val totalMinutes = (hours * MINUTES_PER_HOUR).roundToInt()
    val wholeHours = totalMinutes / MINUTES_PER_HOUR
    val minutes = totalMinutes % MINUTES_PER_HOUR
    return if (minutes == 0) "$wholeHours h" else "$wholeHours h $minutes min"
}

/** Segundos -> «m:ss» o «h:mm:ss». */
fun clock(seconds: Int): String {
    val hours = seconds / SECONDS_PER_HOUR
    val minutes = seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val secs = twoDigits(seconds % SECONDS_PER_MINUTE)
    return if (hours > 0) "$hours:${twoDigits(minutes)}:$secs" else "$minutes:$secs"
}

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')
