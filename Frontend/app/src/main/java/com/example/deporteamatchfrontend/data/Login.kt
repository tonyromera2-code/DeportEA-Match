package com.example.deporteamatchfrontend.data

import com.google.gson.annotations.SerializedName

/**
 * Cuerpo de petición JSON enviado al endpoint {@code /api/auth/login}.
 *
 * @see "RF1 Registro y autenticación"
 * @see "CU01 Registro e Inicio de Sesión"
 */
data class Login(
    @SerializedName("contrasena")
    val contrasena: String? = null,
    @SerializedName("correo")
    val correo: String? = null
)