package coach.data.notebook

/** Límites del backend (backend/src/cuaderno.ts, LIMITS), con el texto que ve el usuario. */
object CuadernoRules {
    const val MAX_NAME = 80
    const val MAX_TITLE = 80
    const val MAX_DOSE = 40
    const val MAX_NOTES = 300
    const val MAX_DESCRIPTION = 1000

    fun check(form: ExerciseForm): String? = when {
        form.nombre.isBlank() -> "Ponle un nombre."
        form.nombre.trim().length > MAX_NAME -> "El nombre admite $MAX_NAME caracteres como mucho."
        form.dosis.trim().length > MAX_DOSE -> "La dosis admite $MAX_DOSE caracteres como mucho."
        form.notas.trim().length > MAX_NOTES -> "La nota admite $MAX_NOTES caracteres como mucho."
        form.descripcion.trim().length > MAX_DESCRIPTION -> "La descripción admite $MAX_DESCRIPTION caracteres como mucho."
        else -> null
    }

    fun checkTitle(title: String): String? = when {
        title.isBlank() -> "Ponle un título."
        title.trim().length > MAX_TITLE -> "El título admite $MAX_TITLE caracteres como mucho."
        else -> null
    }
}
