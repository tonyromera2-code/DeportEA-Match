package com.example.deporteamatchfrontend.data


import com.google.gson.annotations.SerializedName

data class EstadisticasUsuario(
    @SerializedName("estadoCuenta")
    val estadoCuenta: String? = null,
    @SerializedName("eventosCreados")
    val eventosCreados: Int? = null,
    @SerializedName("eventosParticipados")
    val eventosParticipados: Int? = null,
    @SerializedName("notificaciones")
    val notificaciones: List<String?>? = null,
    @SerializedName("totalValoraciones")
    val totalValoraciones: Int? = null,
    @SerializedName("valoracionMedia")
    val valoracionMedia: String? = null
)