package coach.data.notebook

/**
 * Aplica cambios al cuaderno en el dispositivo, con las mismas reglas que el backend: gana la última edición
 * por elemento (editado_en) y borrar quita el elemento (con sus ejercicios, si es un bloque).
 * Sirve para ver al momento lo editado y lo que sigue en la cola sin conexión.
 */
object CuadernoOps {
    fun apply(cuaderno: Cuaderno, change: Edicion): Cuaderno = when (change) {
        is EdicionBloque -> applyBlock(cuaderno, change)
        is EdicionEjercicio -> applyExercise(cuaderno, change)
    }

    fun apply(cuaderno: Cuaderno, mark: Marca): Cuaderno {
        val day = cuaderno.recuperacion.firstOrNull { it.fecha == mark.fecha }
        val before = day?.hechos.orEmpty()
        val after = when {
            !mark.hecho -> before - mark.ejercicioId
            mark.ejercicioId in before -> before
            else -> before + mark.ejercicioId
        }
        if (after == before) return cuaderno
        val otherDays = cuaderno.recuperacion.filter { it.fecha != mark.fecha }
        val days = if (after.isEmpty()) otherDays else (otherDays + DiaRecuperacion(mark.fecha, after)).sortedBy { it.fecha }
        return cuaderno.copy(recuperacion = days)
    }

    /** Lo que sigue en la cola, sobre la última copia del backend: primero las ediciones y luego las marcas. */
    fun applyAll(cuaderno: Cuaderno, pending: Pendientes): Cuaderno {
        val edited = pending.cambios.fold(cuaderno) { result, change -> apply(result, change) }
        return pending.marcas.fold(edited) { result, mark -> apply(result, mark) }
    }

    private fun applyBlock(cuaderno: Cuaderno, change: EdicionBloque): Cuaderno {
        val current = cuaderno.findBlock(change.id)
        if (current != null && current.bloque.editadoEn > change.editadoEn) return cuaderno
        var apartados = cuaderno.apartados
        if (current != null) apartados = apartados.with(current.apartado, apartados[current.apartado].filter { it.id != change.id })
        if (!change.borrado) {
            val block = Bloque(change.id, change.orden, change.titulo, change.editadoEn, current?.bloque?.ejercicios.orEmpty())
            apartados = apartados.with(change.apartado, sortedBlocks(apartados[change.apartado] + block))
        }
        return cuaderno.copy(apartados = apartados)
    }

    private fun applyExercise(cuaderno: Cuaderno, change: EdicionEjercicio): Cuaderno {
        val current = cuaderno.findExercise(change.id)?.ejercicio
        if (current != null && current.editadoEn > change.editadoEn) return cuaderno
        val target = Apartado.entries.firstOrNull { apartado -> cuaderno.apartados[apartado].any { it.id == change.bloqueId } }
        var apartados = cuaderno.apartados
        for (apartado in Apartado.entries) {
            apartados = apartados.with(apartado, apartados[apartado].map { block -> withExercise(block, change, apartado == target) })
        }
        return cuaderno.copy(apartados = apartados)
    }

    /** [block] sin el ejercicio de [change] y, si es su bloque de destino y no se borra, con la versión nueva. */
    private fun withExercise(block: Bloque, change: EdicionEjercicio, isTargetSection: Boolean): Bloque {
        val without = block.ejercicios.filter { it.id != change.id }
        val exercises = if (!change.borrado && isTargetSection && block.id == change.bloqueId) {
            val exercise =
                Ejercicio(change.id, change.orden, change.nombre, change.descripcion, change.dosis, change.notas, change.editadoEn)
            sortedExercises(without + exercise)
        } else {
            without
        }
        return if (exercises == block.ejercicios) block else block.copy(ejercicios = exercises)
    }

    private fun sortedBlocks(blocks: List<Bloque>) = blocks.sortedWith(compareBy<Bloque> { it.orden }.thenByDescending { it.editadoEn })

    private fun sortedExercises(exercises: List<Ejercicio>) =
        exercises.sortedWith(compareBy<Ejercicio> { it.orden }.thenByDescending { it.editadoEn })
}
