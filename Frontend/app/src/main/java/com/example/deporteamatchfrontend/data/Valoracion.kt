package com.example.deporteamatchfrontend.data

import com.google.gson.annotations.SerializedName

/**
 * Cuerpo JSON enviado al backend para puntuar de 1 a 5 estrellas o denunciar
 * a un asistente tras la finalización de un evento.
 *
 * @see "RF8 Sistema de Valoración"
 * @see "RF11 Sistema de Denuncias y Moderación"
 * @see "CU07 Valorar/Denunciar al Usuario"
 */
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