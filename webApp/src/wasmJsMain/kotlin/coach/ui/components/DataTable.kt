package coach.ui.components

import coach.ui.dom.add
import coach.ui.dom.el
import org.w3c.dom.Element

/** Tabla sencilla; las columnas de [numericColumns] van alineadas a la derecha. */
internal fun dataTable(headers: List<String>, rows: List<List<String>>, numericColumns: Set<Int>): Element {
    val table = el("table")
    val headerRow = el("tr")
    headers.forEachIndexed { column, header -> headerRow.add(el("th", if (column in numericColumns) "n" else null, header)) }
    table.add(el("thead")).add(headerRow)
    val body = el("tbody")
    for (cells in rows) {
        val row = el("tr")
        cells.forEachIndexed { column, cell -> row.add(el("td", if (column in numericColumns) "n" else null, cell)) }
        body.add(row)
    }
    table.add(body)
    return table
}
