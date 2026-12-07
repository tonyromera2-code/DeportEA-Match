package com.example.deporteamatchfrontend.data

import com.google.gson.annotations.SerializedName

/**
 * Cuerpo de petición JSON enviado al dar de alta una cuenta nueva en {@code /api/auth/registro}.
 *
 * @see "RF1 Registro y autenticación"
 * @see "CU01 Registro e Inicio de Sesión"
 */
data class Registro(
    @SerializedName("biografia")
    val biografia: String? = null,
    @SerializedName("contrasena")
    val contrasena: String? = null,
    @SerializedName("correo")
    val correo: String? = null,
    @SerializedName("edad")
    val edad: Int? = null,
    @SerializedName("nivelDeportivo")
    val nivelDeportivo: String? = null,
    @SerializedName("nombre")
    val nombre: String? = null,
    @SerializedName("rol")
    val rol: String? = null
)