package com.example.deporteamatchfrontend.data

import com.google.gson.annotations.SerializedName

/**
 * Modelo de datos que representa un mensaje publicado en el tablón interno de un evento.
 *
 * @see "RF7 Comunicación Interna"
 * @see "CU06 Publicar Comentario"
 */
data class Comentario(
    @SerializedName("fechaPublicacion")
    val fechaPublicacion: String? = null,
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("texto")
    val texto: String? = null,
    @SerializedName("usuario")
    val usuario: Usuario? = null
) {
    /**
     * Datos básicos del autor del comentario recibidos desde la API.
     */
    data class Usuario(
        @SerializedName("correo")
        val correo: String? = null,
        @SerializedName("id")
        val id: Long? = null,
        @SerializedName("nombre")
        val nombre: String? = null
    )
}