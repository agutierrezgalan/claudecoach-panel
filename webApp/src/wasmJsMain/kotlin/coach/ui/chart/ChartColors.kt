package coach.ui.chart

import coach.core.ui.chart.ChartColor

/** Clase CSS del color de cada entidad (styles.css). */
internal val ChartColor.cssClass: String
    get() = when (this) {
        ChartColor.RUN -> "c-run"
        ChartColor.GYM -> "c-gym"
        ChartColor.BODY -> "c-body"
        ChartColor.INK -> "c-ink"
    }
