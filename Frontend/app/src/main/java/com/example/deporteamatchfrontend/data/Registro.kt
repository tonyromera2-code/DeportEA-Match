package com.example.deporteamatchfrontend.data


import com.google.gson.annotations.SerializedName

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