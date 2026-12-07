package com.example.deporteamatchfrontend.data

import com.google.gson.annotations.SerializedName

/**
 * Modelo de datos que representa una actividad socio-deportiva o cultural
 * intercambiada entre la app Android y la API REST.
 *
 * @see "RF3 Creación de Eventos"
 * @see "RF4 Búsqueda y Matchmaking"
 * @see "RF10 Notificaciones"
 * @see "CU03 Buscar e Inscribirse a Evento"
 * @see "CU04 Crear y Gestionar Evento"
 */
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
    /**
     * Resumen del usuario creador del evento incluido en la respuesta JSON.
     */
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