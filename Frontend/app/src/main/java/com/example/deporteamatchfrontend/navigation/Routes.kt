package com.example.deporteamatchfrontend.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Routes : NavKey {
    @Serializable
    data object Login : Routes

    @Serializable
    data object Registro : Routes

    @Serializable
    data object Explorar : Routes

    @Serializable
    data object MisActividades : Routes

    @Serializable
    data class Perfil(val abrirEnAmigos: Boolean = false) : Routes

    @Serializable
    data object CrearEvento : Routes

    @Serializable
    data object EditarEvento : Routes

    @Serializable
    data class DetalleEvento(val abrirEnComentarios: Boolean = false) : Routes

    @Serializable
    data class PerfilPublico(val usuarioId: Long) : Routes
}