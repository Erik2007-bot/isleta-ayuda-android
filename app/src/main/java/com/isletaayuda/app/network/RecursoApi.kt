package com.isletaayuda.app.network

import com.google.gson.GsonBuilder
import com.isletaayuda.app.model.Recurso
import com.isletaayuda.app.model.RecursoEscritura
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface RecursoApi {
    @GET("api/recursos")
    suspend fun obtenerRecursos(): List<Recurso>

    @POST("api/recursos")
    suspend fun crearRecurso(
        @Header("Authorization") autorizacion: String,
        @Body recurso: RecursoEscritura
    ): Response<Unit>

    @PUT("api/recursos/{id}")
    suspend fun actualizarRecurso(
        @Path("id") id: Long,
        @Header("Authorization") autorizacion: String,
        @Body recurso: RecursoEscritura
    ): Response<Unit>

    @DELETE("api/recursos/{id}")
    suspend fun eliminarRecurso(
        @Path("id") id: Long,
        @Header("Authorization") autorizacion: String
    ): Response<Unit>
}

object ClienteApi {
    val recursos: RecursoApi by lazy {
        Retrofit.Builder()
            .baseUrl("http://10.0.2.2:8080/")
            .addConverterFactory(
                GsonConverterFactory.create(GsonBuilder().serializeNulls().create())
            )
            .build()
            .create(RecursoApi::class.java)
    }
}
