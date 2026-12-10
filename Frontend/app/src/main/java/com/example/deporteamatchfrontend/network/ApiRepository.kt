package com.example.deporteamatchfrontend.repository

import android.content.Context
import com.example.deporteamatchfrontend.data.*
import com.example.deporteamatchfrontend.network.ApiInterface
import retrofit2.Response

/**
 * Repositorio único del cliente Android que centraliza las llamadas a Retrofit
 * e inyecta automáticamente la cabecera {@code Authorization: Bearer <token>} desde {@link SesionManager}.
 *
 * @see "OET1 Arquitectura Cliente-Servidor"
 * @see "RNF2 Seguridad y Privacidad"
 * @see "RNF6 Mantenibilidad (MVVM)"
 */
class ApiRepository(context: Context) {

    private val sesionManager = SesionManager(context)

    private val apiInterface: ApiInterface = ApiInterface.create()

    private fun bearerToken(): String = "Bearer ${sesionManager.obtenerToken() ?: ""}"

    fun obtenerUsuarioIdActual(): Long = sesionManager.obtenerUsuarioId()

    // --- 1. AUTENTICACIÓN Y SESIÓN (CU 01) ---
    suspend fun login(correo: String, contrasena: String): Response<AuthResponse> {
        return apiInterface.login(Login(correo = correo, contrasena = contrasena))
    }

    suspend fun registrar(request: Registro): Response<AuthResponse> {
        return apiInterface.registrar(request)
    }

    fun guardarSesion(token: String, usuarioId: Long, nombre: String, correo: String) {
        sesionManager.guardarSesion(token, usuarioId, nombre, correo)
    }

    fun haySesionActiva(): Boolean = sesionManager.obtenerToken() != null

    fun cerrarSesion() = sesionManager.cerrarSesion()

    // --- 2. PERFIL Y ESTADÍSTICAS (CU 02 / CU 08) ---
    suspend fun obtenerPerfil(): Response<PerfilUsuario> {
        return apiInterface.obtenerPerfil(bearerToken())
    }

    suspend fun actualizarPerfil(datos: Map<String, Any?>): Response<PerfilUsuario> {
        return apiInterface.actualizarPerfil(bearerToken(), datos)
    }

    suspend fun obtenerEstadisticas(): Response<EstadisticasUsuario> {
        return apiInterface.obtenerEstadisticas(bearerToken())
    }

    suspend fun eliminarPerfil(): Response<Any> {
        return apiInterface.eliminarPerfil(bearerToken())
    }

    // --- 3. EVENTOS Y MATCHMAKING (CU 03 / CU 04) ---
    suspend fun filtrarEventos(
        actividad: String? = null,
        ubicacion: String? = null,
        nivel: String? = null,
        soloConPlazas: Boolean = false
    ): Response<List<Evento>> {
        return apiInterface.filtrarEventos(bearerToken(), actividad, ubicacion, nivel, soloConPlazas)
    }

    suspend fun obtenerEventosOrganizador(): Response<List<Evento>> {
        return apiInterface.obtenerEventosOrganizador(bearerToken(), sesionManager.obtenerUsuarioId())
    }

    suspend fun crearEvento(evento: Evento): Response<Evento> {
        return apiInterface.crearEvento(bearerToken(), evento)
    }

    suspend fun modificarEvento(eventoId: Long, evento: Evento): Response<Evento> {
        return apiInterface.modificarEvento(bearerToken(), eventoId, evento)
    }

    suspend fun cancelarEvento(eventoId: Long): Response<Evento> {
        return apiInterface.cancelarEvento(bearerToken(), eventoId)
    }

    // --- 4. RESERVAS Y APROBACIÓN (CU 03 / RN 9) ---
    suspend fun obtenerMisReservas(): Response<List<Reserva>> {
        return apiInterface.obtenerReservasUsuario(bearerToken(), sesionManager.obtenerUsuarioId())
    }

    suspend fun obtenerParticipantesEvento(eventoId: Long): Response<List<Reserva>> {
        return apiInterface.obtenerParticipantesEvento(bearerToken(), eventoId)
    }

    suspend fun inscribirseEvento(eventoId: Long): Response<Reserva> {
        return apiInterface.inscribirseEvento(bearerToken(), eventoId)
    }

    suspend fun aceptarSolicitudReserva(reservaId: Long): Response<Reserva> {
        return apiInterface.aceptarSolicitudReserva(bearerToken(), reservaId)
    }

    suspend fun rechazarSolicitudReserva(reservaId: Long): Response<Reserva> {
        return apiInterface.rechazarSolicitudReserva(bearerToken(), reservaId)
    }

    suspend fun cancelarReserva(eventoId: Long): Response<Reserva> {
        return apiInterface.cancelarReserva(bearerToken(), eventoId)
    }

    // --- 5. COMENTARIOS, VALORACIONES Y VERIFICACIÓN (CU 06 / CU 07 / RN 10) ---
    suspend fun obtenerComentarios(eventoId: Long): Response<List<Comentario>> {
        return apiInterface.obtenerComentarios(bearerToken(), eventoId)
    }

    suspend fun publicarComentario(eventoId: Long, texto: String): Response<Comentario> {
        return apiInterface.publicarComentario(bearerToken(), eventoId, mapOf("texto" to texto))
    }

    suspend fun emitirValoracion(valoracion: Valoracion): Response<Any> {
        return apiInterface.emitirValoracion(bearerToken(), valoracion)
    }

    suspend fun verificarCuenta(correo: String, codigo: String): Response<AuthResponse> {
        return apiInterface.verificarCuenta(mapOf("correo" to correo, "codigo" to codigo))
    }

    suspend fun reenviarCodigo(correo: String): Response<AuthResponse> {
        return apiInterface.reenviarCodigo(mapOf("correo" to correo))
    }

    suspend fun recuperarContrasena(correo: String): Response<AuthResponse> {
        return apiInterface.recuperarContrasena(mapOf("correo" to correo))
    }

    // --- 6. PERFILES PÚBLICOS, AMISTADES Y MURO (RF 12 / RF 13) ---
    suspend fun obtenerPerfilPublico(usuarioId: Long): Response<PerfilPublico> {
        return apiInterface.obtenerPerfilPublico(bearerToken(), usuarioId)
    }

    suspend fun obtenerAmigosYSolicitudes(): Response<ListaAmigosResponse> {
        return apiInterface.obtenerAmigosYSolicitudes(bearerToken())
    }

    suspend fun solicitarAmistad(receptorId: Long): Response<Any> {
        return apiInterface.solicitarAmistad(bearerToken(), receptorId)
    }

    suspend fun aceptarAmistad(amistadId: Long): Response<Any> {
        return apiInterface.aceptarAmistad(bearerToken(), amistadId)
    }

    suspend fun eliminarAmistad(amistadId: Long): Response<Any> {
        return apiInterface.eliminarAmistad(bearerToken(), amistadId)
    }

    suspend fun publicarEnMuro(destinatarioId: Long, texto: String): Response<Any> {
        return apiInterface.publicarEnMuro(bearerToken(), destinatarioId, mapOf("texto" to texto))
    }

    suspend fun eliminarMensajeMuro(mensajeId: Long): Response<Any> {
        return apiInterface.eliminarMensajeMuro(bearerToken(), mensajeId)
    }
}