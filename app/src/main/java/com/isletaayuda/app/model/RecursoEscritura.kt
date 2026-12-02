package com.isletaayuda.app.model

data class RecursoEscritura(
    val nombre: String,
    val descripcion: String,
    // Valores de prueba para el alta de PGL. Los IDs ya existen en MariaDB.
    val direccion: String? = "Las Palmas de Gran Canaria",
    val telefono: String? = "",
    val web: String? = "",
    val horario: String? = "De prueba",
    val idOrganizacion: Long = 1,
    val idsCategorias: List<Long> = listOf(1),
    val activo: Boolean = true
) {
    fun conservarDatosDe(recurso: Recurso): RecursoEscritura = copy(
        direccion = recurso.direccion,
        telefono = recurso.telefono,
        web = recurso.web,
        horario = recurso.horario,
        idOrganizacion = recurso.organizacion?.id ?: idOrganizacion,
        idsCategorias = recurso.categorias?.map { it.id } ?: idsCategorias,
        // El GET actual no incluye activo. En ese caso se usa el valor de prueba.
        activo = recurso.activo ?: activo
    )
}
