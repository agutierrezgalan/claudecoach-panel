package coach.ui

import coach.core.format.es
import coach.core.ui.chart.ChartMath
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent
import org.w3c.dom.events.MouseEvent
import org.w3c.dom.pointerevents.PointerEvent
import kotlin.math.max
import kotlin.math.min

// Gráficos SVG propios, a la medida real del contenedor (el texto no escala con la pantalla).
// Se leen con el dedo: al tocar o arrastrar, la lectura de ENCIMA del gráfico muestra el día y sus
// valores (el dedo no la tapa). Con ratón, al pasar; con teclado, flechas. Un solo eje Y siempre.

enum class Mark { LINE, AREA, BARS, DOTS }

/** Una serie: nombre, clase de color (c-run, c-gym, c-body…), valores alineados con el eje X y su marca. */
class Series(val name: String, val cls: String, val values: List<Double?>, val mark: Mark, val connect: Boolean = false)

/** Lectura: título (día) y valores con su muestra de color. */
class Readout(val title: String, val items: List<Pair<String?, String>>)

class ChartSpec(
    val label: String,
    val n: Int,
    val xLabel: (Int) -> String,
    val series: List<Series>,
    val readout: (Int?) -> Readout,
    val decimals: Int = 0,
    val zero: Boolean = false,
    val band: Pair<List<Double?>, List<Double?>>? = null,
    val reference: Pair<Double, String>? = null,
    /** Barras apiladas (las series BARS se apilan en orden). */
    val stacked: Boolean = false,
    /** Marca horizontal por barra (p. ej. kcal del plan). */
    val targets: List<Double?>? = null,
    /** Índices aún en curso (semana o día sin acabar): más claros. */
    val partial: Set<Int> = emptySet(),
    val height: Int = 176,
    val xTicks: Int = 4,
    val empty: String = "Aún no hay datos suficientes",
)

/** Gráficos montados: se vuelven a dibujar al cambiar el ancho (giro, pestaña que se muestra). */
object Charts {
    private class Mounted(val host: HTMLElement, var spec: ChartSpec, var width: Int, val clear: () -> Unit)
    private val mounted = mutableListOf<Mounted>()
    private var seq = 0

    fun bind() {
        window.addEventListener("resize", { _: Event -> window.requestAnimationFrame { refresh() } })
        // Tocar fuera de un gráfico suelta la lectura
        document.addEventListener("pointerdown", { ev: Event ->
            val t = ev.target as? Element
            if (t?.closest(".chart") == null) clearAll()
        })
    }

    fun mount(host: HTMLElement, spec: ChartSpec) {
        mounted.removeAll { it.host == host || !it.host.isConnected }
        val m = Mounted(host, spec, -1) { }
        mounted += m
        draw(m)
    }

    /** Redibuja los que han cambiado de ancho (p. ej. al mostrarse su pestaña). */
    fun refresh() {
        for (m in mounted.toList()) if (m.host.clientWidth != m.width) draw(m)
    }

    fun clearAll() {
        for (h in queryAll(".chart.scrub")) h.dispatchEvent(Event("chart-clear"))
    }

    private fun draw(m: Mounted) {
        val w = m.host.clientWidth
        m.width = w
        if (w <= 0) return // pestaña oculta: se dibuja al mostrarse
        render(m.host, m.spec, w.toDouble(), ++seq)
    }

