package coach.ui

import coach.feature.panel.strength.ReviewModel
import org.w3c.dom.HTMLElement

// Revisión semanal: veredicto, cifras de la semana y qué cambia en la siguiente (antes -> después y por qué).

fun renderReview(v: ReviewModel?) {
    val card = required<HTMLElement>("rev-card")
    card.setVisible(v != null)
    if (v == null) return
    titleWithPill(required("rev-title"), "Revisión de la semana", v.toneLabel, v.tone)
    val host = required<HTMLElement>("rev")
    host.clear()
    host.add(el("p", "op-meta", v.week))
    host.add(el("p", "op-verdict", v.title))
    figures(host.add(el("div", "figs")) as HTMLElement, v.figures)
    v.tonnageChange?.let { host.add(el("p", "rev-delta", it)) }

    host.add(el("h3", "rev-h", "Lo que fue bien"))
    val good = host.add(el("ul", "op-points"))
    for (t in v.good) good.add(el("li", null, t))
    if (v.records.isNotEmpty()) {
        host.add(el("h3", "rev-h", "Récords"))
        notes(host.add(el("ul", "notes")) as HTMLElement, v.records, Icon.UP)
    }

    host.add(el("h3", "rev-h", "Semana que viene"))
    v.nextWeek?.let { notes(host.add(el("ul", "notes")) as HTMLElement, listOf(it), Icon.CLOCK) }
    if (v.changes.isEmpty()) {
        // La descarga ya cambia las series de todo: «sin cambios» solo cuando la semana sigue igual
        if (v.nextWeek == null) host.add(el("p", "rev-none", "Sin cambios en las rutinas."))
    } else {
        val list = host.add(el("ul", "rev-changes"))
        for (c in v.changes) {
            val li = list.add(el("li"))
            li.add(el("div", "rev-ex", c.exercise))
            li.add(el("div", "rev-to", c.fromTo))
            li.add(el("div", "rev-why", c.reason))
        }
    }

    host.add(el("h3", "rev-h", "Foco"))
    val focus = host.add(el("ul", "op-points"))
    for (t in v.focus) focus.add(el("li", null, t))
}
