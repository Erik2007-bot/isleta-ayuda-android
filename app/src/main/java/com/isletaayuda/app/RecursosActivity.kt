package com.isletaayuda.app

import android.Manifest
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.isletaayuda.app.model.Recurso
import com.isletaayuda.app.viewmodel.EstadoRecursos
import com.isletaayuda.app.viewmodel.RecursosViewModel
import kotlinx.coroutines.launch

class RecursosActivity : AppCompatActivity() {
    private val viewModel: RecursosViewModel by viewModels()
    private var observandoRecursos = false
    private var dialogoEliminar: AlertDialog? = null
    private val solicitarRedLocal = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) observarRecursos()
    }
    private val abrirFormulario = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        if (resultado.resultCode == RESULT_OK && !necesitaPermisoRedLocal()) {
            observarRecursos()
            viewModel.cargarRecursos()
        }
    }

    override fun onDestroy() {
        dialogoEliminar?.dismiss()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_recursos)

        val root = findViewById<View>(R.id.recursos_root)
        val paddingLeft = root.paddingLeft
        val paddingTop = root.paddingTop
        val paddingRight = root.paddingRight
        val paddingBottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                paddingLeft + systemBars.left,
                paddingTop + systemBars.top,
                paddingRight + systemBars.right,
                paddingBottom + systemBars.bottom
            )
            insets
        }

        findViewById<Button>(R.id.btn_anadir_recurso).setOnClickListener {
            abrirFormulario.launch(Intent(this, RecursoFormActivity::class.java))
        }

        if (necesitaPermisoRedLocal()) {
            findViewById<TextView>(R.id.estado_recursos).setText(R.string.recursos_permiso_red_local)
            if (savedInstanceState == null) {
                solicitarRedLocal.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
            }
        } else {
            observarRecursos()
        }
    }

    private fun necesitaPermisoRedLocal(): Boolean {
        val esDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        return esDebug && Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) !=
            PackageManager.PERMISSION_GRANTED
    }

    private fun observarRecursos() {
        if (observandoRecursos) return
        observandoRecursos = true

        val estadoTexto = findViewById<TextView>(R.id.estado_recursos)
        val lista = findViewById<LinearLayout>(R.id.lista_recursos)
        val anadir = findViewById<Button>(R.id.btn_anadir_recurso)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.estado.collect { estado ->
                    val mensaje = when (estado) {
                        EstadoRecursos.Cargando -> R.string.recursos_cargando
                        EstadoRecursos.Eliminando -> R.string.recurso_eliminando
                        EstadoRecursos.Error -> R.string.recursos_error
                        is EstadoRecursos.ErrorEliminar -> {
                            if (estado.errorAutorizacion) R.string.recurso_error_autorizacion
                            else R.string.recurso_error_eliminar
                        }
                        is EstadoRecursos.Exito -> {
                            if (estado.recursos.isEmpty()) R.string.recursos_vacios else null
                        }
                    }

                    estadoTexto.isVisible = mensaje != null
                    if (mensaje != null) estadoTexto.setText(mensaje)
                    anadir.isEnabled = estado != EstadoRecursos.Eliminando

                    lista.removeAllViews()
                    when (estado) {
                        is EstadoRecursos.Exito -> mostrarRecursos(lista, estado.recursos)
                        is EstadoRecursos.ErrorEliminar -> mostrarRecursos(lista, estado.recursos)
                        else -> Unit
                    }
                }
            }
        }
    }

    private fun mostrarRecursos(lista: LinearLayout, recursos: List<Recurso>) {
        for (recurso in recursos) {
            val fila = layoutInflater.inflate(R.layout.item_recurso, lista, false)
            fila.findViewById<TextView>(R.id.item_recurso_nombre).text = recurso.nombre
            fila.findViewById<TextView>(R.id.item_recurso_descripcion).apply {
                text = recurso.descripcion
                isVisible = !recurso.descripcion.isNullOrBlank()
            }

            val categorias = recurso.categorias.orEmpty().joinToString(", ") { it.nombre }
            fila.findViewById<TextView>(R.id.item_recurso_categorias).text =
                if (categorias.isEmpty()) getString(R.string.recurso_sin_categorias)
                else getString(R.string.recurso_categorias, categorias)

            fila.findViewById<Button>(R.id.item_recurso_editar).setOnClickListener {
                val intent = Intent(this, RecursoFormActivity::class.java)
                    .putExtra(RecursoFormActivity.EXTRA_RECURSO, recurso)
                abrirFormulario.launch(intent)
            }
            fila.findViewById<Button>(R.id.item_recurso_eliminar).setOnClickListener {
                confirmarEliminacion(recurso)
            }

            lista.addView(fila)
        }
    }

    private fun confirmarEliminacion(recurso: Recurso) {
        val contenido = layoutInflater.inflate(R.layout.dialog_eliminar_recurso, null)
        val campoToken = contenido.findViewById<EditText>(R.id.token_eliminar_recurso)
        val dialogo = AlertDialog.Builder(this)
            .setTitle(R.string.eliminar_recurso)
            .setMessage(getString(R.string.recurso_confirmar_eliminar, recurso.nombre, recurso.id))
            .setView(contenido)
            .setNegativeButton(R.string.cancelar, null)
            .setPositiveButton(R.string.eliminar, null)
            .create()

        dialogoEliminar = dialogo
        dialogo.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        dialogo.setOnDismissListener {
            campoToken.text.clear()
            dialogoEliminar = null
        }
        dialogo.show()
        dialogo.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val token = campoToken.text.toString().trim()
            if (token.isEmpty()) {
                campoToken.error = getString(R.string.recurso_token_obligatorio)
            } else {
                campoToken.text.clear()
                dialogo.dismiss()
                viewModel.eliminarRecurso(recurso.id, token)
            }
        }
    }
}
