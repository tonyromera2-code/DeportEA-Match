package com.example.deporteamatchfrontend.data

import com.google.gson.annotations.SerializedName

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
    @SerializedName("codigoAviso")
    val codigoAviso: String? = null,
    @SerializedName("mensaje")
    val mensaje: String? = null
)