package coach.ui.notebook

import coach.feature.notebook.BlockCard
import coach.feature.notebook.BlockProgress
import coach.feature.notebook.NotebookAction
import coach.feature.notebook.NotebookContent
import coach.feature.notebook.NotebookPresenter
import coach.ui.dom.Icon
import coach.ui.dom.add
import coach.ui.dom.button
import coach.ui.dom.css
import coach.ui.dom.el
import coach.ui.dom.icon
import coach.ui.dom.queryAll
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.events.Event

private const val EMPTY = "Aún no hay nada aquí. Toca «Editar» para añadir un bloque."
private const val ADD_BLOCK = "Añadir bloque"
private const val ADD_EXERCISE = "Añadir ejercicio"

/**
 * Apartados con bloques (y Recuperación al editarla): la barra de progreso y una tarjeta numerada por bloque.
 * Al editar, cada tarjeta lleva subir, bajar y editar, y la página, «Añadir bloque».
 */
internal class BlockList(private val page: HTMLElement, private val onAction: (NotebookAction) -> Unit) {
    private val exercises = ExerciseItems(onAction)

    fun collapseAll() = exercises.collapseAll()

    fun build(cards: List<BlockCard>, isEditing: Boolean) {
        if (!isEditing && cards.isNotEmpty()) page.add(progressBar(NotebookPresenter.progress(cards)))
        cards.forEachIndexed { index, card -> page.add(blockCard(card, index, isEditing)) }
        if (cards.isEmpty()) page.add(el("p", "nb-empty", EMPTY))
        if (isEditing) {
            val add = addButton(ADD_BLOCK, "nb-add block")
            add.css("--i", cards.size.toString())
            add.addEventListener("click", { _: Event -> onAction(NotebookAction.EditBlock(null)) })
            page.add(add)
        }
    }

    /** Casillas «hecho» al día sin reconstruir (incluida la que el usuario acaba de tocar). */
    fun patchDone(ready: NotebookContent.Ready) {
        for (row in queryAll("#nb-page .nb-ex")) {
            val isDone = ready.isDone(row.getAttribute("data-id"))
            row.classList.toggle("done", isDone)
            (row.querySelector("input") as? HTMLInputElement)?.checked = isDone
        }
    }

    fun patchProgress(cards: List<BlockCard>) {
        page.querySelector(".nb-progress")?.let { old -> page.replaceChild(progressBar(NotebookPresenter.progress(cards)), old) }
    }

    private fun progressBar(progress: BlockProgress): HTMLElement {
        val box = el("div", "nb-progress")
        box.add(el("span", "nb-progress-text", progress.text))
        val bar = box.add(el("i", "nb-progress-bar"))
        bar.setAttribute("aria-hidden", "true")
        val fill = bar.add(el("b"))
        fill.css("--p", progress.fraction?.toString() ?: "0")
        box.classList.toggle("complete", progress.isComplete)
        return box
    }

    private fun blockCard(card: BlockCard, index: Int, isEditing: Boolean): HTMLElement {
        val article = el("article", "nb-card")
        article.css("--i", index.toString())
        article.setAttribute("data-block", card.id)
        val head = article.add(el("header", "nb-card-head"))
        head.add(el("span", "nb-num", card.number))
        val title = head.add(el("div", "nb-card-title"))
        title.add(el("h3", null, card.title))
        if (card.isBackToBack) title.add(el("p", "nb-seq", "De seguido · ${card.exercises.size} ejercicios"))
        if (isEditing) head.add(blockTools(card))
        val list = article.add(el("ol", if (card.isBackToBack) "nb-list seguido" else "nb-list"))
        card.exercises.forEachIndexed { index, exercise ->
            list.add(exercises.row(exercise, isEditing, isFirst = index == 0, isLast = index == card.exercises.lastIndex))
        }
        if (isEditing) {
            val add = addButton(ADD_EXERCISE, "nb-add")
            add.addEventListener("click", { _: Event -> onAction(NotebookAction.EditExercise(null, card.id)) })
            article.add(add)
        }
        return article
    }

    private fun blockTools(card: BlockCard): HTMLElement {
        val tools = el("div", "nb-tools")
        tools.add(toolButton(Icon.UP, "Subir bloque", !card.isFirst) { onAction(NotebookAction.MoveBlock(card.id, -1)) })
        tools.add(toolButton(Icon.DOWN, "Bajar bloque", !card.isLast) { onAction(NotebookAction.MoveBlock(card.id, 1)) })
        tools.add(toolButton(Icon.PENCIL, "Editar bloque", true) { onAction(NotebookAction.EditBlock(card.id)) })
        return tools
    }

    private fun addButton(text: String, cssClass: String): HTMLButtonElement {
        val add = button(cssClass)
        add.type = "button"
        add.add(icon(Icon.PLUS))
        add.add(el("span", null, text))
        return add
    }
}

/** Botón de icono de las herramientas de edición; el clic no llega a la fila o tarjeta que lo contiene. */
internal fun toolButton(shape: Icon, label: String, isEnabled: Boolean, onClick: () -> Unit): HTMLButtonElement {
    val tool = button("nb-tool")
    tool.type = "button"
    tool.setAttribute("aria-label", label)
    tool.disabled = !isEnabled
    tool.add(icon(shape))
    tool.addEventListener("click", { event: Event ->
        event.stopPropagation()
        onClick()
    })
    return tool
}
