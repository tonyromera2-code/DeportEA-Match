package com.example.deporteamatchfrontend.data


import com.google.gson.annotations.SerializedName

data class Valoracion(
    @SerializedName("esDenuncia")
    val esDenuncia: Boolean? = null,
    @SerializedName("evaluadoId")
    val evaluadoId: Long? = null,
    @SerializedName("eventoId")
    val eventoId: Long? = null,
    @SerializedName("nota")
    val nota: String? = null,
    @SerializedName("puntuacion")
    val puntuacion: Int? = null
)