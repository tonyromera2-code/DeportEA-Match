package com.example.deporteamatchfrontend.data

import com.google.gson.annotations.SerializedName

/**
 * DTO que mapea la respuesta del servidor en los procesos de registro,
 * verificación por correo electrónico, recuperación de clave e inicio de sesión.
 *
 * @see "RF1 Registro y autenticación"
 * @see "RN10 Verificación de Cuenta por Correo Electrónico"
 * @see "CU01 Registro e Inicio de Sesión"
 */
data class AuthResponse(
    @SerializedName("correo")
    val correo: String? = null,
    @SerializedName("error")
    val error: String? = null,
    @SerializedName("estadoCuenta")
    val estadoCuenta: String? = null,
    @SerializedName("nombre")
    val nombre: String? = null,
    @SerializedName("token")
    val token: String? = null,
    @SerializedName("usuarioId")
    val usuarioId: Long? = null,
    @SerializedName("requiereVerificacion")
    val requiereVerificacion: Boolean? = null,
    @SerializedName("mensaje")
    val mensaje: String? = null
)