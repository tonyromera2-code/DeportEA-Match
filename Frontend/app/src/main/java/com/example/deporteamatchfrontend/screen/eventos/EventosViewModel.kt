package com.example.deporteamatchfrontend.screen.eventos

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.deporteamatchfrontend.data.Comentario
import com.example.deporteamatchfrontend.data.Evento
import com.example.deporteamatchfrontend.data.Reserva
import com.example.deporteamatchfrontend.data.Valoracion
import com.example.deporteamatchfrontend.repository.ApiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * ViewModel encargado del estado de los eventos, el filtrado de búsqueda,
 * el ciclo de reservas y el tablón de comentarios y valoraciones.
 *
 * @see "RNF6 Mantenibilidad (MVVM)"
 * @see "RF3 Creación de Eventos"
 * @see "RF4 Búsqueda y Matchmaking"
 * @see "RF5 Gestión de Reservas"
 * @see "RF7 Comunicación Interna"
 * @see "RF8 Sistema de Valoración"
 */
class EventosViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ApiRepository(application)

    private val _eventosDisponibles = MutableStateFlow<List<Evento>>(emptyList())
    val eventosDisponibles: StateFlow<List<Evento>> = _eventosDisponibles.asStateFlow()

    private val _misEventosCreados = MutableStateFlow<List<Evento>>(emptyList())
    val misEventosCreados: StateFlow<List<Evento>> = _misEventosCreados.asStateFlow()

    private val _misReservas = MutableStateFlow<List<Reserva>>(emptyList())
    val misReservas: StateFlow<List<Reserva>> = _misReservas.asStateFlow()

    private val _participantesEvento = MutableStateFlow<List<Reserva>>(emptyList())
    val participantesEvento: StateFlow<List<Reserva>> = _participantesEvento.asStateFlow()

    private val _comentariosEvento = MutableStateFlow<List<Comentario>>(emptyList())
    val comentariosEvento: StateFlow<List<Comentario>> = _comentariosEvento.asStateFlow()

    private val _eventoSeleccionado = MutableStateFlow<Evento?>(null)
    val eventoSeleccionado: StateFlow<Evento?> = _eventoSeleccionado.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensajeExito = MutableStateFlow<String?>(null)
    val mensajeExito: StateFlow<String?> = _mensajeExito.asStateFlow()

    private val _mensajeError = MutableStateFlow<String?>(null)
    val mensajeError: StateFlow<String?> = _mensajeError.asStateFlow()

    val usuarioActualId: Long
        get() = repository.obtenerUsuarioIdActual()

    fun seleccionarEvento(evento: Evento?) {
        _eventoSeleccionado.value = evento
    }

    fun limpiarMensajes() {
        _mensajeExito.value = null
        _mensajeError.value = null
    }

    /**
     * Descarga el catálogo de eventos activos filtrando por actividad, zona, nivel o plazas (RF 4 / CU 03).
     */
    fun cargarEventosFiltrados(
        actividad: String? = null,
        ubicacion: String? = null,
        nivel: String? = null,
        soloConPlazas: Boolean = false
    ) {
        viewModelScope.launch {
            _cargando.value = true
            _mensajeError.value = null
            try {
                val res = repository.filtrarEventos(
                    actividad = actividad?.takeIf { it.isNotBlank() },
                    ubicacion = ubicacion?.takeIf { it.isNotBlank() },
                    nivel = nivel?.takeIf { it.isNotBlank() && it != "Todos" },
                    soloConPlazas = soloConPlazas
                )
                if (res.isSuccessful && res.body() != null) {
                    _eventosDisponibles.value = res.body()!!
                } else {
                    _mensajeError.value = "No se pudieron cargar los eventos"
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de conexión: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    /**
     * Carga tanto los eventos creados por el usuario como sus reservas y solicitudes (RF 3 / RF 5 / RF 9).
     */
    fun cargarMisActividades() {
        viewModelScope.launch {
            _cargando.value = true
            try {
                val resCreados = repository.obtenerEventosOrganizador()
                if (resCreados.isSuccessful && resCreados.body() != null) {
                    _misEventosCreados.value = resCreados.body()!!
                }
                val resReservas = repository.obtenerMisReservas()
                if (resReservas.isSuccessful && resReservas.body() != null) {
                    _misReservas.value = resReservas.body()!!
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error al cargar tus actividades: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    /**
     * Publica un evento nuevo exigiendo al menos 1 plaza libre inicial (RF 3 / CU 04).
     */
    fun crearEvento(
        titulo: String,
        actividad: String,
        nivelExigido: String,
        vacantesTexto: String,
        ubicacion: String,
        fechaEvento: String,
        duracionTexto: String,
        onExito: () -> Unit
    ) {
        val vacantes = vacantesTexto.toIntOrNull()
        val duracion = duracionTexto.toIntOrNull() ?: 60
        if (titulo.isBlank() || actividad.isBlank() || ubicacion.isBlank() || fechaEvento.isBlank() || vacantes == null || vacantes <= 0) {
            _mensajeError.value = "Rellena todos los campos obligatorios correctamente"
            return
        }

        viewModelScope.launch {
            _cargando.value = true
            limpiarMensajes()
            try {
                val nuevo = Evento(
                    titulo = titulo.trim(),
                    actividad = actividad.trim(),
                    nivelExigido = nivelExigido,
                    vacantes = vacantes,
                    ubicacion = ubicacion.trim(),
                    fechaEvento = fechaEvento.trim(),
                    duracion = duracion,
                    estado = "ACTIVO"
                )
                val res = repository.crearEvento(nuevo)
                if (res.isSuccessful) {
                    _mensajeExito.value = "Evento publicado correctamente"
                    cargarEventosFiltrados()
                    cargarMisActividades()
                    onExito()
                } else {
                    _mensajeError.value = extraerError(res.errorBody()?.string(), "Error al crear el evento")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    /**
     * Actualiza un evento existente permitiendo 0 plazas libres si ya completó su aforo,
     * bloqueando únicamente valores negativos (RF 3 / RN 3 / CU 04).
     */
    fun modificarEvento(
        eventoId: Long,
        titulo: String,
        actividad: String,
        nivelExigido: String,
        vacantesTexto: String,
        ubicacion: String,
        fechaEvento: String,
        duracionTexto: String,
        onExito: () -> Unit
    ) {
        val vacantes = vacantesTexto.toIntOrNull()
        val duracion = duracionTexto.toIntOrNull() ?: 60
        if (titulo.isBlank() || actividad.isBlank() || ubicacion.isBlank() || fechaEvento.isBlank() || vacantes == null || vacantes < 0) {
            _mensajeError.value = "Rellena todos los campos obligatorios correctamente"
            return
        }

        viewModelScope.launch {
            _cargando.value = true
            limpiarMensajes()
            try {
                val editado = Evento(
                    id = eventoId,
                    titulo = titulo.trim(),
                    actividad = actividad.trim(),
                    nivelExigido = nivelExigido,
                    vacantes = vacantes,
                    ubicacion = ubicacion.trim(),
                    fechaEvento = fechaEvento.trim(),
                    duracion = duracion
                )
                val res = repository.modificarEvento(eventoId, editado)
                if (res.isSuccessful) {
                    _eventoSeleccionado.value = res.body()
                    _mensajeExito.value = "Evento actualizado y aviso enviado"
                    cargarEventosFiltrados()
                    cargarMisActividades()
                    onExito()
                } else {
                    _mensajeError.value = extraerError(res.errorBody()?.string(), "No se pudo modificar el evento")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    /**
     * Cancela un evento organizado por el usuario actual (RN 3 / RN 4).
     */
    fun cancelarEvento(eventoId: Long) {
        viewModelScope.launch {
            _cargando.value = true
            limpiarMensajes()
            try {
                val res = repository.cancelarEvento(eventoId)
                if (res.isSuccessful) {
                    _eventoSeleccionado.value = res.body()
                    _mensajeExito.value = "Evento cancelado"
                    cargarEventosFiltrados()
                    cargarMisActividades()
                } else {
                    _mensajeError.value = extraerError(res.errorBody()?.string(), "No se pudo cancelar el evento")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    /**
     * Refresca la lista de inscritos/solicitudes y los comentarios del evento abierto (CU 03 / CU 06).
     */
    fun cargarDetalleEvento(eventoId: Long) {
        viewModelScope.launch {
            try {
                val resPart = repository.obtenerParticipantesEvento(eventoId)
                if (resPart.isSuccessful && resPart.body() != null) {
                    _participantesEvento.value = resPart.body()!!
                }
                val resCom = repository.obtenerComentarios(eventoId)
                if (resCom.isSuccessful && resCom.body() != null) {
                    _comentariosEvento.value = resCom.body()!!
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error al cargar detalles: ${e.localizedMessage}"
            }
        }
    }

    /**
     * Envía una solicitud de inscripción que queda pendiente de aprobación por el organizador (RF 5 / RN 9).
     */
    fun inscribirseEvento(eventoId: Long) {
        viewModelScope.launch {
            _cargando.value = true
            limpiarMensajes()
            try {
                val res = repository.inscribirseEvento(eventoId)
                if (res.isSuccessful) {
                    _mensajeExito.value = "Solicitud enviada. Pendiente de aprobación por el organizador"
                    cargarDetalleEvento(eventoId)
                    cargarMisActividades()
                } else {
                    _mensajeError.value = extraerError(res.errorBody()?.string(), "No se pudo solicitar la inscripción")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    /**
     * Aprueba una solicitud pendiente y descuenta una vacante en pantalla (RN 1 / RN 9).
     */
    fun aceptarSolicitud(reservaId: Long, eventoId: Long) {
        viewModelScope.launch {
            _cargando.value = true
            limpiarMensajes()
            try {
                val res = repository.aceptarSolicitudReserva(reservaId)
                if (res.isSuccessful) {
                    _mensajeExito.value = "Participante aceptado en el evento"
                    val actual = _eventoSeleccionado.value
                    if (actual != null && actual.vacantes != null) {
                        _eventoSeleccionado.value = actual.copy(vacantes = (actual.vacantes - 1).coerceAtLeast(0))
                    }
                    cargarDetalleEvento(eventoId)
                    cargarEventosFiltrados()
                    cargarMisActividades()
                } else {
                    _mensajeError.value = extraerError(res.errorBody()?.string(), "No se pudo aceptar la solicitud")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    /**
     * Rechaza una solicitud pendiente sin modificar las vacantes del evento (RN 9).
     */
    fun rechazarSolicitud(reservaId: Long, eventoId: Long) {
        viewModelScope.launch {
            _cargando.value = true
            limpiarMensajes()
            try {
                val res = repository.rechazarSolicitudReserva(reservaId)
                if (res.isSuccessful) {
                    _mensajeExito.value = "Solicitud rechazada"
                    cargarDetalleEvento(eventoId)
                } else {
                    _mensajeError.value = extraerError(res.errorBody()?.string(), "No se pudo rechazar la solicitud")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    /**
     * Cancela una reserva confirmada (si cumple el margen de 2 horas) o retira una solicitud pendiente (RN 4).
     */
    fun cancelarReserva(eventoId: Long, estabaActiva: Boolean) {
        viewModelScope.launch {
            _cargando.value = true
            limpiarMensajes()
            try {
                val res = repository.cancelarReserva(eventoId)
                if (res.isSuccessful) {
                    _mensajeExito.value = if (estabaActiva) "Reserva cancelada" else "Solicitud cancelada"
                    if (estabaActiva) {
                        val actual = _eventoSeleccionado.value
                        if (actual != null && actual.vacantes != null) {
                            _eventoSeleccionado.value = actual.copy(vacantes = actual.vacantes + 1)
                        }
                    }
                    cargarDetalleEvento(eventoId)
                    cargarEventosFiltrados()
                    cargarMisActividades()
                } else {
                    _mensajeError.value = extraerError(res.errorBody()?.string(), "No se pudo cancelar la reserva")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    /**
     * Publica un mensaje en el tablón del evento y lo añade al estado local (RF 7 / CU 06).
     */
    fun publicarComentario(eventoId: Long, texto: String) {
        if (texto.isBlank()) return
        viewModelScope.launch {
            limpiarMensajes()
            try {
                val res = repository.publicarComentario(eventoId, texto.trim())
                if (res.isSuccessful) {
                    res.body()?.let { nuevo ->
                        _comentariosEvento.value = _comentariosEvento.value + nuevo
                    }
                    cargarDetalleEvento(eventoId)
                } else {
                    _mensajeError.value = extraerError(res.errorBody()?.string(), "No puedes comentar en este evento")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error al enviar comentario: ${e.localizedMessage}"
            }
        }
    }

    /**
     * Envía una puntuación post-evento y, si procede, registra una denuncia formal (RF 8 / RF 11 / CU 07).
     */
    fun emitirValoracion(
        evaluadoId: Long,
        eventoId: Long,
        puntuacion: Int,
        nota: String,
        esDenuncia: Boolean
    ) {
        viewModelScope.launch {
            _cargando.value = true
            limpiarMensajes()
            try {
                val req = Valoracion(
                    evaluadoId = evaluadoId,
                    eventoId = eventoId,
                    puntuacion = puntuacion,
                    nota = nota.trim(),
                    esDenuncia = esDenuncia
                )
                val res = repository.emitirValoracion(req)
                if (res.isSuccessful) {
                    _mensajeExito.value = if (esDenuncia) "Valoración y denuncia registradas" else "Valoración enviada"
                } else {
                    _mensajeError.value = extraerError(res.errorBody()?.string(), "No se pudo registrar la valoración")
                }
            } catch (e: Exception) {
                _mensajeError.value = "Error de red: ${e.localizedMessage}"
            } finally {
                _cargando.value = false
            }
        }
    }

    private fun extraerError(errorJson: String?, defecto: String): String {
        return try {
            if (errorJson != null) JSONObject(errorJson).optString("error", defecto) else defecto
        } catch (e: Exception) {
            defecto
        }
    }
}