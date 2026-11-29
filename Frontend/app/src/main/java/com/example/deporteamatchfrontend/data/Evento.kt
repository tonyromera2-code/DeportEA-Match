package com.example.deporteamatchfrontend.data


import com.google.gson.annotations.SerializedName

data class Evento(
    @SerializedName("actividad")
    val actividad: String? = null,
    @SerializedName("avisoCambio")
    val avisoCambio: String? = null,
    @SerializedName("duracion")
    val duracion: Int? = null,
    @SerializedName("estado")
    val estado: String? = null,
    @SerializedName("fechaEvento")
    val fechaEvento: String? = null,
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("nivelExigido")
    val nivelExigido: String? = null,
    @SerializedName("organizador")
    val organizador: Organizador? = null,
    @SerializedName("titulo")
    val titulo: String? = null,
    @SerializedName("ubicacion")
    val ubicacion: String? = null,
    @SerializedName("vacantes")
    val vacantes: Int? = null
) {
    data class Organizador(
        @SerializedName("correo")
        val correo: String? = null,
        @SerializedName("id")
        val id: Long? = null,
        @SerializedName("nivelDeportivo")
        val nivelDeportivo: String? = null,
        @SerializedName("nombre")
        val nombre: String? = null
    )
}