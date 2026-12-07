package com.example.deporteamatchfrontend.data

import com.google.gson.annotations.SerializedName

/**
 * DTO que recoge el resumen estadístico, la valoración media, el listado de reseñas
 * recibidas y las notificaciones activas del usuario autenticado.
 *
 * @see "RF9 Historial y Estadísticas"
 * @see "RF10 Notificaciones"
 * @see "CU08 Consultar Estadísticas y Notificaciones"
 */
data class EstadisticasUsuario(
    @SerializedName("estadoCuenta")
    val estadoCuenta: String? = null,
    @SerializedName("eventosCreados")
    val eventosCreados: Int? = null,
    @SerializedName("eventosCreadosAbiertos")
    val eventosCreadosAbiertos: Int? = null,
    @SerializedName("eventosParticipados")
    val eventosParticipados: Int? = null,
    @SerializedName("eventosParticipadosAbiertos")
    val eventosParticipadosAbiertos: Int? = null,
    @SerializedName("notificaciones")
    val notificaciones: List<String?>? = null,
    @SerializedName("totalValoraciones")
    val totalValoraciones: Int? = null,
    @SerializedName("valoracionMedia")
    val valoracionMedia: String? = null,
    @SerializedName("valoracionesRecibidas")
    val valoracionesRecibidas: List<ValoracionRecibida>? = null
)

/**
 * Detalle individual de una puntuación o denuncia recibida tras participar en un evento.
 *
 * @see "RF8 Sistema de Valoración"
 * @see "RF11 Sistema de Denuncias y Moderación"
 */
data class ValoracionRecibida(
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("puntuacion")
    val puntuacion: Int? = null,
    @SerializedName("nota")
    val nota: String? = null,
    @SerializedName("esDenuncia")
    val esDenuncia: Boolean? = null,
    @SerializedName("evaluadorNombre")
    val evaluadorNombre: String? = null,
    @SerializedName("eventoTitulo")
    val eventoTitulo: String? = null,
    @SerializedName("fecha")
    val fecha: String? = null
)