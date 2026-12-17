package coach.data.notebook

/**
 * Aplica cambios al cuaderno en el dispositivo, con las mismas reglas que el backend: gana la última edición
 * por elemento (editado_en) y borrar quita el elemento (con sus ejercicios, si es un bloque).
 * Sirve para ver al momento lo editado y lo que sigue en la cola sin conexión.
 */
object CuadernoOps {
    fun apply(c: Cuaderno, cambio: Edicion): Cuaderno = when (cambio) {
        is EdicionBloque -> applyBlock(c, cambio)
        is EdicionEjercicio -> applyExercise(c, cambio)
    }

    fun apply(c: Cuaderno, m: Marca): Cuaderno {
        val day = c.recuperacion.firstOrNull { it.fecha == m.fecha }
        val before = day?.hechos.orEmpty()
        val after = if (m.hecho) (if (m.ejercicioId in before) before else before + m.ejercicioId) else before - m.ejercicioId
        if (after == before) return c
        val others = c.recuperacion.filter { it.fecha != m.fecha }
        val days = if (after.isEmpty()) others else (others + DiaRecuperacion(m.fecha, after)).sortedBy { it.fecha }
        return c.copy(recuperacion = days)
    }

    fun applyAll(c: Cuaderno, q: Pendientes): Cuaderno =
        q.marcas.fold(q.cambios.fold(c) { acc, x -> apply(acc, x) }) { acc, m -> apply(acc, m) }

    private fun sortBlocks(bs: List<Bloque>) = bs.sortedWith(compareBy<Bloque> { it.orden }.thenByDescending { it.editadoEn })
    private fun sortExercises(es: List<Ejercicio>) = es.sortedWith(compareBy<Ejercicio> { it.orden }.thenByDescending { it.editadoEn })

    private fun applyBlock(c: Cuaderno, x: EdicionBloque): Cuaderno {
        val current = Apartado.entries.firstNotNullOfOrNull { a -> c.apartados[a].firstOrNull { it.id == x.id }?.let { a to it } }
        if (current != null && current.second.editadoEn > x.editadoEn) return c
        var ap = c.apartados
        if (current != null) ap = ap.with(current.first, ap[current.first].filter { it.id != x.id })
        if (!x.borrado) {
            val block = Bloque(x.id, x.orden, x.titulo, x.editadoEn, current?.second?.ejercicios.orEmpty())
            ap = ap.with(x.apartado, sortBlocks(ap[x.apartado] + block))
        }
        return c.copy(apartados = ap)
    }

    private fun applyExercise(c: Cuaderno, x: EdicionEjercicio): Cuaderno {
        val current = Apartado.entries.asSequence().flatMap { c.apartados[it] }.flatMap { it.ejercicios }.firstOrNull { it.id == x.id }
        if (current != null && current.editadoEn > x.editadoEn) return c
        val target = Apartado.entries.firstOrNull { a -> c.apartados[a].any { it.id == x.bloqueId } }
        var ap = c.apartados
        for (a in Apartado.entries) {
            ap = ap.with(
                a,
                ap[a].map { b ->
                    val without = b.ejercicios.filter { it.id != x.id }
                    val ejercicios = if (!x.borrado && a == target && b.id == x.bloqueId) {
                        sortExercises(without + Ejercicio(x.id, x.orden, x.nombre, x.descripcion, x.dosis, x.notas, x.editadoEn))
                    } else {
                        without
                    }
                    if (ejercicios == b.ejercicios) b else b.copy(ejercicios = ejercicios)
                },
            )
        }
        return c.copy(apartados = ap)
    }
}
