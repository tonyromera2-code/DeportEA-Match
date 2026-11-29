package com.example.deporteamatchfrontend.data


import com.google.gson.annotations.SerializedName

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
    data class Usuario(
        @SerializedName("correo")
        val correo: String? = null,
        @SerializedName("id")
        val id: Long? = null,
        @SerializedName("nombre")
        val nombre: String? = null
    )
}