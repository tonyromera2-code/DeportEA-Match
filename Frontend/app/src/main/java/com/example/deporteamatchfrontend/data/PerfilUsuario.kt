package com.example.deporteamatchfrontend.data

import com.google.gson.annotations.SerializedName

/**
 * Modelo que representa el perfil socio-deportivo completo del usuario autenticado,
 * incluyendo su fotografía codificada en Base64.
 *
 * @see "OEF1 Sistema de registro y perfiles"
 * @see "RF2 Gestión de Perfil"
 * @see "CU02 Gestionar Perfil Socio-Deportivo"
 */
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