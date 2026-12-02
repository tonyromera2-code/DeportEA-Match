package com.example.deporteamatchfrontend.data

import com.google.gson.annotations.SerializedName

data class Reserva(
    @SerializedName("estado")
    val estado: String? = null,
    @SerializedName("evento")
    val evento: Evento? = null,
    @SerializedName("fechaReserva")
    val fechaReserva: String? = null,
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("usuario")
    val usuario: Usuario? = null
) {
    data class Evento(
        @SerializedName("actividad")
        val actividad: String? = null,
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
        val organizador: com.example.deporteamatchfrontend.data.Evento.Organizador? = null,
        @SerializedName("titulo")
        val titulo: String? = null,
        @SerializedName("ubicacion")
        val ubicacion: String? = null,
        @SerializedName("vacantes")
        val vacantes: Int? = null
    )

    data class Usuario(
        @SerializedName("correo")
        val correo: String? = null,
        @SerializedName("id")
        val id: Long? = null,
        @SerializedName("nombre")
        val nombre: String? = null,
        @SerializedName("nivelDeportivo")
        val nivelDeportivo: String? = null
    )
}