    private fun render(host: HTMLElement, spec: ChartSpec, w: Double, id: Int) {
        host.clear()
        host.classList.add("chart")
        host.classList.remove("scrub")
        val values = spec.series.flatMap { s -> s.values.filterNotNull() }
        if (spec.n < 2 || (values.size < 2 && spec.series.none { it.mark == Mark.BARS && it.values.any { v -> v != null } })) {
            host.add(el("div", "empty", spec.empty))
            return
        }
        val ro = host.add(el("div", "readout")) as HTMLElement
        ro.setAttribute("aria-live", "polite")
        val roTitle = ro.add(el("span", "ro-title")) as HTMLElement
        val roItems = ro.add(el("span", "ro-items")) as HTMLElement
        fun showReadout(r: Readout) {
            roTitle.textContent = r.title
            roItems.clear()
            for ((cls, text) in r.items) {
                val it = roItems.add(el("span", "ro-item"))
                if (cls != null) it.add(el("i", "sw $cls"))
                it.add(el("b", null, text))
            }
        }
        showReadout(spec.readout(null))

        // ---- escalas ----
        val h = spec.height.toDouble()
        val r = 34.0
        val t = 8.0
        val b = 22.0
        val l = 2.0
        val pw = w - l - r
        val bars = spec.series.filter { it.mark == Mark.BARS }
        val isBars = bars.isNotEmpty()
        val all = mutableListOf<Double>()
        if (spec.stacked) {
            for (i in 0 until spec.n) all += bars.sumOf { it.values.getOrNull(i) ?: 0.0 }
            spec.series.filter { it.mark != Mark.BARS }.forEach { s -> all += s.values.filterNotNull() }
        } else {
            spec.series.forEach { s -> all += s.values.filterNotNull() }
        }
        spec.band?.let { (lo, hi) ->
            all += lo.filterNotNull()
            all += hi.filterNotNull()
        }
        spec.reference?.let { all += it.first }
        spec.targets?.let { all += it.filterNotNull() }
        val ticks = ChartMath.ticks(all.min(), all.max(), target = 3, zero = spec.zero || isBars)
        val slot = pw / spec.n
        fun x(i: Int) = if (isBars) l + slot * i + slot / 2 else l + i * pw / (spec.n - 1)
        fun y(v: Double) = t + (1 - (v - ticks.lo) / (ticks.hi - ticks.lo)) * (h - t - b)
        val xs = (0 until spec.n).map(::x)

        val s = svg(
            "svg",
            mapOf(
                "viewBox" to "0 0 $w $h",
                "width" to w,
                "height" to h,
                "role" to "img",
                "aria-label" to spec.label,
                "tabindex" to 0,
                "focusable" to "true",
            ),
        )
        val defs = svg("defs", emptyMap(), s)
        // ---- rejilla y ejes ----
        val ax = svg("g", mapOf("class" to "axis"), s)
        for (tv in ticks.values) {
            val gy = y(tv)
            svg(
                "line",
                mapOf(
                    "class" to if (tv == 0.0 &&
                        isBars
                    ) {
                        "baseline"
                    } else {
                        "gridline"
                    },
                    "x1" to l,
                    "x2" to w - r + 4,
                    "y1" to gy,
                    "y2" to gy,
                ),
                ax,
            )
            svg("text", mapOf("x" to w, "y" to gy + 4, "text-anchor" to "end"), ax, tv.es(ticks.decimals))
        }
        val tickIdx = if (spec.n <= spec.xTicks) {
            (0 until spec.n).toList()
        } else {
            (0 until spec.xTicks).map { k ->
                (k * (spec.n - 1).toDouble() / (spec.xTicks - 1)).let { kotlin.math.round(it).toInt() }
            }.distinct()
        }
        for (i in tickIdx) {
            val anchor = when {
                isBars -> "middle"
                i == 0 -> "start"
                i == spec.n - 1 -> "end"
                else -> "middle"
            }
            svg("text", mapOf("x" to xs[i], "y" to h - 6, "text-anchor" to anchor), ax, spec.xLabel(i))
        }
        // ---- franja de tu normalidad ----
        spec.band?.let { (bl, bh) ->
            val pts = (0 until spec.n).mapNotNull { i ->
                val a = bl.getOrNull(i)
                val c = bh.getOrNull(i)
                if (a != null &&
                    c != null
                ) {
                    Triple(i, a, c)
                } else {
                    null
                }
            }
            if (pts.size > 1) {
                val top = pts.mapIndexed { k, (i, _, hi) -> (if (k == 0) "M" else "L") + "${xs[i]} ${y(hi)}" }
                val bot = pts.reversed().map { (i, lo, _) -> "L${xs[i]} ${y(lo)}" }
                svg("path", mapOf("class" to "nband", "d" to (top + bot).joinToString("") + "Z"), s)
            }
        }
        // ---- barras ----
        val barGroups = mutableListOf<Element?>()
        if (isBars) {
            val bw = min(22.0, max(3.0, slot * 0.62))
            for (i in 0 until spec.n) {
                val g = svg("g", mapOf("class" to "col" + if (i in spec.partial) " partial" else ""), s)
                var base = 0.0
                val parts = if (spec.stacked) bars else bars.take(1)
                val visible = parts.filter { (it.values.getOrNull(i) ?: 0.0) > 0 }
                visible.forEachIndexed { k, se ->
                    val v = se.values[i] ?: 0.0
                    val y0 = y(base) - if (k > 0) 2.0 else 0.0
                    val y1 = y(base + v)
                    if (y0 - y1 > 0.5) {
                        val x0 = xs[i] - bw / 2
                        val x1 = xs[i] + bw / 2
                        val d = if (k == visible.lastIndex) {
                            val rr = min(3.0, y0 - y1)
                            "M$x0 ${y0}V${y1 + rr}Q$x0 $y1 ${x0 + rr} ${y1}H${x1 - rr}Q$x1 $y1 $x1 ${y1 + rr}V${y0}Z"
                        } else {
                            "M$x0 ${y0}V${y1}H${x1}V${y0}Z"
                        }
                        svg("path", mapOf("class" to "bar-part ${se.cls}", "d" to d), g)
                    }
                    base += v
                }
                spec.targets?.getOrNull(i)?.let { tv ->
                    svg(
                        "line",
                        mapOf(
                            "class" to "target",
                            "x1" to xs[i] - bw / 2 - 3,
                            "x2" to xs[i] + bw / 2 + 3,
                            "y1" to y(tv),
                            "y2" to y(tv),
                        ),
                        g,
                    )
                }
                barGroups += g
            }
        }
        // ---- referencia (objetivo) ----
        spec.reference?.let { (v, txt) ->
            svg("line", mapOf("class" to "ref", "x1" to l, "x2" to w - r + 4, "y1" to y(v), "y2" to y(v)), s)
            svg("title", emptyMap(), s, txt)
        }
        // ---- líneas, áreas y puntos ----
        for (se in spec.series.filter { it.mark != Mark.BARS }) {
            val pts = se.values.mapIndexedNotNull { i, v -> v?.let { i to it } }
            if (se.mark == Mark.DOTS) {
                for ((i, v) in pts) svg("circle", mapOf("class" to "dot ${se.cls}", "cx" to xs[i], "cy" to y(v), "r" to 2.6), s)
                continue
            }
            val path = StringBuilder()
            var prev = -10
            for ((i, v) in pts) {
                path.append(if (i == prev + 1 || (se.connect && prev >= 0)) "L" else "M").append("${xs[i]} ${y(v)}")
                prev = i
            }
            if (se.mark == Mark.AREA && pts.size > 1) {
                val gid = "g$id-${se.cls}"
                val grad = svg("linearGradient", mapOf("id" to gid, "x1" to 0, "y1" to 0, "x2" to 0, "y2" to 1, "class" to se.cls), defs)
                svg("stop", mapOf("offset" to "0", "class" to "stop-a"), grad)
                svg("stop", mapOf("offset" to "1", "class" to "stop-b"), grad)
                // Área bajo cada tramo continuo
                val area = StringBuilder()
                var runStart = -1
                var last = -10
                val flush = { endIdx: Int ->
                    if (runStart >= 0) area.append("L${xs[endIdx]} ${h - b}L${xs[runStart]} ${h - b}Z")
                }
                for ((i, v) in pts) {
                    if (i != last + 1 && !se.connect) {
                        if (last >= 0) flush(last)
                        runStart = i
                        area.append("M${xs[i]} ${y(v)}")
                    } else if (runStart < 0) {
                        runStart = i
                        area.append("M${xs[i]} ${y(v)}")
                    } else {
                        area.append("L${xs[i]} ${y(v)}")
                    }
                    last = i
                }
                flush(last)
                svg("path", mapOf("class" to "area", "d" to area.toString(), "fill" to "url(#$gid)"), s)
            }
            svg("path", mapOf("class" to "line ${se.cls}", "d" to path.toString()), s)
            // Puntos sueltos (sin vecinos) para que no desaparezcan
            val present = pts.map { it.first }.toSet()
            for ((i, v) in pts) {
                if (!se.connect && (i - 1) !in present && (i + 1) !in present) {
                    svg("circle", mapOf("class" to "dot solo ${se.cls}", "cx" to xs[i], "cy" to y(v), "r" to 2.6), s)
                }
            }
            pts.lastOrNull()?.let { (i, v) -> svg("circle", mapOf("class" to "end ${se.cls}", "cx" to xs[i], "cy" to y(v), "r" to 4), s) }
        }

        // ---- lectura con el dedo ----
        val cross = svg("line", mapOf("class" to "cross", "y1" to t, "y2" to h - b, "visibility" to "hidden"), s)
        val hots = spec.series.filter { it.mark != Mark.BARS }.map { se ->
            se to svg("circle", mapOf("class" to "hot ${se.cls}", "r" to 5, "visibility" to "hidden"), s)
        }
        val hit = svg("rect", mapOf("class" to "hit", "x" to 0, "y" to 0, "width" to w, "height" to h), s)
        var selected: Int? = null
        fun select(i: Int?) {
            selected = i
            barGroups.forEachIndexed { k, g -> if (k == i) g?.classList?.add("sel") else g?.classList?.remove("sel") }
            if (i == null) {
                host.classList.remove("scrub")
                cross.setAttribute("visibility", "hidden")
                hots.forEach { it.second.setAttribute("visibility", "hidden") }
                showReadout(spec.readout(null))
                return
            }
            host.classList.add("scrub")
            if (!isBars) {
                cross.setAttribute("x1", "${xs[i]}")
                cross.setAttribute("x2", "${xs[i]}")
                cross.setAttribute("visibility", "visible")
            }
            for ((se, c) in hots) {
                val v = se.values.getOrNull(i)
                if (v == null) {
                    c.setAttribute("visibility", "hidden")
                } else {
                    c.setAttribute("cx", "${xs[i]}")
                    c.setAttribute("cy", "${y(v)}")
                    c.setAttribute("visibility", "visible")
                }
            }
            showReadout(spec.readout(i))
        }
        val move: (Event) -> Unit = { ev ->
            val box = s.getBoundingClientRect()
            val cx = ((ev as? MouseEvent)?.clientX?.toDouble() ?: 0.0) - box.left
            select(ChartMath.nearestIndex(xs, cx / box.width * w))
        }
        hit.addEventListener("pointerdown", move)
        hit.addEventListener("pointermove", { ev: Event ->
            // Con ratón basta pasar; con el dedo, al arrastrar (el desplazamiento vertical sigue siendo de la página)
            if ((ev.asDynamicPointerType() == "mouse") || selected != null) move(ev)
        })
        hit.addEventListener("pointerleave", { ev: Event -> if (ev.asDynamicPointerType() == "mouse") select(null) })
        host.addEventListener("chart-clear", { _: Event -> select(null) })
        s.addEventListener("keydown", { ev: Event ->
            val k = (ev as? KeyboardEvent)?.key ?: return@addEventListener
            val cur = selected
            val next = when (k) {
                "ArrowRight" -> min(spec.n - 1, (cur ?: -1) + 1)
                "ArrowLeft" -> max(0, (cur ?: spec.n) - 1)
                "Home" -> 0
                "End" -> spec.n - 1
                "Escape" -> null
                else -> return@addEventListener
            }
            ev.preventDefault()
            select(next)
        })
        s.addEventListener("blur", { _: Event -> select(null) })
        host.add(s)
    }
}

