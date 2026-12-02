package com.isletaayuda.app.model

import java.io.Serializable

data class Recurso(
    val id: Long,
    val nombre: String,
    val descripcion: String?,
    val direccion: String?,
    val telefono: String?,
    val web: String?,
    val horario: String?,
    val organizacion: Organizacion?,
    val categorias: List<Categoria>?,
    val activo: Boolean? = null
) : Serializable

data class Organizacion(val id: Long, val nombre: String) : Serializable

data class Categoria(val id: Long, val nombre: String, val slug: String) : Serializable
