package coach.data.notebook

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
