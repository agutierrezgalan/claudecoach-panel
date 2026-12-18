package coach.ui.panel.strength

import coach.feature.panel.strength.ReviewModel
import coach.ui.components.figures
import coach.ui.components.notes
import coach.ui.components.titleWithPill
import coach.ui.dom.Icon
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.el
import coach.ui.dom.required
import coach.ui.dom.setVisible
import org.w3c.dom.HTMLElement

private const val TITLE = "Revisión de la semana"
private const val WENT_WELL = "Lo que fue bien"
private const val RECORDS = "Récords"
private const val NEXT_WEEK = "Semana que viene"
private const val NO_CHANGES = "Sin cambios en las rutinas."
private const val FOCUS = "Foco"

/** Revisión semanal: veredicto, cifras de la semana y qué cambia en la siguiente (antes → después y por qué). */
internal fun renderReviewCard(review: ReviewModel?) {
    required<HTMLElement>("rev-card").setVisible(review != null)
    if (review == null) return
    titleWithPill(required("rev-title"), TITLE, review.toneLabel, review.tone)
    val host = required<HTMLElement>("rev")
    host.clear()
    host.add(el("p", "op-meta", review.week))
    host.add(el("p", "op-verdict", review.title))
    figures(host.add(el("div", "figs")), review.figures)
    review.tonnageChange?.let { host.add(el("p", "rev-delta", it)) }

    addHeading(host, WENT_WELL)
    addPoints(host, review.good)
    if (review.records.isNotEmpty()) {
        addHeading(host, RECORDS)
        notes(host.add(el("ul", "notes")), review.records, Icon.UP)
    }

    addHeading(host, NEXT_WEEK)
    review.nextWeek?.let { notes(host.add(el("ul", "notes")), listOf(it), Icon.CLOCK) }
    // La descarga ya cambia las series de todo: «sin cambios» solo cuando la semana sigue igual
    if (review.changes.isEmpty() && review.nextWeek == null) host.add(el("p", "rev-none", NO_CHANGES))
    if (review.changes.isNotEmpty()) {
        val list = host.add(el("ul", "rev-changes"))
        for (change in review.changes) {
            val item = list.add(el("li"))
            item.add(el("div", "rev-ex", change.exercise))
            item.add(el("div", "rev-to", change.fromTo))
            item.add(el("div", "rev-why", change.reason))
        }
    }

    addHeading(host, FOCUS)
    addPoints(host, review.focus)
}

private fun addHeading(host: HTMLElement, text: String) {
    host.add(el("h3", "rev-h", text))
}

private fun addPoints(host: HTMLElement, points: List<String>) {
    val list = host.add(el("ul", "op-points"))
    for (point in points) list.add(el("li", null, point))
}
