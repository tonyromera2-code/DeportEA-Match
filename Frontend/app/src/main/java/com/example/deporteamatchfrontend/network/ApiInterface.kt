package com.example.deporteamatchfrontend.network

import com.example.deporteamatchfrontend.data.AuthResponse
import com.example.deporteamatchfrontend.data.Comentario
import com.example.deporteamatchfrontend.data.EstadisticasUsuario
import com.example.deporteamatchfrontend.data.Evento
import com.example.deporteamatchfrontend.data.ListaAmigosResponse
import com.example.deporteamatchfrontend.data.Login
import com.example.deporteamatchfrontend.data.PerfilPublico
import com.example.deporteamatchfrontend.data.PerfilUsuario
import com.example.deporteamatchfrontend.data.Registro
import com.example.deporteamatchfrontend.data.Reserva
import com.example.deporteamatchfrontend.data.Valoracion
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Definición declarativa de todos los endpoints REST consumidos mediante Retrofit.
 * Incluye la configuración del cliente HTTP apuntando al servidor desplegado en la nube.
 *
 * @see "OET1 Arquitectura Cliente-Servidor"
 * @see "OET3 Desarrollo de API REST"
 * @see "RNF1 Arquitectura y Comunicación"
 * @see "RNF2 Seguridad y Privacidad"
 * @see "RNF7 Despliegue Cloud y Correo Transaccional"
 */
interface ApiInterface {
    // --- AUTENTICACIÓN (CU 01) ---
    @POST("api/auth/registro")
    suspend fun registrar(@Body request: Registro): Response<AuthResponse>

    @POST("api/auth/login")
    suspend fun login(@Body request: Login): Response<AuthResponse>

    // --- PERFIL Y ESTADÍSTICAS (CU 02 / CU 08) ---
    @GET("api/usuarios/perfil")
    suspend fun obtenerPerfil(@Header("Authorization") token: String): Response<PerfilUsuario>

    @PUT("api/usuarios/perfil")
    suspend fun actualizarPerfil(
        @Header("Authorization") token: String,
        @Body datos: Map<String, @JvmSuppressWildcards Any?>
    ): Response<PerfilUsuario>

    @GET("api/usuarios/estadisticas")
    suspend fun obtenerEstadisticas(@Header("Authorization") token: String): Response<EstadisticasUsuario>

    @DELETE("api/usuarios/perfil")
    suspend fun eliminarPerfil(@Header("Authorization") token: String): Response<Any>

    // --- EVENTOS Y MATCHMAKING (CU 03 / CU 04) ---
    @GET("api/eventos/filtrar")
    suspend fun filtrarEventos(
        @Header("Authorization") token: String,
        @Query("actividad") actividad: String? = null,
        @Query("ubicacion") ubicacion: String? = null,
        @Query("nivel") nivel: String? = null,
        @Query("soloConPlazas") soloConPlazas: Boolean = false
    ): Response<List<Evento>>

    @GET("api/eventos/organizador/{organizadorId}")
    suspend fun obtenerEventosOrganizador(
        @Header("Authorization") token: String,
        @Path("organizadorId") organizadorId: Long
    ): Response<List<Evento>>

    @POST("api/eventos/crear")
    suspend fun crearEvento(
        @Header("Authorization") token: String,
        @Body evento: Evento
    ): Response<Evento>

    @PUT("api/eventos/{id}")
    suspend fun modificarEvento(
        @Header("Authorization") token: String,
        @Path("id") eventoId: Long,
        @Body evento: Evento
    ): Response<Evento>

    @PUT("api/eventos/{id}/cancelar")
    suspend fun cancelarEvento(
        @Header("Authorization") token: String,
        @Path("id") eventoId: Long
    ): Response<Evento>

    // --- RESERVAS Y APROBACIÓN (CU 03 / RN 9) ---
    @GET("api/reservas/usuario/{usuarioId}")
    suspend fun obtenerReservasUsuario(
        @Header("Authorization") token: String,
        @Path("usuarioId") usuarioId: Long
    ): Response<List<Reserva>>

    @GET("api/reservas/evento/{eventoId}")
    suspend fun obtenerParticipantesEvento(
        @Header("Authorization") token: String,
        @Path("eventoId") eventoId: Long
    ): Response<List<Reserva>>

