package coach.ui.notebook

import coach.core.ui.Messages
import coach.data.notebook.Apartado
import coach.data.notebook.Cuaderno
import coach.data.notebook.CuadernoSnapshot
import coach.data.notebook.ExerciseForm
import coach.feature.notebook.BlockCard
import coach.feature.notebook.CuadernoController
import coach.feature.notebook.CuadernoState
import coach.feature.notebook.ExerciseRow
import coach.feature.notebook.NotebookPresenter
import coach.platform.device.later
import coach.ui.dom.Icon
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.el
import coach.ui.dom.icon
import coach.ui.dom.queryAll
import coach.ui.dom.required
import kotlinx.browser.document
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.w3c.dom.Element
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLFormElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLOptionElement
import org.w3c.dom.HTMLSelectElement
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

/**
 * Pestaña Cuaderno: tarjetas numeradas por bloque, casillas «hecho» de la sesión, recuperación del día con su mes
 * y modo edición. Estado de interfaz (apartado, edición, desplegados) solo aquí; los datos, del controlador.
 * Lo que cambia sin tocar la estructura (casillas, recuperación, estado) se parchea para no cortar animaciones.
 */
internal class CuadernoView(private val controller: CuadernoController, private val scope: CoroutineScope) {
    private val page = required<HTMLElement>("nb-page")
    private val status = required<HTMLElement>("nb-status")
    private val editButton = required<HTMLButtonElement>("nb-edit")
    private val tabs = queryAll("#nb-tabs [role=tab]").filterIsInstance<HTMLButtonElement>()
    private val sheet = Sheet()

    private var apartado = Apartado.CALENTAMIENTO
    private var editing = false
    private val expanded = mutableSetOf<String>()
    private var state: CuadernoState = CuadernoState.Idle
    private var built: Any? = null
    private var animate = true
    private var direction = 0
    private var dayShown: String? = null
    private var buildCount = 0

    fun bind() {
        for (t in tabs) {
            t.addEventListener("click", { _: Event -> select(apartadoOf(t)) })
            t.addEventListener("keydown", { ev: Event ->
                val k = (ev as? KeyboardEvent)?.key
                val delta = when (k) {
                    "ArrowRight" -> 1
                    "ArrowLeft" -> -1
                    else -> 0
                }
                if (delta != 0) {
                    ev.preventDefault()
                    val next = Apartado.entries[(apartado.ordinal + delta).mod(Apartado.entries.size)]
                    select(next)
                    tabs[next.ordinal].focus()
                }
            })
        }
        editButton.addEventListener("click", { _: Event ->
            editing = !editing
            editButton.setAttribute("aria-pressed", editing.toString())
            editButton.textContent = if (editing) "Listo" else "Editar"
            page.classList.toggle("editing", editing)
            built = null
            render()
        })
        sheet.bind()
        scope.launch {
            controller.state.collect {
                state = it
                render()
            }
        }
    }

    /** Carga en segundo plano (deja la copia local lista para cuando no haya red). */
    fun preload() {
        if (state is CuadernoState.Idle) controller.open()
    }

    /** La pestaña se ve: carga si hace falta y entra con la animación escalonada. */
    fun shown() {
        if (state is CuadernoState.Idle || state is CuadernoState.Failed) controller.open() else controller.sync()
        animate = true
        direction = 0
        built = null
        render()
    }

    private fun apartadoOf(t: Element): Apartado =
        Apartado.entries.firstOrNull { it.name == t.getAttribute("data-ap") } ?: Apartado.CALENTAMIENTO

    private fun select(a: Apartado) {
        if (a == apartado) return
        direction = if (a.ordinal > apartado.ordinal) 1 else -1
        apartado = a
        expanded.clear()
        dayShown = null
        for (t in tabs) {
            val on = apartadoOf(t) == a
            t.setAttribute("aria-selected", on.toString())
            t.tabIndex = if (on) 0 else -1
        }
        required<HTMLElement>("nb-tabs").setAttribute("data-pos", a.ordinal.toString())
        animate = true
        built = null
        render()
    }

    // ---------- pintar ----------

