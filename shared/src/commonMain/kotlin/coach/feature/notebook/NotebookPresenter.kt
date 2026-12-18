package coach.feature.notebook

import coach.core.ui.Messages
import coach.data.LoadError
import coach.data.notebook.Apartado
import coach.data.notebook.Bloque
import coach.data.notebook.Cuaderno

/** Del cuaderno a lo que pinta la pestaña: tarjetas, progreso, opciones de la ficha y líneas de estado. */
object NotebookPresenter {
    fun blocks(cuaderno: Cuaderno, section: Apartado, done: Set<String>): List<BlockCard> {
        val blocks = cuaderno.apartados[section]
        return blocks.mapIndexed { index, block ->
            BlockCard(
                id = block.id,
                number = (index + 1).toString(),
                title = block.titulo,
                isBackToBack = block.ejercicios.size > 1,
                exercises = block.ejercicios.map { exercise ->
                    ExerciseRow(
                        id = exercise.id,
                        name = exercise.nombre,
                        dose = exercise.dosis?.takeIf { it.isNotBlank() },
                        note = exercise.notas.takeIf { it.isNotBlank() },
                        description = exercise.descripcion.takeIf { it.isNotBlank() },
                        isDone = exercise.id in done,
                    )
                },
                isFirst = index == 0,
                isLast = index == blocks.lastIndex,
            )
        }
    }

    fun progress(cards: List<BlockCard>): BlockProgress {
        val exercises = cards.flatMap { it.exercises }
        val done = exercises.count { it.isDone }
        return BlockProgress("$done de ${exercises.size} hechos", done, exercises.size)
    }

    fun blockChoices(blocks: List<Bloque>): List<BlockChoice> =
        blocks.mapIndexed { index, block -> BlockChoice(block.id, "${index + 1} · ${block.titulo}") }

    /** Línea de estado del cuaderno (sin red, cambios por enviar); null si todo está al día. */
    fun status(pending: Int, isOffline: Boolean): String? {
        val changes = if (pending == 1) "1 cambio" else "$pending cambios"
        return when {
            isOffline && pending == 0 -> "Sin conexión · usando la copia de este móvil"
            isOffline -> "Sin conexión · $changes ${if (pending == 1) "pendiente" else "pendientes"}"
            pending > 0 -> "Guardando $changes…"
            else -> null
        }
    }

    /** Cambios que el servidor rechazó al sincronizar; null si ninguno. */
    fun discarded(count: Int): String? = when (count) {
        0 -> null
        1 -> "Un cambio no se pudo guardar: el servidor no lo aceptó."
        else -> "$count cambios no se pudieron guardar: el servidor no los aceptó."
    }

    /** Aviso cuando no se pudo sincronizar pero se sigue con la copia local. */
    fun syncWarning(error: LoadError): String = when (error) {
        LoadError.Unauthorized ->
            "La sesión ha caducado. Tus cambios se guardan en este móvil y se enviarán cuando " +
                "vuelvas a entrar con Face ID."

        else -> Messages.of(error)
    }
}
