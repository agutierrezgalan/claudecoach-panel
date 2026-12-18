package coach.data.notebook

import kotlinx.serialization.Serializable

/** Cola de lo que aún no ha llegado al backend (persistida en el dispositivo). Solo lo último de cada cosa. */
@Serializable
data class Pendientes(val cambios: List<Edicion> = emptyList(), val marcas: List<Marca> = emptyList()) {
    val size: Int get() = cambios.size + marcas.size

    fun plus(nuevos: List<Edicion>): Pendientes {
        val ids = nuevos.map { it.id }.toSet()
        return copy(cambios = cambios.filter { it.id !in ids } + nuevos)
    }

    fun plusMark(mark: Marca): Pendientes =
        copy(marcas = marcas.filterNot { it.fecha == mark.fecha && it.ejercicioId == mark.ejercicioId } + mark)
}

/** Casillas «hecho» de la sesión de hoy: solo en este dispositivo y se vacían al cambiar de día. */
@Serializable
data class Hechos(val fecha: String, val ids: Set<String> = emptySet())
