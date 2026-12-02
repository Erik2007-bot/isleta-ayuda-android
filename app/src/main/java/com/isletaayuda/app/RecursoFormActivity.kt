package com.isletaayuda.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import com.isletaayuda.app.model.Recurso
import com.isletaayuda.app.viewmodel.EstadoFormulario
import com.isletaayuda.app.viewmodel.RecursoFormViewModel

class RecursoFormActivity : ComponentActivity() {
    companion object {
        const val EXTRA_RECURSO = "com.isletaayuda.app.RECURSO"
    }

    private val viewModel: RecursoFormViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val original = IntentCompat.getSerializableExtra(intent, EXTRA_RECURSO, Recurso::class.java)

        setContent {
            val estado by viewModel.estado.collectAsState()
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()

            LaunchedEffect(estado) {
                if (estado == EstadoFormulario.Exito) {
                    setResult(RESULT_OK)
                    finish()
                }
            }

            MaterialTheme(colorScheme = colors) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RecursoForm(
                        original = original,
                        estado = estado,
                        onGuardar = { nombre, descripcion, token ->
                            viewModel.guardar(original, nombre, descripcion, token)
                        },
                        onCancelar = { finish() }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecursoForm(
    original: Recurso?,
    estado: EstadoFormulario,
    onGuardar: (String, String, String) -> Unit,
    onCancelar: () -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf(original?.nombre.orEmpty()) }
    var descripcion by rememberSaveable { mutableStateOf(original?.descripcion.orEmpty()) }
    var token by remember { mutableStateOf("") }
    var validar by remember { mutableStateOf(false) }
    val camposValidos = nombre.isNotBlank() && descripcion.isNotBlank() && token.isNotBlank()
    val ocupado = estado == EstadoFormulario.Guardando || estado == EstadoFormulario.Exito

    BackHandler(enabled = ocupado) {}

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(if (original == null) R.string.nuevo_recurso else R.string.editar_recurso),
            style = MaterialTheme.typography.headlineMedium
        )
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.nombre_recurso)) },
            enabled = !ocupado,
            isError = validar && nombre.isBlank(),
            singleLine = true
        )
        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.descripcion_recurso)) },
            enabled = !ocupado,
            isError = validar && descripcion.isBlank(),
            minLines = 3
        )
        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.recurso_token_admin)) },
            supportingText = { Text(stringResource(R.string.recurso_token_ayuda)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            enabled = !ocupado,
            isError = validar && token.isBlank(),
            singleLine = true
        )

        val mensajeError = when {
            validar && !camposValidos -> R.string.recurso_campos_obligatorios
            estado == EstadoFormulario.ErrorAutorizacion -> R.string.recurso_error_autorizacion
            estado == EstadoFormulario.Error -> R.string.recurso_error_guardar
            else -> null
        }
        if (mensajeError != null) {
            Text(stringResource(mensajeError), color = MaterialTheme.colorScheme.error)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = !ocupado,
                onClick = {
                    validar = !camposValidos
                    if (camposValidos) {
                        onGuardar(nombre.trim(), descripcion.trim(), token.trim())
                        token = ""
                    }
                }
            ) {
                Text(stringResource(if (ocupado) R.string.recurso_guardando else R.string.guardar))
            }
            TextButton(onClick = onCancelar, enabled = !ocupado) {
                Text(stringResource(R.string.cancelar))
            }
        }
    }
}
