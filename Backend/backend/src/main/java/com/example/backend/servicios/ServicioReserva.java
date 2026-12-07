package com.example.backend.servicios;

import com.example.backend.entidades.Evento;
import com.example.backend.entidades.Reserva;
import com.example.backend.entidades.Usuario;
import com.example.backend.repositorios.RepositorioEvento;
import com.example.backend.repositorios.RepositorioReserva;
import com.example.backend.repositorios.RepositorioUsuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

/**
 * Servicio que gestiona el ciclo completo de reservas: solicitud de plaza,
 * aprobación o rechazo por parte del organizador y cancelación con margen horario.
 *
 * @see "RF5 Gestión de Reservas"
 * @see "RN1 Control de Aforo"
 * @see "RN2 Colisión Horaria"
 * @see "RN4 Límite de Cancelación"
 * @see "RN9 Admisión por el Organizador"
 */
@Service
public class ServicioReserva {

    private static final ZoneId ZONA_HORARIA = ZoneId.of("Europe/Madrid");

    @Autowired
    private RepositorioReserva repositorioReserva;

    @Autowired
    private RepositorioEvento repositorioEvento;

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    private LocalDateTime ahoraMadrid() {
        return LocalDateTime.now(ZONA_HORARIA);
    }

    // --- 1. BÚSQUEDAS ---

    public List<Reserva> buscarPorUsuario(Long usuarioId) {
        return repositorioReserva.findByUsuarioId(usuarioId);
    }

    public List<Reserva> buscarPorEvento(Long eventoId) {
        return repositorioReserva.findByEventoId(eventoId);
    }

    public Optional<Reserva> buscarPorUsuarioYEvento(Long usuarioId, Long eventoId) {
        return repositorioReserva.findByUsuarioIdAndEventoId(usuarioId, eventoId);
    }

    public List<Reserva> buscarPorEstado(String estado) {
        return repositorioReserva.findByEstado(estado);
    }

    // --- 2. SOLICITUD, APROBACIÓN Y CANCELACIÓN ---