    private fun render() {
        when (val s = state) {
            CuadernoState.Idle, CuadernoState.Loading -> {
                status.hidden = true
                if (built != "loading") {
                    page.clear()
                    page.add(el("p", "nb-empty", "Abriendo el cuaderno…"))
                    built = "loading"
                }
            }

            is CuadernoState.Failed -> {
                status.hidden = true
                page.clear()
                val box = page.add(el("div", "nb-empty"))
                box.add(el("p", null, Messages.of(s.error)))
                val retry = box.add(el("button", "ghost", "Reintentar")) as HTMLButtonElement
                retry.type = "button"
                retry.addEventListener("click", { _: Event -> controller.open() })
                built = null
            }

            is CuadernoState.Ready -> {
                val line = listOfNotNull(NotebookPresenter.status(s.snapshot.pendientes, s.snapshot.sinConexion), s.aviso)
                status.hidden = line.isEmpty()
                status.textContent = line.joinToString(" · ")
                status.classList.toggle("off", s.snapshot.sinConexion)
                val c = s.snapshot.cuaderno
                val key = listOf(apartado, editing, c.apartados[apartado])
                if (key == built) patch(s.snapshot) else build(s.snapshot, key)
            }
        }
    }

    private fun build(s: CuadernoSnapshot, key: Any) {
        page.clear()
        page.classList.remove("stagger", "from-left", "from-right")
        val token = ++buildCount
        if (animate) {
            page.getBoundingClientRect() // reinicia las animaciones
            page.classList.add("stagger")
            if (direction != 0) page.classList.add(if (direction > 0) "from-right" else "from-left")
            // Al acabar la entrada se quita: lo que se repinte después (casillas, mes) ya no vuelve a entrar
            later(1400) { if (token == buildCount) page.classList.remove("stagger", "from-left", "from-right") }
        }
        animate = false
        built = key
        val c = s.cuaderno
        if (apartado == Apartado.RECUPERACION && !editing) {
            buildRecovery(c, s)
        } else {
            val cards = NotebookPresenter.blocks(c, apartado, s.hechos)
            if (!editing && cards.isNotEmpty()) buildProgress(cards)
            cards.forEachIndexed { i, card -> page.add(blockCard(card, i)) }
            if (cards.isEmpty()) page.add(el("p", "nb-empty", "Aún no hay nada aquí. Toca «Editar» para añadir un bloque."))
            if (editing) {
                val add = addButton("Añadir bloque", "nb-add block")
                add.style.setProperty("--i", cards.size.toString())
                add.addEventListener("click", { _: Event -> sheet.openBlock(null) })
                page.add(add)
            }
        }
    }

    private fun patch(s: CuadernoSnapshot) {
        for (li in queryAll("#nb-page .nb-ex")) {
            val done = li.getAttribute("data-id") in s.hechos
            li.classList.toggle("done", done)
            (li.querySelector("input") as? HTMLInputElement)?.checked = done
        }
        if (apartado == Apartado.RECUPERACION && !editing) {
            val opts = NotebookPresenter.recoveryToday(s.cuaderno, s.recuperacionHoy, today(s))
            for (o in opts) {
                val b = page.querySelector("[data-rec=\"${o.id}\"]") ?: continue
                b.setAttribute("aria-pressed", o.hecho.toString())
                b.querySelector(".nb-rec-count")?.textContent = daysText(o.dias)
            }
            page.querySelector(".nb-month")?.let { old -> page.replaceChild(month(s), old) }
        } else {
            page.querySelector(".nb-progress")?.let { old ->
                page.replaceChild(progress(NotebookPresenter.blocks(s.cuaderno, apartado, s.hechos)), old)
            }
        }
    }

    private fun today(s: CuadernoSnapshot): String = s.hoy

    private fun buildProgress(cards: List<BlockCard>) {
        page.add(progress(cards))
    }

    private fun progress(cards: List<BlockCard>): HTMLElement {
        val all = cards.flatMap { it.ejercicios }
        val done = all.count { it.hecho }
        val box = el("div", "nb-progress")
        box.add(el("span", "nb-progress-text", NotebookPresenter.progress(cards)))
        val bar = box.add(el("i", "nb-progress-bar"))
        bar.setAttribute("aria-hidden", "true")
        val fill = bar.add(el("b"))
        fill.style.setProperty("--p", if (all.isEmpty()) "0" else (done.toDouble() / all.size).toString())
        box.classList.toggle("complete", all.isNotEmpty() && done == all.size)
        return box
    }

