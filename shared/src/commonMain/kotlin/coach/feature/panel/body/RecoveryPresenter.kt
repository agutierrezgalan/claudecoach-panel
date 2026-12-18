package coach.feature.panel.body

import coach.core.format.es
import coach.core.format.hoursMinutes
import coach.core.ui.DateLabels
import coach.core.ui.chart.ChartBand
import coach.core.ui.chart.ChartReference
import coach.core.ui.chart.TrendCharts
import coach.data.panel.Dia

/**
 * Pestaña Cuerpo, bloque de recuperación: tendencias diarias y tabla.
 *
 * Funciones puras: datos del contrato -> modelos de vista.
 */
object RecoveryPresenter {
    /** Gráficos de los últimos [shownDays] días (14, 28 o 56) y tabla de todos los días. */
    fun recovery(allDays: List<Dia>, shownDays: Int, sleepTarget: Double, dates: DateLabels): RecoveryModel {
        val days = allDays.takeLast(shownDays)
        val isoDates = days.map { it.d }
        return RecoveryModel(
            hrv = TrendCharts.daily(
                isoDates,
                days.map { it.hrv },
                "HRV",
                " ms",
                dates,
                normalRange = ChartBand(days.map { it.hrvLo }, days.map { it.hrvHi }),
            ),
            sleep = TrendCharts.daily(
                isoDates,
                days.map { it.sueno },
                "Sueño",
                " h",
                dates,
                isBars = true,
                reference = ChartReference(sleepTarget, "objetivo ${sleepTarget.es()} h"),
                format = ::hoursMinutes,
            ),
            restingHeartRate = TrendCharts.daily(isoDates, days.map { it.fcr }, "FC en reposo", " ppm", dates),
            weight = TrendCharts.daily(isoDates, days.map { it.peso }, "Peso", " kg", dates, decimals = 1),
            table = allDays.reversed().map { dailyRow(it, dates) },
        )
    }

    private fun dailyRow(day: Dia, dates: DateLabels) = DailyRow(
        day = dates.shortDay(day.d),
        sleep = day.sueno?.let(::hoursMinutes) ?: "—",
        hrv = day.hrv.es(),
        restingHeartRate = day.fcr.es(),
        weight = day.peso.es(2),
        km = day.km.es(),
        gym = if ((day.gym ?: 0) > 0) "sí" else "",
    )
}
