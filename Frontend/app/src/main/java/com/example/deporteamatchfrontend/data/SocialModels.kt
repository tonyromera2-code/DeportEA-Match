package com.example.deporteamatchfrontend.data

import com.google.gson.annotations.SerializedName

/**
 * DTO con la información pública de otro deportista, su relación de amistad
 * respecto al usuario actual y los mensajes de su muro si son amigos.
 *
 * @see "RF12 Red Social de Deportistas y Gestión de Amistades"
 * @see "RF13 Muro Social Privado entre Amigos"
 */
data class PerfilPublico(
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("nombre")
    val nombre: String? = null,
    @SerializedName("edad")
    val edad: Int? = null,
    @SerializedName("biografia")
    val biografia: String? = null,
    @SerializedName("nivelDeportivo")
    val nivelDeportivo: String? = null,
    @SerializedName("fotoPerfilBase64")
    val fotoPerfilBase64: String? = null,
    @SerializedName("eventosCreados")
    val eventosCreados: Int? = null,
    @SerializedName("eventosParticipados")
    val eventosParticipados: Int? = null,
    @SerializedName("valoracionMedia")
    val valoracionMedia: String? = null,
    @SerializedName("totalValoraciones")
    val totalValoraciones: Int? = null,
    @SerializedName("valoracionesRecibidas")
    val valoracionesRecibidas: List<ValoracionRecibida>? = null,
    @SerializedName("estadoAmistad")
    val estadoAmistad: String? = null, // YO, NINGUNA, PENDIENTE_ENVIADA, PENDIENTE_RECIBIDA, AMIGOS
    @SerializedName("amistadId")
    val amistadId: Long? = null,
    @SerializedName("mensajesMuro")
    val mensajesMuro: List<MensajeMuro>? = null
)

/**
 * Representa una publicación escrita en el muro personal de un amigo.
 *
 * @see "RF13 Muro Social Privado entre Amigos"
 */
data class MensajeMuro(
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("autorId")
    val autorId: Long? = null,
    @SerializedName("autorNombre")
    val autorNombre: String? = null,
    @SerializedName("texto")
    val texto: String? = null,
    @SerializedName("fecha")
    val fecha: String? = null
)

/**
 * Datos resumidos de un contacto para mostrar en las listas de amigos y peticiones pendientes.
 *
 * @see "RF12 Red Social de Deportistas y Gestión de Amistades"
 */
data class ResumenAmistad(
    @SerializedName("amistadId")
    val amistadId: Long? = null,
    @SerializedName("usuarioId")
    val usuarioId: Long? = null,
    @SerializedName("nombre")
    val nombre: String? = null,
    @SerializedName("nivelDeportivo")
    val nivelDeportivo: String? = null,
    @SerializedName("biografia")
    val biografia: String? = null
)

/**
 * Respuesta combinada con las solicitudes de amistad recibidas y los amigos confirmados.
 *
 * @see "RF12 Red Social de Deportistas y Gestión de Amistades"
 */
data class ListaAmigosResponse(
    @SerializedName("solicitudesRecibidas")
    val solicitudesRecibidas: List<ResumenAmistad>? = null,
    @SerializedName("amigos")
    val amigos: List<ResumenAmistad>? = null
)