    private fun blockCard(card: BlockCard, i: Int): HTMLElement {
        val art = el("article", "nb-card")
        art.style.setProperty("--i", i.toString())
        art.setAttribute("data-block", card.id)
        val head = art.add(el("header", "nb-card-head"))
        head.add(el("span", "nb-num", card.numero))
        val title = head.add(el("div", "nb-card-title"))
        title.add(el("h3", null, card.titulo))
        if (card.seguido) title.add(el("p", "nb-seq", "De seguido · ${card.ejercicios.size} ejercicios"))
        if (editing) {
            val tools = head.add(el("div", "nb-tools"))
            tools.add(toolButton(Icon.UP, "Subir bloque", !card.first) { controller.moveBlock(card.id, -1) })
            tools.add(toolButton(Icon.DOWN, "Bajar bloque", !card.last) { controller.moveBlock(card.id, 1) })
            tools.add(toolButton(Icon.PENCIL, "Editar bloque", true) { sheet.openBlock(card.id) })
        }
        val list = art.add(el("ol", if (card.seguido) "nb-list seguido" else "nb-list"))
        card.ejercicios.forEachIndexed { j, e -> list.add(exerciseRow(e, j == 0, j == card.ejercicios.lastIndex)) }
        if (editing) {
            val add = addButton("Añadir ejercicio", "nb-add")
            add.addEventListener("click", { _: Event -> sheet.openExercise(null, card.id) })
            art.add(add)
        }
        return art
    }

    private fun exerciseRow(e: ExerciseRow, first: Boolean, last: Boolean): HTMLElement {
        val li = el("li", if (e.hecho) "nb-ex done" else "nb-ex")
        li.setAttribute("data-id", e.id)
        if (!editing) {
            val check = li.add(el("label", "nb-check"))
            val box = check.add(document.createElement("input")) as HTMLInputElement
            box.type = "checkbox"
            box.checked = e.hecho
            box.setAttribute("aria-label", "Hecho: ${e.nombre}")
            check.add(el("span", "nb-box")).add(icon(Icon.CHECK, "ico nb-tick"))
            box.addEventListener("change", { _: Event ->
                li.classList.toggle("done", box.checked)
                controller.toggleDone(e.id)
            })
        }
        val expandable = e.descripcion != null && !editing
        val main = li.add(el(if (expandable || editing) "button" else "div", "nb-ex-main"))
        if (main is HTMLButtonElement) main.type = "button"
        val top = main.add(el("span", "nb-ex-top"))
        top.add(el("span", "nb-name", e.nombre))
        e.dosis?.let { top.add(el("span", "nb-dose", it)) }
        e.nota?.let { main.add(el("span", "nb-note", it)) }
        if (expandable) {
            val descId = "d-${e.id}"
            main.add(icon(Icon.CHEVRON, "ico nb-chev"))
            val open = e.id in expanded
            main.setAttribute("aria-expanded", open.toString())
            main.setAttribute("aria-controls", descId)
            val desc = li.add(el("div", "nb-desc"))
            desc.id = descId
            desc.add(el("div")).add(el("p", null, e.descripcion.orEmpty()))
            li.classList.toggle("open", open)
            main.addEventListener("click", { _: Event ->
                val now = e.id !in expanded
                if (now) expanded += e.id else expanded -= e.id
                main.setAttribute("aria-expanded", now.toString())
                li.classList.toggle("open", now)
            })
        }
        if (editing) {
            main.setAttribute("aria-label", "Editar ${e.nombre}")
            main.addEventListener("click", { _: Event -> sheet.openExercise(e.id, null) })
            val tools = li.add(el("div", "nb-tools"))
            tools.add(toolButton(Icon.UP, "Subir ${e.nombre}", !first) { controller.moveExercise(e.id, -1) })
            tools.add(toolButton(Icon.DOWN, "Bajar ${e.nombre}", !last) { controller.moveExercise(e.id, 1) })
        }
        return li
    }

    private fun toolButton(i: Icon, label: String, enabled: Boolean, action: () -> Unit): HTMLButtonElement {
        val b = el("button", "nb-tool") as HTMLButtonElement
        b.type = "button"
        b.setAttribute("aria-label", label)
        b.disabled = !enabled
        b.add(icon(i))
        b.addEventListener("click", { ev: Event ->
            ev.stopPropagation()
            action()
        })
        return b
    }

    private fun addButton(text: String, cls: String): HTMLButtonElement {
        val b = el("button", cls) as HTMLButtonElement
        b.type = "button"
        b.add(icon(Icon.PLUS))
        b.add(el("span", null, text))
        return b
    }