    /**
     * Registra una solicitud de inscripción en estado {@code PENDIENTE} sin descontar
     * aún vacantes del evento, comprobando previamente estado de cuenta, aforo y solapamientos.
     *
     * @param eventoId      identificador del evento solicitado
     * @param correoUsuario correo del deportista autenticado
     * @return reserva guardada en estado PENDIENTE
     */
    @Transactional
    public Reserva inscribirseAEvento(Long eventoId, String correoUsuario) {
        Usuario usuario = repositorioUsuario.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if ("BLOQUEADA".equalsIgnoreCase(usuario.getEstadoCuenta()) ||
                "EN_REVISION".equalsIgnoreCase(usuario.getEstadoCuenta())) {
            throw new RuntimeException("Tu cuenta está restringida y no puede solicitar reservas");
        }

        Evento evento = repositorioEvento.findById(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        if (evento.getOrganizador() != null && evento.getOrganizador().getId().equals(usuario.getId())) {
            throw new RuntimeException("Eres el organizador de este evento");
        }

        LocalDateTime ahora = ahoraMadrid();

        // RN 5: El evento debe seguir activo y no haber comenzado todavía
        if (!"ACTIVO".equalsIgnoreCase(evento.getEstado()) ||
                evento.getFechaEvento() == null ||
                !evento.getFechaEvento().isAfter(ahora)) {
            throw new RuntimeException("Este evento ya ha comenzado, ha finalizado o no está disponible");
        }

        // RN 1: Deben quedar plazas libres antes de admitir solicitudes
        if (evento.getVacantes() == null || evento.getVacantes() <= 0) {
            throw new RuntimeException("No quedan plazas disponibles en este evento");
        }

        // Evitar duplicados si ya está aceptado o esperando respuesta
        Optional<Reserva> reservaPrevia = repositorioReserva.findByUsuarioIdAndEventoId(usuario.getId(), eventoId);
        if (reservaPrevia.isPresent()) {
            String estadoActual = reservaPrevia.get().getEstado();
            if ("ACTIVA".equalsIgnoreCase(estadoActual)) {
                throw new RuntimeException("Ya estás inscrito y aceptado en este evento");
            }
            if ("PENDIENTE".equalsIgnoreCase(estadoActual)) {
                throw new RuntimeException("Ya tienes una solicitud pendiente de aprobación por el organizador");
            }
        }

        // RN 2: Comprobar cruce horario con otras reservas activas o pendientes
        LocalDateTime inicioNuevo = evento.getFechaEvento();
        LocalDateTime finNuevo = inicioNuevo.plusMinutes(evento.getDuracion() != null ? evento.getDuracion() : 60);

        List<Reserva> misReservas = repositorioReserva.findByUsuarioId(usuario.getId());
        for (Reserva r : misReservas) {
            boolean ocupaHorario = "ACTIVA".equalsIgnoreCase(r.getEstado()) || "PENDIENTE".equalsIgnoreCase(r.getEstado());
            if (ocupaHorario && r.getEvento() != null && !r.getEvento().getId().equals(eventoId)
                    && "ACTIVO".equalsIgnoreCase(r.getEvento().getEstado())) {
                LocalDateTime inicioExistente = r.getEvento().getFechaEvento();
                int duracionExistente = r.getEvento().getDuracion() != null ? r.getEvento().getDuracion() : 60;
                LocalDateTime finExistente = inicioExistente.plusMinutes(duracionExistente);

                if (inicioNuevo.isBefore(finExistente) && finNuevo.isAfter(inicioExistente)) {
                    throw new RuntimeException("Colisión horaria: ya tienes otro evento reservado o solicitado en esa franja horaria");
                }
            }
        }

        // Comprobar también cruce horario con eventos que el propio usuario organiza
        List<Evento> misOrganizados = repositorioEvento.findByOrganizadorId(usuario.getId());
        for (Evento orgEv : misOrganizados) {
            if ("ACTIVO".equalsIgnoreCase(orgEv.getEstado()) && orgEv.getFechaEvento() != null) {
                LocalDateTime inicioOrg = orgEv.getFechaEvento();
                int durOrg = orgEv.getDuracion() != null ? orgEv.getDuracion() : 60;
                LocalDateTime finOrg = inicioOrg.plusMinutes(durOrg);
                if (inicioNuevo.isBefore(finOrg) && finNuevo.isAfter(inicioOrg)) {
                    throw new RuntimeException("Colisión horaria: ya organizas un evento en esa misma franja horaria");
                }
            }
        }

        Reserva reserva = reservaPrevia.orElse(new Reserva());
        reserva.setUsuario(usuario);
        reserva.setEvento(evento);
        reserva.setEstado("PENDIENTE");
        reserva.setFechaReserva(ahora);

        return repositorioReserva.save(reserva);
    }

    /**
     * Aprueba una solicitud pendiente y descuenta atómicamente una plaza del evento (RN 1 / RN 9).
     *
     * @param reservaId         identificador de la solicitud
     * @param correoOrganizador correo del organizador autenticado
     * @return reserva actualizada en estado ACTIVA
     */
    @Transactional
    public Reserva aceptarSolicitud(Long reservaId, String correoOrganizador) {
        Reserva reserva = repositorioReserva.findById(reservaId)
                .orElseThrow(() -> new RuntimeException("Solicitud de reserva no encontrada"));

        Evento evento = repositorioEvento.findById(reserva.getEvento().getId())
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        if (evento.getOrganizador() == null ||
                !evento.getOrganizador().getCorreo().equalsIgnoreCase(correoOrganizador)) {
            throw new RuntimeException("Solo el organizador del evento puede aceptar solicitudes");
        }

        if (!"PENDIENTE".equalsIgnoreCase(reserva.getEstado())) {
            throw new RuntimeException("Esta solicitud ya ha sido gestionada anteriormente");
        }

        if (!"ACTIVO".equalsIgnoreCase(evento.getEstado()) ||
                evento.getFechaEvento() == null ||
                !evento.getFechaEvento().isAfter(ahoraMadrid())) {
            throw new RuntimeException("No se pueden aceptar solicitudes en un evento iniciado o cancelado");
        }

        int filasActualizadas = repositorioEvento.decrementarVacante(evento.getId());
        if (filasActualizadas == 0) {
            throw new RuntimeException("No quedan plazas disponibles para aceptar más participantes");
        }

        reserva.setEstado("ACTIVA");
        return repositorioReserva.save(reserva);
    }

    /**
     * Rechaza una solicitud pendiente sin alterar las plazas libres del evento (RN 9).
     *
     * @param reservaId         identificador de la solicitud
     * @param correoOrganizador correo del organizador autenticado
     * @return reserva marcada como RECHAZADA
     */
    @Transactional
    public Reserva rechazarSolicitud(Long reservaId, String correoOrganizador) {
        Reserva reserva = repositorioReserva.findById(reservaId)
                .orElseThrow(() -> new RuntimeException("Solicitud de reserva no encontrada"));

        Evento evento = reserva.getEvento();
        if (evento == null || evento.getOrganizador() == null ||
                !evento.getOrganizador().getCorreo().equalsIgnoreCase(correoOrganizador)) {
            throw new RuntimeException("Solo el organizador del evento puede rechazar solicitudes");
        }

        if (!"PENDIENTE".equalsIgnoreCase(reserva.getEstado())) {
            throw new RuntimeException("Solo se pueden rechazar solicitudes en estado pendiente");
        }

        reserva.setEstado("RECHAZADA");
        return repositorioReserva.save(reserva);
    }

    /**
     * Cancela una inscripción activa o retira una solicitud pendiente.
     * Si la plaza ya estaba confirmada ({@code ACTIVA}), exige al menos 2 horas de antelación (RN 4).
     *
     * @param eventoId      identificador del evento
     * @param correoUsuario correo del participante autenticado
     * @return reserva actualizada en estado CANCELADA
     */
    @Transactional
    public Reserva cancelarInscripcion(Long eventoId, String correoUsuario) {
        Usuario usuario = repositorioUsuario.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        Evento evento = repositorioEvento.findById(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        Reserva reserva = repositorioReserva.findByUsuarioIdAndEventoId(usuario.getId(), eventoId)
                .orElseThrow(() -> new RuntimeException("No tienes ninguna reserva en este evento"));

        String estadoActual = reserva.getEstado();
        if (!"ACTIVA".equalsIgnoreCase(estadoActual) && !"PENDIENTE".equalsIgnoreCase(estadoActual)) {
            throw new RuntimeException("La reserva ya estaba cancelada o rechazada");
        }

        LocalDateTime ahora = ahoraMadrid();
        if (evento.getFechaEvento() == null || !evento.getFechaEvento().isAfter(ahora)) {
            throw new RuntimeException("No puedes cancelar la reserva de un evento que ya ha comenzado o finalizado");
        }

        if ("ACTIVA".equalsIgnoreCase(estadoActual)) {
            if (ahora.plusHours(2).isAfter(evento.getFechaEvento())) {
                throw new RuntimeException("No puedes cancelar tu inscripción cuando faltan menos de 2 horas para el evento");
            }
            repositorioEvento.incrementarVacante(evento.getId());
        }

        reserva.setEstado("CANCELADA");
        return repositorioReserva.save(reserva);
    }
}