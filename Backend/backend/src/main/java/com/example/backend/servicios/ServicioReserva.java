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
import java.util.List;
import java.util.Optional;

@Service
public class ServicioReserva {

    @Autowired
    private RepositorioReserva repositorioReserva;

    @Autowired
    private RepositorioEvento repositorioEvento;

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    // --- 1. MÉTODOS CRUD BÁSICOS ---

    public List<Reserva> listarReservas() {
        return repositorioReserva.findAll();
    }

    public Optional<Reserva> buscarPorId(Long id) {
        return repositorioReserva.findById(id);
    }

    public Reserva guardarReserva(Reserva reserva) {
        return repositorioReserva.save(reserva);
    }

    public void eliminarReserva(Long id) {
        repositorioReserva.deleteById(id);
    }

    // --- 2. BÚSQUEDAS AVANZADAS ---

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

    // --- 3. SOLICITUD DE INSCRIPCIÓN, APROBACIÓN POR ORGANIZADOR Y CANCELACIÓN ---

    @Transactional
    public Reserva inscribirseAEvento(Long eventoId, String correoUsuario) {
        Usuario usuario = repositorioUsuario.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if ("BLOQUEADA".equalsIgnoreCase(usuario.getEstadoCuenta()) ||
                "EN_REVISION".equalsIgnoreCase(usuario.getEstadoCuenta())) {
            throw new RuntimeException("Tu cuenta está restringida y no puede solicitar reservas");
        }

        Evento evento = repositorioEvento.findByIdConBloqueo(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        if (evento.getOrganizador() != null && evento.getOrganizador().getId().equals(usuario.getId())) {
            throw new RuntimeException("Eres el organizador de este evento");
        }

        // RN 5: Comprobar que el evento está activo y no ha empezado
        if (!"ACTIVO".equalsIgnoreCase(evento.getEstado()) ||
                evento.getFechaEvento() == null ||
                !evento.getFechaEvento().isAfter(LocalDateTime.now())) {
            throw new RuntimeException("Este evento ya ha comenzado, ha finalizado o no está disponible");
        }

        // RN 1: Comprobar que quedan plazas libres antes de admitir solicitud
        if (evento.getVacantes() == null || evento.getVacantes() <= 0) {
            throw new RuntimeException("No quedan plazas disponibles en este evento");
        }

        // Evitar solicitud o inscripción duplicada en el mismo evento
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

        // RN 2: Comprobar colisión horaria con otras reservas activas o pendientes del usuario
        LocalDateTime inicioNuevo = evento.getFechaEvento();
        LocalDateTime finNuevo = inicioNuevo.plusMinutes(evento.getDuracion() != null ? evento.getDuracion() : 60);

        List<Reserva> misReservas = repositorioReserva.findByUsuarioId(usuario.getId());
        for (Reserva r : misReservas) {
            boolean ocupaHorario = "ACTIVA".equalsIgnoreCase(r.getEstado()) || "PENDIENTE".equalsIgnoreCase(r.getEstado());
            if (ocupaHorario && !r.getEvento().getId().equals(eventoId)) {
                LocalDateTime inicioExistente = r.getEvento().getFechaEvento();
                int duracionExistente = r.getEvento().getDuracion() != null ? r.getEvento().getDuracion() : 60;
                LocalDateTime finExistente = inicioExistente.plusMinutes(duracionExistente);

                boolean haySolapamiento = inicioNuevo.isBefore(finExistente) && finNuevo.isAfter(inicioExistente);
                if (haySolapamiento) {
                    throw new RuntimeException("Colisión horaria: ya tienes otro evento reservado o solicitado en esa franja horaria");
                }
            }
        }

        // La solicitud queda en PENDIENTE hasta que el organizador la acepte (no descuenta plaza aún)
        Reserva reserva = reservaPrevia.orElse(new Reserva());
        reserva.setUsuario(usuario);
        reserva.setEvento(evento);
        reserva.setEstado("PENDIENTE");
        reserva.setFechaReserva(LocalDateTime.now());

        return repositorioReserva.save(reserva);
    }

    @Transactional
    public Reserva aceptarSolicitud(Long reservaId, String correoOrganizador) {
        Reserva reserva = repositorioReserva.findById(reservaId)
                .orElseThrow(() -> new RuntimeException("Solicitud de reserva no encontrada"));

        Evento evento = repositorioEvento.findByIdConBloqueo(reserva.getEvento().getId())
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        // Verificar en el servidor que quien acepta es el organizador real
        if (evento.getOrganizador() == null ||
                !evento.getOrganizador().getCorreo().equalsIgnoreCase(correoOrganizador)) {
            throw new RuntimeException("Solo el organizador del evento puede aceptar solicitudes");
        }

        if (!"PENDIENTE".equalsIgnoreCase(reserva.getEstado())) {
            throw new RuntimeException("Esta solicitud ya ha sido gestionada anteriormente");
        }

        if (!"ACTIVO".equalsIgnoreCase(evento.getEstado()) ||
                evento.getFechaEvento() == null ||
                !evento.getFechaEvento().isAfter(LocalDateTime.now())) {
            throw new RuntimeException("No se pueden aceptar solicitudes en un evento iniciado o cancelado");
        }

        // RN 1: Bloqueo pesimista para garantizar que nunca se supere el aforo máximo
        if (evento.getVacantes() == null || evento.getVacantes() <= 0) {
            throw new RuntimeException("No quedan plazas disponibles para aceptar más participantes");
        }

        evento.setVacantes(evento.getVacantes() - 1);
        repositorioEvento.save(evento);

        reserva.setEstado("ACTIVA");
        return repositorioReserva.save(reserva);
    }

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

    @Transactional
    public Reserva cancelarInscripcion(Long eventoId, String correoUsuario) {
        Usuario usuario = repositorioUsuario.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        Evento evento = repositorioEvento.findByIdConBloqueo(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        Reserva reserva = repositorioReserva.findByUsuarioIdAndEventoId(usuario.getId(), eventoId)
                .orElseThrow(() -> new RuntimeException("No tienes ninguna reserva en este evento"));

        String estadoActual = reserva.getEstado();
        if (!"ACTIVA".equalsIgnoreCase(estadoActual) && !"PENDIENTE".equalsIgnoreCase(estadoActual)) {
            throw new RuntimeException("La reserva ya estaba cancelada o rechazada");
        }

        // Bloquear cancelación si el evento ya ha comenzado o finalizado
        if (evento.getFechaEvento() == null || !evento.getFechaEvento().isAfter(LocalDateTime.now())) {
            throw new RuntimeException("No puedes cancelar la reserva de un evento que ya ha comenzado o finalizado");
        }

        // Si ya estaba ACTIVA, aplicamos RN 4 (límite 2 horas) y devolvemos la plaza
        if ("ACTIVA".equalsIgnoreCase(estadoActual)) {
            if (LocalDateTime.now().plusHours(2).isAfter(evento.getFechaEvento())) {
                throw new RuntimeException("No puedes cancelar tu inscripción cuando faltan menos de 2 horas para el evento");
            }
            evento.setVacantes(evento.getVacantes() + 1);
            repositorioEvento.save(evento);
        }

        reserva.setEstado("CANCELADA");
        return repositorioReserva.save(reserva);
    }
}