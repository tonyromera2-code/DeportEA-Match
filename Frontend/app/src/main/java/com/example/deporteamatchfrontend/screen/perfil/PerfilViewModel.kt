package com.example.deporteamatchfrontend.screen.perfil

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.deporteamatchfrontend.data.EstadisticasUsuario
import com.example.deporteamatchfrontend.data.PerfilUsuario
import com.example.deporteamatchfrontend.repository.ApiRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * ViewModel del perfil privado del usuario autenticado: gestiona la carga
 * de datos personales, estadísticas, persistencia local de notificaciones leídas,
 * compresión/codificación de foto de perfil en Base64 y borrado de cuenta.
 */
class PerfilViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ApiRepository(application)
    private val prefsNotif = application.getSharedPreferences("deportea_notificaciones", Context.MODE_PRIVATE)

    private val _perfil = MutableStateFlow<PerfilUsuario?>(null)
    val perfil: StateFlow<PerfilUsuario?> = _perfil.asStateFlow()

    private val _estadisticas = MutableStateFlow(EstadisticasUsuario())
    val estadisticas: StateFlow<EstadisticasUsuario> = _estadisticas.asStateFlow()

    private val _notificacionesLeidas = MutableStateFlow<Set<String>>(
        prefsNotif.getStringSet("leidas", emptySet())?.toSet() ?: emptySet()
    )
    val notificacionesLeidas: StateFlow<Set<String>> = _notificacionesLeidas.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    fun marcarNotificacionComoLeida(aviso: String) {
        val actualizadas = _notificacionesLeidas.value + aviso
        prefsNotif.edit().putStringSet("leidas", actualizadas).apply()
        _notificacionesLeidas.value = actualizadas
    }

    fun marcarTodasComoLeidas() {
        val todas = _estadisticas.value.notificaciones.orEmpty().filterNotNull()
        if (todas.isEmpty()) return
        val actualizadas = _notificacionesLeidas.value + todas
        prefsNotif.edit().putStringSet("leidas", actualizadas).apply()
        _notificacionesLeidas.value = actualizadas
    }

    fun cargarDatosPerfil() {
        viewModelScope.launch {
            _cargando.value = true
            try {
                val resPerfil = repository.obtenerPerfil()
                if (resPerfil.isSuccessful) {
                    _perfil.value = resPerfil.body()
                }
                val resStats = repository.obtenerEstadisticas()
                if (resStats.isSuccessful && resStats.body() != null) {
                    _estadisticas.value = resStats.body()!!
                }
            } catch (e: Exception) {
                _mensaje.value = "Error al cargar el perfil: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    fun actualizarPerfil(
        nombre: String,
        edadTexto: String,
        nivelDeportivo: String,
        biografia: String,
        nuevaFotoUri: Uri?
    ) {
        viewModelScope.launch {
            _cargando.value = true
            _mensaje.value = null
            try {
                val datos = mutableMapOf<String, Any?>(
                    "nombre" to nombre.trim(),
                    "edad" to edadTexto.toIntOrNull(),
                    "nivelDeportivo" to nivelDeportivo,
                    "biografia" to biografia.trim()
                )
                if (nuevaFotoUri != null) {
                    val base64 = convertirUriABase64(nuevaFotoUri)
                    if (base64 != null) {
                        datos["fotoPerfilBase64"] = base64
                    }
                }
                val respuesta = repository.actualizarPerfil(datos)
                if (respuesta.isSuccessful) {
                    _perfil.value = respuesta.body()
                    _mensaje.value = "Perfil actualizado correctamente"
                } else {
                    _mensaje.value = "No se pudieron guardar los cambios"
                }
            } catch (e: Exception) {
                _mensaje.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    fun eliminarCuenta(onExito: () -> Unit) {
        viewModelScope.launch {
            _cargando.value = true
            _mensaje.value = null
            try {
                val respuesta = repository.eliminarPerfil()
                if (respuesta.isSuccessful) {
                    onExito()
                } else {
                    _mensaje.value = "No se pudo eliminar la cuenta"
                }
            } catch (e: Exception) {
                _mensaje.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    private suspend fun convertirUriABase64(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                val bitmapOriginal = BitmapFactory.decodeStream(stream) ?: return@withContext null
                val escalado = Bitmap.createScaledBitmap(bitmapOriginal, 300, 300, true)
                val salida = ByteArrayOutputStream()
                escalado.compress(Bitmap.CompressFormat.JPEG, 80, salida)
                Base64.encodeToString(salida.toByteArray(), Base64.NO_WRAP)
            }
        } catch (_: Exception) {
            null
        }
    }
}