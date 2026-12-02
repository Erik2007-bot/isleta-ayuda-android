package com.isletaayuda.app.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.isletaayuda.app.model.Recurso
import com.isletaayuda.app.repository.RecursoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface EstadoRecursos {
    data object Cargando : EstadoRecursos
    data object Eliminando : EstadoRecursos
    data class Exito(val recursos: List<Recurso>) : EstadoRecursos
    data class ErrorEliminar(val recursos: List<Recurso>, val errorAutorizacion: Boolean) : EstadoRecursos
    data object Error : EstadoRecursos
}

class RecursosViewModel : ViewModel() {
    private val repositorio = RecursoRepository()
    private val _estado = MutableStateFlow<EstadoRecursos>(EstadoRecursos.Cargando)
    val estado = _estado.asStateFlow()
    private var cargaRecursos: Job? = null

    init {
        cargarRecursos()
    }

    fun cargarRecursos() {
        cargaRecursos?.cancel()
        _estado.value = EstadoRecursos.Cargando
        cargaRecursos = viewModelScope.launch {
            try {
                _estado.value = EstadoRecursos.Exito(repositorio.obtenerRecursos())
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                Log.e("ISLETA_API", "Error en GET /api/recursos", error)
                _estado.value = EstadoRecursos.Error
            }
        }
    }

    fun eliminarRecurso(id: Long, token: String) {
        val recursos = when (val actual = _estado.value) {
            is EstadoRecursos.Exito -> actual.recursos
            is EstadoRecursos.ErrorEliminar -> actual.recursos
            else -> return
        }

        _estado.value = EstadoRecursos.Eliminando
        viewModelScope.launch {
            try {
                val codigo = repositorio.eliminarRecurso(id, token)
                Log.i("ISLETA_API", "DELETE /api/recursos/$id: HTTP $codigo")
                if (codigo == 204) {
                    cargarRecursos()
                } else {
                    _estado.value = EstadoRecursos.ErrorEliminar(recursos, codigo == 401 || codigo == 403)
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                Log.e("ISLETA_API", "Error en DELETE /api/recursos/$id")
                _estado.value = EstadoRecursos.ErrorEliminar(recursos, errorAutorizacion = false)
            }
        }
    }
}