    @POST("api/reservas/inscribir/{eventoId}")
    suspend fun inscribirseEvento(
        @Header("Authorization") token: String,
        @Path("eventoId") eventoId: Long
    ): Response<Reserva>

    @PUT("api/reservas/{reservaId}/aceptar")
    suspend fun aceptarSolicitudReserva(
        @Header("Authorization") token: String,
        @Path("reservaId") reservaId: Long
    ): Response<Reserva>

    @PUT("api/reservas/{reservaId}/rechazar")
    suspend fun rechazarSolicitudReserva(
        @Header("Authorization") token: String,
        @Path("reservaId") reservaId: Long
    ): Response<Reserva>

    @PUT("api/reservas/cancelar/{eventoId}")
    suspend fun cancelarReserva(
        @Header("Authorization") token: String,
        @Path("eventoId") eventoId: Long
    ): Response<Reserva>

    // --- COMENTARIOS (CU 06) ---
    @GET("api/comentarios/evento/{eventoId}")
    suspend fun obtenerComentarios(
        @Header("Authorization") token: String,
        @Path("eventoId") eventoId: Long
    ): Response<List<Comentario>>

    @POST("api/comentarios/evento/{eventoId}")
    suspend fun publicarComentario(
        @Header("Authorization") token: String,
        @Path("eventoId") eventoId: Long,
        @Body cuerpo: Map<String, String>
    ): Response<Comentario>

    // --- VALORACIONES Y DENUNCIAS (CU 07) ---
    @POST("api/valoraciones/emitir")
    suspend fun emitirValoracion(
        @Header("Authorization") token: String,
        @Body valoracion: Valoracion
    ): Response<Any>

    // --- VERIFICACIÓN DE CUENTA Y RECUPERACIÓN (RN 10) ---
    @POST("api/auth/verificar")
    suspend fun verificarCuenta(@Body datos: Map<String, String>): Response<AuthResponse>

    @POST("api/auth/reenviar-codigo")
    suspend fun reenviarCodigo(@Body datos: Map<String, String>): Response<AuthResponse>

    @POST("api/auth/recuperar")
    suspend fun recuperarContrasena(@Body datos: Map<String, String>): Response<AuthResponse>

    // --- SOCIAL Y AMIGOS (RF 12 / RF 13) ---
    @GET("api/social/perfil/{usuarioId}")
    suspend fun obtenerPerfilPublico(
        @Header("Authorization") token: String,
        @Path("usuarioId") usuarioId: Long
    ): Response<PerfilPublico>

    @GET("api/social/amigos")
    suspend fun obtenerAmigosYSolicitudes(
        @Header("Authorization") token: String
    ): Response<ListaAmigosResponse>

    @POST("api/social/amistad/solicitar/{receptorId}")
    suspend fun solicitarAmistad(
        @Header("Authorization") token: String,
        @Path("receptorId") receptorId: Long
    ): Response<Any>

    @PUT("api/social/amistad/{amistadId}/aceptar")
    suspend fun aceptarAmistad(
        @Header("Authorization") token: String,
        @Path("amistadId") amistadId: Long
    ): Response<Any>

    @DELETE("api/social/amistad/{amistadId}")
    suspend fun eliminarAmistad(
        @Header("Authorization") token: String,
        @Path("amistadId") amistadId: Long
    ): Response<Any>

    @POST("api/social/muro/{destinatarioId}")
    suspend fun publicarEnMuro(
        @Header("Authorization") token: String,
        @Path("destinatarioId") destinatarioId: Long,
        @Body cuerpo: Map<String, String>
    ): Response<Any>

    @DELETE("api/social/muro/{mensajeId}")
    suspend fun eliminarMensajeMuro(
        @Header("Authorization") token: String,
        @Path("mensajeId") mensajeId: Long
    ): Response<Any>

    // Conexión con la API desplegada en Render bajo HTTPS (RNF 2 / RNF 7)
    companion object {
        const val BASE_URL = "https://deportea-match-backend.onrender.com/"

        /**
         * Construye una instancia configurada de {@link ApiInterface} con tiempos de espera ampliados
         * para tolerar el arranque en frío del servidor cloud.
         */
        fun create(): ApiInterface {
            val client = OkHttpClient.Builder()
                .connectTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .writeTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .build()

            val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build()

            return retrofit.create(ApiInterface::class.java)
        }
    }
}