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
public class ServicioEvento {

    @Autowired
    private RepositorioEvento repositorioEvento;

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @Autowired
    private RepositorioReserva repositorioReserva;

    // --- 1. MÉTODOS CRUD BÁSICOS ---

    public List<Evento> listarEventos() {
        return repositorioEvento.findAll();
    }

    public Optional<Evento> buscarPorId(Long id) {
        return repositorioEvento.findById(id);
    }

    public Evento guardarEvento(Evento evento) {
        return repositorioEvento.save(evento);
    }

    public void eliminarEvento(Long id) {
        repositorioEvento.deleteById(id);
    }

    // --- 2. BÚSQUEDAS AVANZADAS ---

    public List<Evento> buscarPorEstado(String estado) {
        return repositorioEvento.findByEstado(estado);
    }

    public List<Evento> buscarPorActividad(String actividad) {
        return repositorioEvento.findByActividad(actividad);
    }

    public List<Evento> buscarPorUbicacion(String ubicacion) {
        return repositorioEvento.findByUbicacionContainingIgnoreCase(ubicacion);
    }

    public List<Evento> buscarPorNivelExigido(String nivelExigido) {
        return repositorioEvento.findByNivelExigido(nivelExigido);
    }

    public List<Evento> buscarPorOrganizador(Long organizadorId) {
        return repositorioEvento.findByOrganizadorId(organizadorId);
    }

    public List<Evento> buscarProximosEventos(LocalDateTime fechaActual) {
        return repositorioEvento.findByFechaEventoAfter(fechaActual);
    }

    // --- 3. LÓGICA DE NEGOCIO Y ENDPOINTS AUTENTICADOS ---

    public List<Evento> filtrarEventosDisponibles(String actividad, String ubicacion, String nivel, boolean soloConPlazas) {
        List<Evento> activos = repositorioEvento.findByEstadoAndFechaEventoAfterOrderByFechaEventoAsc("ACTIVO", LocalDateTime.now());

        return activos.stream()
                .filter(e -> actividad == null || actividad.isBlank() ||
                        (e.getActividad() != null && e.getActividad().toLowerCase().contains(actividad.trim().toLowerCase())))
                .filter(e -> ubicacion == null || ubicacion.isBlank() ||
                        (e.getUbicacion() != null && e.getUbicacion().toLowerCase().contains(ubicacion.trim().toLowerCase())))
                .filter(e -> nivel == null || nivel.isBlank() || "Todos".equalsIgnoreCase(nivel) ||
                        (e.getNivelExigido() != null && e.getNivelExigido().equalsIgnoreCase(nivel.trim())))
                .filter(e -> !soloConPlazas || (e.getVacantes() != null && e.getVacantes() > 0))
                .toList();
    }

    public Evento crearEventoAutenticado(String correoOrganizador, Evento evento) {
        Usuario organizador = repositorioUsuario.findByCorreo(correoOrganizador)
                .orElseThrow(() -> new RuntimeException("Usuario organizador no encontrado"));

        if (!"ACTIVA".equalsIgnoreCase(organizador.getEstadoCuenta())) {
            throw new RuntimeException("Tu cuenta se encuentra en revisión o bloqueada y no puede crear eventos");
        }

        if (evento.getFechaEvento() == null || !evento.getFechaEvento().isAfter(LocalDateTime.now())) {
            throw new RuntimeException("La fecha del evento debe ser posterior al momento actual");
        }
        if (evento.getVacantes() == null || evento.getVacantes() <= 0) {
            throw new RuntimeException("El evento debe tener al menos 1 plaza disponible");
        }

        evento.setOrganizador(organizador);
        evento.setEstado("ACTIVO");
        evento.setAvisoCambio(null);
        return repositorioEvento.save(evento);
    }

    @Transactional
    public Evento modificarEventoAutenticado(Long eventoId, String correoUsuario, Evento datosActualizados) {
        Evento evento = repositorioEvento.findById(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        if (!evento.getOrganizador().getCorreo().equalsIgnoreCase(correoUsuario)) {
            throw new RuntimeException("No tienes permisos para modificar este evento");
        }

        if (datosActualizados.getTitulo() != null) evento.setTitulo(datosActualizados.getTitulo());
        if (datosActualizados.getActividad() != null) evento.setActividad(datosActualizados.getActividad());
        if (datosActualizados.getNivelExigido() != null) evento.setNivelExigido(datosActualizados.getNivelExigido());
        if (datosActualizados.getVacantes() != null) evento.setVacantes(datosActualizados.getVacantes());
        if (datosActualizados.getUbicacion() != null) evento.setUbicacion(datosActualizados.getUbicacion());
        if (datosActualizados.getFechaEvento() != null) evento.setFechaEvento(datosActualizados.getFechaEvento());
        if (datosActualizados.getDuracion() != null) evento.setDuracion(datosActualizados.getDuracion());

        evento.setAvisoCambio("El organizador ha modificado los detalles de este evento.");
        return repositorioEvento.save(evento);
    }

    @Transactional
    public Evento cancelarEventoAutenticado(Long eventoId, String correoUsuario) {
        Evento evento = repositorioEvento.findById(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        if (!evento.getOrganizador().getCorreo().equalsIgnoreCase(correoUsuario)) {
            throw new RuntimeException("No tienes permisos para cancelar este evento");
        }

        evento.setEstado("CANCELADO");
        evento.setAvisoCambio("El evento ha sido cancelado por el organizador.");

        List<Reserva> reservas = repositorioReserva.findByEventoId(eventoId);
        for (Reserva r : reservas) {
            if ("ACTIVA".equalsIgnoreCase(r.getEstado()) || "PENDIENTE".equalsIgnoreCase(r.getEstado())) {
                r.setEstado("CANCELADA");
                repositorioReserva.save(r);
            }
        }

        return repositorioEvento.save(evento);
    }
}