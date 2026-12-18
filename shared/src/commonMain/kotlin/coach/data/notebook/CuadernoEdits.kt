package coach.data.notebook

/**
 * Gestos de edición -> cambios para el backend (registros completos con la hora de la edición).
 * Reordenar renumera a los hermanos (ejercicios desde 0, bloques desde 1: el número que se ve).
 */
object CuadernoEdits {
    fun moveExercise(cuaderno: Cuaderno, id: String, delta: Int, now: Long): List<Edicion> {
        val place = cuaderno.findExercise(id) ?: return emptyList()
        return place.bloque.ejercicios.movedBy(id, delta) { it.id }
            ?.let { renumberExercises(place.bloque.id, it, now) }
            .orEmpty()
    }

    fun moveBlock(cuaderno: Cuaderno, id: String, delta: Int, now: Long): List<Edicion> {
        val place = cuaderno.findBlock(id) ?: return emptyList()
        return cuaderno.apartados[place.apartado].movedBy(id, delta) { it.id }
            ?.let { renumberBlocks(place.apartado, it, now) }
            .orEmpty()
    }

    /** Guarda la ficha: `id` null crea uno nuevo (al final de su bloque); cambiar de bloque lo pone al final. */
    fun saveExercise(cuaderno: Cuaderno, id: String?, form: ExerciseForm, newId: String, now: Long): List<Edicion> {
        val current = id?.let { cuaderno.findExercise(it) }
        val target = cuaderno.findBlock(form.bloqueId) ?: return emptyList()
        val isSameBlock = current?.bloque?.id == form.bloqueId
        val keptOrder = current?.ejercicio?.orden
        val order = if (isSameBlock && keptOrder != null) keptOrder else (target.bloque.ejercicios.maxOfOrNull { it.orden } ?: -1) + 1
        val saved = EdicionEjercicio(
            id = current?.ejercicio?.id ?: newId,
            bloqueId = form.bloqueId,
            orden = order,
            nombre = form.nombre.trim(),
            descripcion = form.descripcion.trim(),
            dosis = form.dosis.trim().ifEmpty { null },
            notas = form.notas.trim(),
            editadoEn = now,
        )
        return listOf(saved)
    }

    fun deleteExercise(cuaderno: Cuaderno, id: String, now: Long): List<Edicion> {
        val place = cuaderno.findExercise(id) ?: return emptyList()
        return listOf(place.ejercicio.change(place.bloque.id, place.ejercicio.orden, now, isDeleted = true)) +
            renumberExercises(place.bloque.id, place.bloque.ejercicios.filter { it.id != id }, now)
    }

    /** `id` null crea un bloque nuevo al final del apartado. */
    fun saveBlock(cuaderno: Cuaderno, id: String?, apartado: Apartado, titulo: String, newId: String, now: Long): List<Edicion> {
        val current = id?.let { cuaderno.findBlock(it) }
        if (current != null) {
            return listOf(current.bloque.copy(titulo = titulo.trim()).change(current.apartado, current.bloque.orden, now))
        }
        val order = (cuaderno.apartados[apartado].maxOfOrNull { it.orden } ?: 0) + 1
        return listOf(EdicionBloque(newId, apartado, order, titulo.trim(), now))
    }

    /** Borra el bloque y sus ejercicios (el backend los borra en cascada) y renumera los demás. */
    fun deleteBlock(cuaderno: Cuaderno, id: String, now: Long): List<Edicion> {
        val place = cuaderno.findBlock(id) ?: return emptyList()
        return listOf(place.bloque.change(place.apartado, place.bloque.orden, now, isDeleted = true)) +
            renumberBlocks(place.apartado, cuaderno.apartados[place.apartado].filter { it.id != id }, now)
    }

    private fun Ejercicio.change(bloqueId: String, orden: Int, now: Long, isDeleted: Boolean = false) =
        EdicionEjercicio(id, bloqueId, orden, nombre, descripcion, dosis, notas, now, isDeleted)

    private fun Bloque.change(apartado: Apartado, orden: Int, now: Long, isDeleted: Boolean = false) =
        EdicionBloque(id, apartado, orden, titulo, now, isDeleted)

    /** Solo los ejercicios cuyo número cambia al quedar en este orden. */
    private fun renumberExercises(bloqueId: String, exercises: List<Ejercicio>, now: Long): List<Edicion> =
        exercises.mapIndexedNotNull { index, exercise -> if (exercise.orden != index) exercise.change(bloqueId, index, now) else null }

    private fun renumberBlocks(apartado: Apartado, blocks: List<Bloque>, now: Long): List<Edicion> =
        blocks.mapIndexedNotNull { index, block -> if (block.orden != index + 1) block.change(apartado, index + 1, now) else null }
}

/** La lista con el elemento [id] cambiado de sitio con su vecino a [delta]; null si se sale de la lista. */
private fun <T> List<T>.movedBy(id: String, delta: Int, idOf: (T) -> String): List<T>? {
    val from = indexOfFirst { idOf(it) == id }
    val to = from + delta
    if (to !in indices) return null
    return toMutableList().also {
        it[from] = this[to]
        it[to] = this[from]
    }
}
