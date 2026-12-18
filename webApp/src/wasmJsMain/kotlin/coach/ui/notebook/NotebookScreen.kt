package coach.ui.notebook

import coach.data.notebook.Apartado
import coach.data.notebook.Bloque
import coach.feature.notebook.NotebookAction
import coach.feature.notebook.NotebookContent
import coach.feature.notebook.NotebookUiState
import coach.feature.notebook.NotebookViewModel
import coach.ui.dom.add
import coach.ui.dom.button
import coach.ui.dom.clear
import coach.ui.dom.el
import coach.ui.dom.required
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

private const val LOADING = "Abriendo el cuaderno…"
private const val RETRY = "Reintentar"
private const val EDIT = "Editar"
private const val DONE_EDITING = "Listo"

/** Lo construido en la página: mientras no cambie, basta con parchear lo que cambió dentro. */
private sealed interface Built {
    data object Loading : Built

    data class Section(val section: Apartado, val isEditing: Boolean, val blocks: List<Bloque>) : Built
}

/**
 * Pestaña Cuaderno: pinta cada estado del [NotebookViewModel] y le pasa los gestos.
 * Si solo cambian casillas o recuperación, parchea en vez de reconstruir, para no cortar animaciones.
 * Solo de la vista: la entrada animada ([PageEntrance]), lo desplegado ([BlockList]) y el día que se lee ([RecoveryPage]).
 */
internal class NotebookScreen(private val viewModel: NotebookViewModel, private val scope: CoroutineScope) {
    private val page = required<HTMLElement>("nb-page")
    private val status = required<HTMLElement>("nb-status")
    private val editButton = required<HTMLButtonElement>("nb-edit")
    private val tabs = SectionTabs(viewModel::onAction)
    private val blocks = BlockList(page, viewModel::onAction)
    private val recovery = RecoveryPage(page, viewModel::onAction)
    private val sheet = EditorSheet(viewModel::onAction)

    private var shown = NotebookUiState()
    private val entrance = PageEntrance(page)
    private var built: Built? = null

    fun bind() {
        tabs.bind()
        editButton.addEventListener("click", { _: Event -> viewModel.onAction(NotebookAction.ToggleEditing) })
        sheet.bind()
        scope.launch { viewModel.uiState.collect(::render) }
    }

    /** Carga en segundo plano: deja la copia local lista para cuando no haya red. */
    fun preload() = viewModel.onAction(NotebookAction.Preload)

    /** La pestaña se ve: carga si hace falta y entra con la animación escalonada. */
    fun shown() {
        viewModel.onAction(NotebookAction.Shown)
        entrance.inPlace()
        built = null
        renderContent(shown)
    }

    private fun render(state: NotebookUiState) {
        val previous = shown
        shown = state
        if (state.section != previous.section) enterSection(previous.section, state.section)
        if (state.isEditing != previous.isEditing) showEditing(state.isEditing)
        sheet.render(state.editor) // antes que la página: al guardar, el foco vuelve a quien abrió la ficha
        renderContent(state)
    }

    private fun enterSection(from: Apartado, to: Apartado) {
        entrance.slide(from, to)
        blocks.collapseAll()
        recovery.forgetDay()
        tabs.render(to)
        built = null
    }

    private fun showEditing(isEditing: Boolean) {
        editButton.setAttribute("aria-pressed", isEditing.toString())
        editButton.textContent = if (isEditing) DONE_EDITING else EDIT
        page.classList.toggle("editing", isEditing)
        built = null
    }

    private fun renderContent(state: NotebookUiState) {
        when (val content = state.content) {
            NotebookContent.Idle, NotebookContent.Loading -> showLoading()
            is NotebookContent.Failed -> showFailure(content)
            is NotebookContent.Ready -> showNotebook(content, state)
        }
    }

    private fun showLoading() {
        status.hidden = true
        if (built == Built.Loading) return
        page.clear()
        page.add(el("p", "nb-empty", LOADING))
        built = Built.Loading
    }

    private fun showFailure(failure: NotebookContent.Failed) {
        status.hidden = true
        page.clear()
        val box = page.add(el("div", "nb-empty"))
        box.add(el("p", null, failure.message))
        val retry = box.add(button("ghost", RETRY))
        retry.type = "button"
        retry.addEventListener("click", { _: Event -> viewModel.onAction(NotebookAction.Retry) })
        built = null
    }

    private fun showNotebook(ready: NotebookContent.Ready, state: NotebookUiState) {
        val line = ready.status
        status.hidden = line == null
        status.textContent = line.orEmpty()
        status.classList.toggle("off", ready.isOffline)
        val isRecovery = state.section == Apartado.RECUPERACION && !state.isEditing
        val wanted = Built.Section(state.section, state.isEditing, ready.blocks(state.section))
        if (wanted == built) {
            blocks.patchDone(ready)
            if (isRecovery) recovery.patch(ready) else blocks.patchProgress(ready.cards(state.section))
            return
        }
        page.clear()
        entrance.play()
        built = wanted
        if (isRecovery) recovery.build(ready) else blocks.build(ready.cards(state.section), state.isEditing)
    }
}