/** Tipo de puntero («mouse», «touch», «pen»). */
private fun Event.asDynamicPointerType(): String = (this as? PointerEvent)?.pointerType.orEmpty()

/** Minigráfico de una tarjeta (sin ejes ni interacción): línea o barras, franja y referencia opcionales. */
fun spark(
    values: List<Double?>,
    cls: String,
    bars: Boolean = false,
    band: Pair<Double, Double>? = null,
    reference: Double? = null,
    w: Double = 132.0,
    h: Double = 44.0,
): Element {
    val s = svg("svg", mapOf("viewBox" to "0 0 $w $h", "class" to "spark $cls", "aria-hidden" to "true", "preserveAspectRatio" to "none"))
    val v = values.filterNotNull()
    if (v.isEmpty()) return s
    val extra = listOfNotNull(band?.first, band?.second, reference)
    val lo = if (bars) 0.0 else (v + extra).min()
    val hi = (v + extra).max()
    val span = (hi - lo).takeIf { it > 0 } ?: 1.0
    val pad = 4.0
    fun y(value: Double) = pad + (1 - (value - lo) / span) * (h - 2 * pad)
    val n = values.size
    band?.let { (a, c) ->
        svg("rect", mapOf("class" to "sp-band", "x" to 0, "width" to w, "y" to y(c), "height" to max(1.0, y(a) - y(c))), s)
    }
    if (bars) {
        val slot = w / n
        val bw = max(2.0, slot * 0.62)
        values.forEachIndexed { i, value ->
            if (value == null || value <= 0) return@forEachIndexed
            val top = y(value)
            svg(
                "rect",
                mapOf(
                    "class" to if (i == n - 1) "sp-bar last" else "sp-bar",
                    "x" to i * slot + (slot - bw) / 2,
                    "y" to top,
                    "width" to bw,
                    "height" to max(1.0, h - pad - top),
                    "rx" to 1.5,
                ),
                s,
            )
        }
    } else {
        fun x(i: Int) = pad + i * (w - 2 * pad) / max(1, n - 1)
        val d = StringBuilder()
        var prev = -10
        values.forEachIndexed { i, value ->
            if (value != null) {
                d.append(if (prev >= 0) "L" else "M").append("${x(i)} ${y(value)}")
                prev = i
            }
        }
        svg("path", mapOf("class" to "sp-line", "d" to d.toString()), s)
    }
    reference?.let { svg("line", mapOf("class" to "sp-ref", "x1" to 0, "x2" to w, "y1" to y(it), "y2" to y(it)), s) }
    return s
}

fun table(headers: List<String>, rows: List<List<String>>, numeric: Set<Int>): Element {
    val t = el("table")
    val tr = el("tr")
    headers.forEachIndexed { i, hd -> tr.add(el("th", if (i in numeric) "n" else null, hd)) }
    t.add(el("thead")).add(tr)
    val tb = el("tbody")
    for (r in rows) {
        val row = el("tr")
        r.forEachIndexed { i, c -> row.add(el("td", if (i in numeric) "n" else null, c)) }
        tb.add(row)
    }
    t.add(tb)
    return t
}
