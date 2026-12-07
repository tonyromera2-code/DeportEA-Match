package com.example.deporteamatchfrontend.screen.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.deporteamatchfrontend.data.Registro
import com.example.deporteamatchfrontend.repository.ApiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * ViewModel encargado de gestionar el ciclo completo de autenticación:
 * inicio de sesión, registro con verificación por código de 6 dígitos,
 * recuperación de contraseña y cierre de sesión.
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ApiRepository(application)

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensajeError = MutableStateFlow<String?>(null)
    val mensajeError: StateFlow<String?> = _mensajeError.asStateFlow()

    private val _mensajeInfo = MutableStateFlow<String?>(null)
    val mensajeInfo: StateFlow<String?> = _mensajeInfo.asStateFlow()

    private val _correoPendienteVerificacion = MutableStateFlow<String?>(null)
    val correoPendienteVerificacion: StateFlow<String?> = _correoPendienteVerificacion.asStateFlow()

    private val _sesionIniciada = MutableStateFlow(repository.haySesionActiva())
    val sesionIniciada: StateFlow<Boolean> = _sesionIniciada.asStateFlow()

    fun limpiarError() {
        _mensajeError.value = null
        _mensajeInfo.value = null
    }

    fun cancelarVerificacion() {
        _correoPendienteVerificacion.value = null
        limpiarError()
    }

    fun iniciarSesion(correo: String, contrasena: String) {
        if (correo.isBlank() || contrasena.isBlank()) {
            _mensajeError.value = "Introduce tu correo y contraseña"
            return
        }
        viewModelScope.launch {
            _cargando.value = true
            limpiarError()
            try {
                val respuesta = repository.login(correo.trim(), contrasena)
                if (respuesta.isSuccessful && respuesta.body()?.token != null) {
                    val body = respuesta.body()!!
                    repository.guardarSesion(
                        token = body.token!!,
                        usuarioId = body.usuarioId ?: -1L,
                        nombre = body.nombre ?: "",
                        correo = body.correo ?: correo.trim()
                    )
                    _sesionIniciada.value = true
                } else {
                    _mensajeError.value = extraerError(respuesta.errorBody()?.string(), "Correo o contraseña incorrectos")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de conexión con el servidor: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    fun registrarUsuario(
        nombre: String,
        correo: String,
        contrasena: String,
        edadTexto: String,
        nivelDeportivo: String,
        biografia: String
    ) {
        if (nombre.isBlank() || correo.isBlank() || contrasena.isBlank()) {
            _mensajeError.value = "Nombre, correo y contraseña son obligatorios"
            return
        }
        viewModelScope.launch {
            _cargando.value = true
            limpiarError()
            try {
                val respuesta = repository.registrar(
                    Registro(
                        nombre = nombre.trim(),
                        correo = correo.trim(),
                        contrasena = contrasena,
                        edad = edadTexto.toIntOrNull(),
                        nivelDeportivo = nivelDeportivo,
                        biografia = biografia.trim(),
                        rol = "USUARIO"
                    )
                )
                if (respuesta.isSuccessful && respuesta.body() != null) {
                    val body = respuesta.body()!!
                    val destino = body.correo ?: correo.trim()
                    _correoPendienteVerificacion.value = destino
                    _mensajeInfo.value = "Te hemos enviado un código de 6 dígitos a $destino"
                } else {
                    _mensajeError.value = extraerError(respuesta.errorBody()?.string(), "No se pudo completar el registro")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de conexión con el servidor: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    fun verificarCodigo(codigo: String) {
        val correo = _correoPendienteVerificacion.value ?: return
        if (codigo.trim().length != 6) {
            _mensajeError.value = "Introduce el código de 6 dígitos"
            return
        }
        viewModelScope.launch {
            _cargando.value = true
            limpiarError()
            try {
                val respuesta = repository.verificarCuenta(correo, codigo.trim())
                if (respuesta.isSuccessful && respuesta.body()?.token != null) {
                    val body = respuesta.body()!!
                    _correoPendienteVerificacion.value = null
                    limpiarError()
                    repository.guardarSesion(
                        token = body.token!!,
                        usuarioId = body.usuarioId ?: -1L,
                        nombre = body.nombre ?: "",
                        correo = body.correo ?: correo
                    )
                    _sesionIniciada.value = true
                } else {
                    _mensajeError.value = extraerError(respuesta.errorBody()?.string(), "Código incorrecto")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    fun reenviarCodigoVerificacion() {
        val correo = _correoPendienteVerificacion.value ?: return
        viewModelScope.launch {
            _cargando.value = true
            _mensajeError.value = null
            try {
                val res = repository.reenviarCodigo(correo)
                if (res.isSuccessful) {
                    _mensajeInfo.value = "Hemos reenviado un nuevo código a $correo"
                } else {
                    _mensajeError.value = extraerError(res.errorBody()?.string(), "No se pudo reenviar el código")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    fun recuperarContrasena(correo: String, onEnviado: (String) -> Unit) {
        if (correo.isBlank()) {
            _mensajeError.value = "Escribe tu correo electrónico para recuperar la clave"
            return
        }
        viewModelScope.launch {
            _cargando.value = true
            limpiarError()
            try {
                val res = repository.recuperarContrasena(correo.trim())
                if (res.isSuccessful) {
                    val msg = res.body()?.mensaje ?: "Revisa tu correo para ver tu contraseña temporal"
                    _mensajeInfo.value = msg
                    onEnviado(msg)
                } else {
                    _mensajeError.value = extraerError(res.errorBody()?.string(), "No se pudo procesar la solicitud")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    fun cerrarSesion() {
        _correoPendienteVerificacion.value = null
        limpiarError()
        repository.cerrarSesion()
        _sesionIniciada.value = false
    }

    private fun extraerError(errorJson: String?, defecto: String): String {
        return try {
            if (errorJson != null) JSONObject(errorJson).optString("error", defecto) else defecto
        } catch (_: Exception) {
            defecto
        }
    }
}