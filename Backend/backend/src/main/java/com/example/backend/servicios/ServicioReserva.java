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

    // --- 3. LÓGICA DE INSCRIPCIÓN Y CANCELACIÓN CON REGLAS DE NEGOCIO (CU 03, RN 1, RN 2, RN 4, RN 5) ---

    @Transactional
    public Reserva inscribirseAEvento(Long eventoId, String correoUsuario) {
        Usuario usuario = repositorioUsuario.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if ("BLOQUEADA".equalsIgnoreCase(usuario.getEstadoCuenta())) {
            throw new RuntimeException("Tu cuenta está bloqueada y no puede realizar reservas");
        }

        // RN 1 y Feedback: Bloqueo pesimista en BD para evitar que dos usuarios ocupen la última plaza a la vez
        Evento evento = repositorioEvento.findByIdConBloqueo(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        // RN 5: Comprobar que el evento está activo y no ha empezado
        if (!"ACTIVO".equalsIgnoreCase(evento.getEstado()) || !evento.getFechaEvento().isAfter(LocalDateTime.now())) {
            throw new RuntimeException("Este evento ya ha comenzado o no está disponible");
        }

        // RN 1: Comprobar aforo disponible
        if (evento.getVacantes() == null || evento.getVacantes() <= 0) {
            throw new RuntimeException("No quedan plazas disponibles en este evento");
        }

        // Evitar inscripción duplicada en el mismo evento
        Optional<Reserva> reservaPrevia = repositorioReserva.findByUsuarioIdAndEventoId(usuario.getId(), eventoId);
        if (reservaPrevia.isPresent() && "ACTIVA".equalsIgnoreCase(reservaPrevia.get().getEstado())) {
            throw new RuntimeException("Ya estás inscrito en este evento");
        }

        // RN 2: Comprobar colisión horaria con otras reservas activas del usuario
        LocalDateTime inicioNuevo = evento.getFechaEvento();
        LocalDateTime finNuevo = inicioNuevo.plusMinutes(evento.getDuracion() != null ? evento.getDuracion() : 60);

        List<Reserva> misReservas = repositorioReserva.findByUsuarioId(usuario.getId());
        for (Reserva r : misReservas) {
            if ("ACTIVA".equalsIgnoreCase(r.getEstado()) && !r.getEvento().getId().equals(eventoId)) {
                LocalDateTime inicioExistente = r.getEvento().getFechaEvento();
                int duracionExistente = r.getEvento().getDuracion() != null ? r.getEvento().getDuracion() : 60;
                LocalDateTime finExistente = inicioExistente.plusMinutes(duracionExistente);

                boolean haySolapamiento = inicioNuevo.isBefore(finExistente) && finNuevo.isAfter(inicioExistente);
                if (haySolapamiento) {
                    throw new RuntimeException("Colisión horaria: ya tienes otro evento reservado en esa franja horaria");
                }
            }
        }

        // Descontar 1 plaza vacante
        evento.setVacantes(evento.getVacantes() - 1);
        repositorioEvento.save(evento);

        // Si había una reserva previa cancelada, la reactivamos para respetar la restricción UNIQUE(id_usuario, id_evento)
        Reserva reserva = reservaPrevia.orElse(new Reserva());
        reserva.setUsuario(usuario);
        reserva.setEvento(evento);
        reserva.setEstado("ACTIVA");
        reserva.setFechaReserva(LocalDateTime.now());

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

        if (!"ACTIVA".equalsIgnoreCase(reserva.getEstado())) {
            throw new RuntimeException("La reserva ya estaba cancelada");
        }

        // RN 4: El participante no puede cancelar si faltan menos de 2 horas para el inicio
        if (LocalDateTime.now().plusHours(2).isAfter(evento.getFechaEvento())) {
            throw new RuntimeException("No puedes cancelar tu inscripción cuando faltan menos de 2 horas para el evento");
        }

        reserva.setEstado("CANCELADA");
        evento.setVacantes(evento.getVacantes() + 1);
        repositorioEvento.save(evento);

        return repositorioReserva.save(reserva);
    }
}