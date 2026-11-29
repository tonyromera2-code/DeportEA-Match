package com.example.deporteamatchfrontend.data

import android.content.Context
import android.content.SharedPreferences

class SesionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("deportea_prefs", Context.MODE_PRIVATE)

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

    fun cerrarSesion() {
        prefs.edit().clear().apply()
    }
}