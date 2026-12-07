package com.example.deporteamatchfrontend.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Gestor de persistencia local mediante {@link SharedPreferences} para almacenar
 * el token JWT y los datos identificativos básicos de la sesión activa.
 *
 * @see "RF1 Registro y autenticación"
 * @see "RNF2 Seguridad y Privacidad"
 */
class SesionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("deportea_prefs", Context.MODE_PRIVATE)

    /**
     * Guarda las credenciales de sesión tras un login o verificación exitosa.
     */
    fun guardarSesion(token: String, usuarioId: Long, nombre: String, correo: String) {
        prefs.edit()
            .putString("jwt_token", token)
            .putLong("usuario_id", usuarioId)
            .putString("usuario_nombre", nombre)
            .putString("usuario_correo", correo)
            .apply()
    }

    fun obtenerToken(): String? = prefs.getString("jwt_token", null)

    fun obtenerUsuarioId(): Long = prefs.getLong("usuario_id", -1L)

    fun obtenerNombre(): String = prefs.getString("usuario_nombre", "") ?: ""

    fun obtenerCorreo(): String = prefs.getString("usuario_correo", "") ?: ""

    /**
     * Elimina todos los datos de sesión al cerrar la cuenta o salir de la aplicación.
     */
    fun cerrarSesion() {
        prefs.edit().clear().apply()
    }
}