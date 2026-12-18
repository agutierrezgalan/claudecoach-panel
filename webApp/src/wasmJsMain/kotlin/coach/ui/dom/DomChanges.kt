package coach.ui.dom

import org.w3c.dom.Element
import org.w3c.dom.HTMLElement

// Cambios en elementos ya creados. Los datos SIEMPRE entran como textContent o atributos, nunca como HTML.

/** Añade [child] al final y lo devuelve, para seguir rellenándolo. */
internal fun <T : Element> Element.add(child: T): T {
    appendChild(child)
    return child
}

internal fun Element.clear() {
    while (true) removeChild(firstChild ?: break)
}

internal fun HTMLElement.css(property: String, value: String) = style.setProperty(property, value)

internal fun HTMLElement.setVisible(isVisible: Boolean) {
    hidden = !isVisible
}

/** Texto de #[id]; sin texto, el elemento se oculta. */
internal fun setTextOrHide(id: String, text: String?) {
    val element = required<HTMLElement>(id)
    element.textContent = text.orEmpty()
    element.hidden = text == null
}
