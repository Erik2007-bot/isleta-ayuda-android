package com.isletaayuda.app.repository

import com.isletaayuda.app.model.Recurso
import com.isletaayuda.app.model.RecursoEscritura
import com.isletaayuda.app.network.ClienteApi
import retrofit2.Response

class RecursoRepository {
    suspend fun obtenerRecursos(): List<Recurso> = ClienteApi.recursos.obtenerRecursos()

    suspend fun crearRecurso(token: String, recurso: RecursoEscritura): Int =
        codigo(ClienteApi.recursos.crearRecurso("Bearer $token", recurso))

    suspend fun actualizarRecurso(id: Long, token: String, recurso: RecursoEscritura): Int =
        codigo(ClienteApi.recursos.actualizarRecurso(id, "Bearer $token", recurso))

    suspend fun eliminarRecurso(id: Long, token: String): Int =
        codigo(ClienteApi.recursos.eliminarRecurso(id, "Bearer $token"))

    private fun codigo(respuesta: Response<Unit>): Int {
        respuesta.errorBody()?.close()
        return respuesta.code()
    }
}
