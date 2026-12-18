package coach.feature.notebook

import coach.data.notebook.Bloque
import coach.data.notebook.ExerciseForm

/** Ficha de edición abierta: lo que se edita ([id] null = nuevo), sus campos al abrirla y el problema al guardar. */
sealed interface Editor {
    val id: String?
    val error: String?
    val isNew: Boolean get() = id == null

    data class Block(override val id: String?, val title: String, override val error: String? = null) : Editor {
        companion object {
            /** Ficha del bloque [blockId] de [blocks]; si no está, la de uno nuevo. */
            fun of(blocks: List<Bloque>, blockId: String?): Block {
                val block = blocks.firstOrNull { it.id == blockId }
                return Block(id = block?.id, title = block?.titulo.orEmpty())
            }
        }
    }

    /** [draft] trae el bloque elegido de inicio: el suyo, el pedido o el primero del apartado. */
    data class Exercise(
        override val id: String?,
        val draft: ExerciseForm,
        val blocks: List<BlockChoice>,
        override val error: String? = null,
    ) : Editor {
        companion object {
            /** Ficha del ejercicio [exerciseId] de [blocks]; si no está, la de uno nuevo en [blockId]. */
            fun of(blocks: List<Bloque>, exerciseId: String?, blockId: String?): Exercise {
                val block = blocks.firstOrNull { block -> block.ejercicios.any { it.id == exerciseId } }
                val exercise = block?.ejercicios?.first { it.id == exerciseId }
                val draft = ExerciseForm(
                    nombre = exercise?.nombre.orEmpty(),
                    dosis = exercise?.dosis.orEmpty(),
                    notas = exercise?.notas.orEmpty(),
                    descripcion = exercise?.descripcion.orEmpty(),
                    bloqueId = block?.id ?: blockId ?: blocks.firstOrNull()?.id.orEmpty(),
                )
                return Exercise(id = exercise?.id, draft = draft, blocks = NotebookPresenter.blockChoices(blocks))
            }
        }
    }
}
