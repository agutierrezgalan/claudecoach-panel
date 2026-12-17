package coach.data

/** Lo que se escribe en la ficha de un ejercicio. */
data class ExerciseForm(val nombre: String, val dosis: String, val notas: String, val descripcion: String, val bloqueId: String)

/** Límites del backend (backend/src/cuaderno.ts, LIMITS), con el texto que ve el usuario. */
object CuadernoRules {
    const val NOMBRE = 80
    const val TITULO = 80
    const val DOSIS = 40
    const val NOTAS = 300
    const val DESCRIPCION = 1000

    fun check(f: ExerciseForm): String? = when {
        f.nombre.isBlank() -> "Ponle un nombre."
        f.nombre.trim().length > NOMBRE -> "El nombre admite $NOMBRE caracteres como mucho."
        f.dosis.trim().length > DOSIS -> "La dosis admite $DOSIS caracteres como mucho."
        f.notas.trim().length > NOTAS -> "La nota admite $NOTAS caracteres como mucho."
        f.descripcion.trim().length > DESCRIPCION -> "La descripción admite $DESCRIPCION caracteres como mucho."
        else -> null
    }

    fun checkTitle(t: String): String? = when {
        t.isBlank() -> "Ponle un título."
        t.trim().length > TITULO -> "El título admite $TITULO caracteres como mucho."
        else -> null
    }
}

/**
 * Gestos de edición -> cambios para el backend (registros completos con la hora de la edición).
 * Reordenar renumera a los hermanos (ejercicios desde 0, bloques desde 1: el número que se ve).
 */
object CuadernoEdits {
    private data class Place(val apartado: Apartado, val bloque: Bloque, val ejercicio: Ejercicio?)

    private fun findBlock(c: Cuaderno, id: String): Place? = Apartado.entries.firstNotNullOfOrNull { a ->
        c.apartados[a].firstOrNull { it.id == id }?.let { Place(a, it, null) }
    }

    private fun findExercise(c: Cuaderno, id: String): Place? = Apartado.entries.firstNotNullOfOrNull { a ->
        c.apartados[a].firstNotNullOfOrNull { b -> b.ejercicios.firstOrNull { it.id == id }?.let { Place(a, b, it) } }
    }

    private fun Ejercicio.change(bloqueId: String, orden: Int, now: Long, borrado: Boolean = false) =
        EdicionEjercicio(id, bloqueId, orden, nombre, descripcion, dosis, notas, now, borrado)

    private fun Bloque.change(apartado: Apartado, orden: Int, now: Long, borrado: Boolean = false) =
        EdicionBloque(id, apartado, orden, titulo, now, borrado)

    /** Solo los ejercicios cuyo número cambia al quedar en este orden. */
    private fun renumber(bloqueId: String, list: List<Ejercicio>, now: Long): List<Edicion> =
        list.mapIndexedNotNull { i, e -> if (e.orden != i) e.change(bloqueId, i, now) else null }

    private fun renumberBlocks(apartado: Apartado, list: List<Bloque>, now: Long): List<Edicion> =
        list.mapIndexedNotNull { i, b -> if (b.orden != i + 1) b.change(apartado, i + 1, now) else null }

    private fun <T> List<T>.swap(i: Int, j: Int): List<T> = toMutableList().also {
        val t = it[i]
        it[i] = it[j]
        it[j] = t
    }

    fun moveExercise(c: Cuaderno, id: String, delta: Int, now: Long): List<Edicion> {
        val p = findExercise(c, id) ?: return emptyList()
        val list = p.bloque.ejercicios
        val i = list.indexOfFirst { it.id == id }
        val j = i + delta
        if (j !in list.indices) return emptyList()
        return renumber(p.bloque.id, list.swap(i, j), now)
    }

    fun moveBlock(c: Cuaderno, id: String, delta: Int, now: Long): List<Edicion> {
        val p = findBlock(c, id) ?: return emptyList()
        val list = c.apartados[p.apartado]
        val i = list.indexOfFirst { it.id == id }
        val j = i + delta
        if (j !in list.indices) return emptyList()
        return renumberBlocks(p.apartado, list.swap(i, j), now)
    }

    /** Guarda la ficha: `id` null crea uno nuevo (al final de su bloque); cambiar de bloque lo pone al final. */
    fun saveExercise(c: Cuaderno, id: String?, f: ExerciseForm, newId: String, now: Long): List<Edicion> {
        val current = id?.let { findExercise(c, it) }
        val target = findBlock(c, f.bloqueId) ?: return emptyList()
        val sameBlock = current?.bloque?.id == f.bloqueId
        val kept = current?.ejercicio?.orden
        val orden = if (sameBlock && kept != null) kept else (target.bloque.ejercicios.maxOfOrNull { it.orden } ?: -1) + 1
        val x = EdicionEjercicio(
            id = current?.ejercicio?.id ?: newId,
            bloqueId = f.bloqueId,
            orden = orden,
            nombre = f.nombre.trim(),
            descripcion = f.descripcion.trim(),
            dosis = f.dosis.trim().ifEmpty { null },
            notas = f.notas.trim(),
            editadoEn = now,
        )
        return listOf(x)
    }

    fun deleteExercise(c: Cuaderno, id: String, now: Long): List<Edicion> {
        val p = findExercise(c, id) ?: return emptyList()
        val e = p.ejercicio ?: return emptyList()
        return listOf(e.change(p.bloque.id, e.orden, now, borrado = true)) +
            renumber(p.bloque.id, p.bloque.ejercicios.filter { it.id != id }, now)
    }

    /** `id` null crea un bloque nuevo al final del apartado. */
    fun saveBlock(c: Cuaderno, id: String?, apartado: Apartado, titulo: String, newId: String, now: Long): List<Edicion> {
        val current = id?.let { findBlock(c, it) }
        if (current != null) return listOf(current.bloque.copy(titulo = titulo.trim()).change(current.apartado, current.bloque.orden, now))
        val orden = (c.apartados[apartado].maxOfOrNull { it.orden } ?: 0) + 1
        return listOf(EdicionBloque(newId, apartado, orden, titulo.trim(), now))
    }

    /** Borra el bloque y sus ejercicios (el backend los borra en cascada) y renumera los demás. */
    fun deleteBlock(c: Cuaderno, id: String, now: Long): List<Edicion> {
        val p = findBlock(c, id) ?: return emptyList()
        return listOf(p.bloque.change(p.apartado, p.bloque.orden, now, borrado = true)) +
            renumberBlocks(p.apartado, c.apartados[p.apartado].filter { it.id != id }, now)
    }
}