    // ---------- recuperación ----------

    private fun daysText(n: Int) = when (n) {
        0 -> "Ningún día este mes"
        1 -> "1 día este mes"
        else -> "$n días este mes"
    }

    private fun buildRecovery(c: Cuaderno, s: CuadernoSnapshot) {
        val today = el("section", "nb-today")
        today.add(el("h2", "kicker", "Hoy")).add(el("span", null, " · después de entrenar, elige"))
        val grid = today.add(el("div", "nb-recs"))
        val opts = NotebookPresenter.recoveryToday(c, s.recuperacionHoy, today(s))
        opts.forEachIndexed { i, o ->
            val b = el("button", "nb-rec") as HTMLButtonElement
            b.type = "button"
            b.style.setProperty("--i", i.toString())
            b.setAttribute("data-rec", o.id)
            b.setAttribute("aria-pressed", o.hecho.toString())
            b.add(el("span", "nb-rec-mark")).add(icon(Icon.CHECK, "ico"))
            b.add(el("span", "nb-rec-name", o.nombre))
            b.add(el("span", "nb-rec-count", daysText(o.dias)))
            b.addEventListener("click", { _: Event ->
                b.setAttribute("aria-pressed", (b.getAttribute("aria-pressed") != "true").toString())
                controller.toggleRecovery(o.id)
            })
            grid.add(b)
        }
        if (opts.isEmpty()) today.add(el("p", "nb-empty", "Sin opciones de recuperación. Toca «Editar» para añadirlas."))
        page.add(today)
        page.add(month(s))
    }

    private fun month(s: CuadernoSnapshot): HTMLElement {
        val m = NotebookPresenter.month(s.cuaderno, today(s))
        val names = NotebookPresenter.recoveryToday(s.cuaderno, s.recuperacionHoy, today(s)).map { it.nombre }
        val box = el("section", "nb-month card")
        box.style.setProperty("--i", "3")
        val head = box.add(el("div", "nb-month-head"))
        head.add(el("h2", "kicker", m.titulo))
        val legend = head.add(el("ol", "nb-legend"))
        names.forEachIndexed { i, n ->
            val li = legend.add(el("li"))
            val dots = li.add(el("span", "nb-dots"))
            dots.setAttribute("aria-hidden", "true")
            for (j in names.indices) dots.add(el("i", if (j == i) "on" else null))
            li.add(el("span", null, n))
        }
        val cal = box.add(el("div", "nb-cal"))
        for (d in listOf("L", "M", "X", "J", "V", "S", "D")) cal.add(el("span", "nb-wd", d)).setAttribute("aria-hidden", "true")
        repeat(m.offset) { cal.add(el("span", "nb-blank")) }
        val readout = el("p", "nb-readout")
        readout.setAttribute("aria-live", "polite")
        val shownCell = m.cells.firstOrNull { it.fecha == dayShown } ?: m.cells.firstOrNull { it.hoy }
        readout.textContent = shownCell?.etiqueta.orEmpty()
        for (cell in m.cells) {
            val b = el("button", "nb-day") as HTMLButtonElement
            b.type = "button"
            b.disabled = cell.futuro
            b.classList.toggle("hoy", cell.hoy)
            b.classList.toggle("sel", cell == shownCell)
            val n = cell.hechos.count { it }
            val k = if (names.isEmpty()) 0.0 else n.toDouble() / names.size
            b.style.setProperty("--k", (0.18 + 0.82 * k).takeIf { n > 0 }?.toString() ?: "0")
            b.classList.toggle("ink", k >= 0.6) // con mucho relleno, tinta oscura
            b.setAttribute("aria-label", cell.etiqueta)
            b.add(el("span", "nb-dn", cell.dia.toString())).setAttribute("aria-hidden", "true")
            val dots = b.add(el("span", "nb-dots"))
            dots.setAttribute("aria-hidden", "true")
            for (h in cell.hechos) dots.add(el("i", if (h) "on" else null))
            b.addEventListener("click", { _: Event ->
                dayShown = cell.fecha
                readout.textContent = cell.etiqueta
                for (o in queryAll("#nb-page .nb-day.sel")) o.classList.remove("sel")
                b.classList.add("sel")
            })
            cal.add(b)
        }
        box.add(readout)
        return box
    }

    // ---------- ficha de edición ----------

