package com.example.deporteamatchfrontend.data


import com.google.gson.annotations.SerializedName

data class PerfilUsuario(
    @SerializedName("biografia")
    val biografia: String? = null,
    @SerializedName("correo")
    val correo: String? = null,
    @SerializedName("edad")
    val edad: Int? = null,
    @SerializedName("estadoCuenta")
    val estadoCuenta: String? = null,
    @SerializedName("fechaRegistro")
    val fechaRegistro: String? = null,
    @SerializedName("fotoPerfilBase64")
    val fotoPerfilBase64: String? = null,
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("nivelDeportivo")
    val nivelDeportivo: String? = null,
    @SerializedName("nombre")
    val nombre: String? = null,
    @SerializedName("rol")
    val rol: String? = null
)