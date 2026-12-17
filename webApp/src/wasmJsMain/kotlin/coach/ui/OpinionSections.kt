package coach.ui

import coach.feature.panel.opinion.OpinionView
import org.w3c.dom.HTMLElement

// Opinión del coach tras un entreno: misma tarjeta en Hoy (la última), Carrera y Fuerza (la última de cada tipo).

fun renderOpinion(key: String, heading: String, v: OpinionView?) {
    val card = required<HTMLElement>("op-$key-card")
    card.setVisible(v != null)
    if (v == null) return
    titleWithPill(required("op-$key-title"), heading, v.toneLabel, v.tone)
    val host = required<HTMLElement>("op-$key")
    host.clear()
    host.add(el("p", "op-meta", listOf(v.kind, dayLabel(v.date), v.time).filter { it.isNotEmpty() }.joinToString(" · ")))
    host.add(el("p", "op-session", v.title))
    host.add(el("p", "op-verdict", v.verdict))
    val ul = host.add(el("ul", "op-points"))
    for (t in v.points) ul.add(el("li", null, t))
    notes(host.add(el("ul", "notes")) as HTMLElement, v.warnings, Icon.ALERT)
}
