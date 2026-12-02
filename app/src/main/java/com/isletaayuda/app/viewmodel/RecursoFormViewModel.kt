package com.isletaayuda.app.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.isletaayuda.app.model.Recurso
import com.isletaayuda.app.model.RecursoEscritura
import com.isletaayuda.app.repository.RecursoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class EstadoFormulario {
    Inicial, Guardando, Exito, ErrorAutorizacion, Error
}

class RecursoFormViewModel : ViewModel() {
    private val repositorio = RecursoRepository()
    private val _estado = MutableStateFlow(EstadoFormulario.Inicial)
    val estado = _estado.asStateFlow()

    fun guardar(original: Recurso?, nombre: String, descripcion: String, token: String) {
        if (_estado.value == EstadoFormulario.Guardando || _estado.value == EstadoFormulario.Exito) {
            return
        }

        val operacion = if (original == null) "POST /api/recursos" else "PUT /api/recursos/${original.id}"
        val codigoEsperado = if (original == null) 201 else 200
        _estado.value = EstadoFormulario.Guardando
        viewModelScope.launch {
            try {
                val datos = RecursoEscritura(nombre, descripcion)
                val codigo = if (original == null) {
                    repositorio.crearRecurso(token, datos)
                } else {
                    repositorio.actualizarRecurso(original.id, token, datos.conservarDatosDe(original))
                }
                Log.i("ISLETA_API", "$operacion: HTTP $codigo")
                _estado.value = when (codigo) {
                    codigoEsperado -> EstadoFormulario.Exito
                    401, 403 -> EstadoFormulario.ErrorAutorizacion
                    else -> EstadoFormulario.Error
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                // La excepción podría contener datos de la petición, incluida la cabecera.
                Log.e("ISLETA_API", "Error en $operacion")
                _estado.value = EstadoFormulario.Error
            }
        }
    }
}