    private inner class Sheet {
        private val root = required<HTMLElement>("nb-sheet")
        private val form = required<HTMLFormElement>("nb-form")
        private val title = required<HTMLElement>("nb-form-title")
        private val nameLabel = required<HTMLElement>("f-nombre-label")
        private val nombre = required<HTMLInputElement>("f-nombre")
        private val exFields = required<HTMLElement>("f-ex")
        private val dosis = required<HTMLInputElement>("f-dosis")
        private val bloque = required<HTMLSelectElement>("f-bloque")
        private val notas = required<HTMLInputElement>("f-notas")
        private val desc = required<HTMLTextAreaElement>("f-desc")
        private val error = required<HTMLElement>("f-error")
        private val delete = required<HTMLButtonElement>("f-delete")
        private var exerciseId: String? = null
        private var blockId: String? = null
        private var isBlock = false
        private var armed = false
        private var opener: HTMLElement? = null

        fun bind() {
            form.addEventListener("submit", { ev: Event ->
                ev.preventDefault()
                save()
            })
            required<HTMLButtonElement>("f-cancel").addEventListener("click", { _: Event -> close() })
            required<HTMLElement>("nb-scrim").addEventListener("click", { _: Event -> close() })
            root.addEventListener("keydown", { ev: Event -> if ((ev as? KeyboardEvent)?.key == "Escape") close() })
            delete.addEventListener("click", { _: Event -> remove() })
        }

        private val cuaderno: Cuaderno? get() = (state as? CuadernoState.Ready)?.snapshot?.cuaderno

        fun openExercise(id: String?, defaultBlock: String?) {
            val c = cuaderno ?: return
            val blocks = c.apartados[apartado]
            val found = blocks.firstNotNullOfOrNull { b -> b.ejercicios.firstOrNull { it.id == id }?.let { b to it } }
            isBlock = false
            exerciseId = found?.second?.id
            title.textContent = if (found == null) "Nuevo ejercicio" else "Editar ejercicio"
            nameLabel.textContent = "Nombre"
            exFields.hidden = false
            nombre.maxLength = 80
            nombre.value = found?.second?.nombre.orEmpty()
            dosis.value = found?.second?.dosis.orEmpty()
            notas.value = found?.second?.notas.orEmpty()
            desc.value = found?.second?.descripcion.orEmpty()
            bloque.clear()
            blocks.forEachIndexed { i, b ->
                val o = el("option", null, "${i + 1} · ${b.titulo}") as HTMLOptionElement
                o.value = b.id
                bloque.add(o)
            }
            bloque.value = found?.first?.id ?: defaultBlock ?: blocks.firstOrNull()?.id.orEmpty()
            delete.hidden = found == null
            show()
        }

        fun openBlock(id: String?) {
            val c = cuaderno ?: return
            val found = c.apartados[apartado].firstOrNull { it.id == id }
            isBlock = true
            blockId = found?.id
            title.textContent = if (found == null) "Nuevo bloque" else "Editar bloque"
            nameLabel.textContent = "Título del bloque"
            exFields.hidden = true
            nombre.value = found?.titulo.orEmpty()
            delete.hidden = found == null
            show()
        }

        private fun show() {
            opener = document.activeElement as? HTMLElement
            error.textContent = ""
            disarm()
            root.hidden = false
            document.body?.classList?.add("sheet-open")
            root.getBoundingClientRect()
            root.classList.add("open")
            later(60) { nombre.focus() }
        }

        fun close() {
            root.classList.remove("open")
            document.body?.classList?.remove("sheet-open")
            root.hidden = true
            opener?.focus()
        }

        private fun save() {
            val problem = if (isBlock) {
                controller.saveBlock(blockId, apartado, nombre.value)
            } else {
                controller.saveExercise(exerciseId, ExerciseForm(nombre.value, dosis.value, notas.value, desc.value, bloque.value))
            }
            if (problem != null) error.textContent = problem else close()
        }

        private fun remove() {
            if (!armed) {
                armed = true
                delete.classList.add("armed")
                delete.textContent = if (isBlock) "¿Borrar el bloque y sus ejercicios?" else "¿Seguro? Toca otra vez"
                later(3500) { disarm() }
                return
            }
            if (isBlock) blockId?.let(controller::deleteBlock) else exerciseId?.let(controller::deleteExercise)
            close()
        }

        private fun disarm() {
            armed = false
            delete.classList.remove("armed")
            delete.textContent = "Borrar"
        }
    }
}
