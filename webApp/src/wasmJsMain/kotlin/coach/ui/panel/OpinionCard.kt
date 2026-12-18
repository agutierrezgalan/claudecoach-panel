package coach.ui.panel

import coach.feature.panel.opinion.OpinionModel
import coach.ui.components.notes
import coach.ui.components.titleWithPill
import coach.ui.dom.Icon
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.el
import coach.ui.dom.required
import coach.ui.dom.setVisible
import org.w3c.dom.HTMLElement

/**
 * Opinión del coach tras un entreno: la misma tarjeta en Hoy (la última), Carrera y Fuerza (la última de cada
 * tipo). [id] es su prefijo en index.html (op-<id>-…).
 */
internal enum class OpinionCard(private val id: String, private val heading: String) {
    TODAY("hoy", "Último entreno"),
    RUNNING("run", "Última carrera"),
    STRENGTH("gym", "Último entreno de fuerza"),
    ;

    /** Sin opinión, la tarjeta se oculta. */
    fun render(opinion: OpinionModel?) {
        required<HTMLElement>("op-$id-card").setVisible(opinion != null)
        if (opinion == null) return
        titleWithPill(required("op-$id-title"), heading, opinion.toneLabel, opinion.tone)
        val host = required<HTMLElement>("op-$id")
        host.clear()
        host.add(el("p", "op-meta", opinion.meta))
        host.add(el("p", "op-session", opinion.title))
        host.add(el("p", "op-verdict", opinion.verdict))
        val points = host.add(el("ul", "op-points"))
        for (point in opinion.points) points.add(el("li", null, point))
        notes(host.add(el("ul", "notes")), opinion.warnings, Icon.ALERT)
    }
}
