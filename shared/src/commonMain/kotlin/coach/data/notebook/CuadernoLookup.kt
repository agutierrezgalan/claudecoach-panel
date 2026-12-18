package coach.data.notebook

/** Un bloque y el apartado en el que está. */
internal data class BlockPlace(val apartado: Apartado, val bloque: Bloque)

/** Un ejercicio con su bloque y su apartado. */
internal data class ExercisePlace(val apartado: Apartado, val bloque: Bloque, val ejercicio: Ejercicio)

/** El bloque [id] en cualquier apartado; null si no está. */
internal fun Cuaderno.findBlock(id: String): BlockPlace? = Apartado.entries.firstNotNullOfOrNull { apartado ->
    apartados[apartado].firstOrNull { it.id == id }?.let { BlockPlace(apartado, it) }
}

/** El ejercicio [id] en cualquier bloque; null si no está. */
internal fun Cuaderno.findExercise(id: String): ExercisePlace? = Apartado.entries.firstNotNullOfOrNull { apartado ->
    apartados[apartado].firstNotNullOfOrNull { block ->
        block.ejercicios.firstOrNull { it.id == id }?.let { ExercisePlace(apartado, block, it) }
    }
}
