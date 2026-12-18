package coach.ui.dom

import kotlinx.browser.document
import org.w3c.dom.Element
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLOptionElement

// Utilidades DOM tipadas. Los datos SIEMPRE entran como textContent o atributos, nunca como HTML.

private const val SVG_NAMESPACE = "http://www.w3.org/2000/svg"

/** Elemento obligatorio de index.html con su tipo comprobado. */
internal inline fun <reified T : Element> required(id: String): T =
    document.getElementById(id) as? T ?: error("index.html: falta #$id o no es ${T::class.simpleName}")

/** Elemento HTML nuevo con su clase CSS y su texto. */
internal fun el(tag: String, cssClass: String? = null, text: String? = null): HTMLElement = create(tag, cssClass, text)

/** Botón nuevo (quien lo crea decide su type). */
internal fun button(cssClass: String? = null, text: String? = null): HTMLButtonElement = create("button", cssClass, text)

/** Campo nuevo de [type] (checkbox, text…). */
internal fun input(type: String): HTMLInputElement {
    val input = create<HTMLInputElement>("input", null, null)
    input.type = type
    return input
}

/** Opción de un desplegable: lo que se lee y su valor. */
internal fun option(label: String, value: String): HTMLOptionElement {
    val option = create<HTMLOptionElement>("option", null, label)
    option.value = value
    return option
}

private inline fun <reified T : HTMLElement> create(tag: String, cssClass: String?, text: String?): T {
    val element = document.createElement(tag) as? T ?: error("<$tag> no es ${T::class.simpleName}")
    if (cssClass != null) element.className = cssClass
    if (text != null) element.textContent = text
    return element
}

/** Elemento SVG con sus atributos en ese orden; con [parent], ya añadido a él. */
internal fun svg(tag: String, attributes: Map<String, Any> = emptyMap(), parent: Element? = null, text: String? = null): Element {
    val element = document.createElementNS(SVG_NAMESPACE, tag)
    for ((name, value) in attributes) element.setAttribute(name, value.toString())
    if (text != null) element.textContent = text
    parent?.appendChild(element)
    return element
}

/** Elementos que casan con [selector], como lista de Kotlin. */
internal fun queryAll(selector: String): List<Element> {
    val nodes = document.querySelectorAll(selector)
    return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
}
