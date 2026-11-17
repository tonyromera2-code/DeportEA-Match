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

    // --- 3. LÓGICA DE NEGOCIO Y ENDPOINTS AUTENTICADOS (CU 03, CU 04, RF 3, RF 4, RN 3, RN 4, RN 5, RN 8) ---

    public List<Evento> filtrarEventosDisponibles(String actividad, String ubicacion, String nivel, boolean soloConPlazas) {
        String actFiltro = (actividad != null && !actividad.isBlank()) ? actividad : null;
        String ubiFiltro = (ubicacion != null && !ubicacion.isBlank()) ? ubicacion : null;
        String nivFiltro = (nivel != null && !nivel.isBlank() && !"Todos".equalsIgnoreCase(nivel)) ? nivel : null;

        // RN 5: Oculta eventos cuya fecha/hora ya ha pasado
        return repositorioEvento.buscarEventosFiltrados(LocalDateTime.now(), actFiltro, ubiFiltro, nivFiltro, soloConPlazas);
    }

    public Evento crearEventoAutenticado(String correoOrganizador, Evento evento) {
        Usuario organizador = repositorioUsuario.findByCorreo(correoOrganizador)
                .orElseThrow(() -> new RuntimeException("Usuario organizador no encontrado"));

        // RN 8: Si la cuenta está en revisión o bloqueada no puede crear nuevos eventos
        if (!"ACTIVA".equalsIgnoreCase(organizador.getEstadoCuenta())) {
            throw new RuntimeException("Tu cuenta se encuentra en revisión o bloqueada y no puede crear eventos");
        }

        // CU 04: Validar campos obligatorios y fecha futura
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

        // RN 3 y Feedback: Verificar en el servidor que quien modifica es el organizador real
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

        // RF 10 / CU 08: Registrar aviso para los participantes inscritos
        evento.setAvisoCambio("El organizador ha modificado los detalles de este evento.");
        return repositorioEvento.save(evento);
    }

    @Transactional
    public Evento cancelarEventoAutenticado(Long eventoId, String correoUsuario) {
        Evento evento = repositorioEvento.findById(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        // RN 3 y Feedback: Verificar en el servidor que es el organizador
        if (!evento.getOrganizador().getCorreo().equalsIgnoreCase(correoUsuario)) {
            throw new RuntimeException("No tienes permisos para cancelar este evento");
        }

        // RN 4 (excepción organizador) y RN 7: Cancelar evento, avisar y liberar reservas activas
        evento.setEstado("CANCELADO");
        evento.setAvisoCambio("El evento ha sido cancelado por el organizador.");

        List<Reserva> reservas = repositorioReserva.findByEventoId(eventoId);
        for (Reserva r : reservas) {
            if ("ACTIVA".equalsIgnoreCase(r.getEstado())) {
                r.setEstado("CANCELADA");
                repositorioReserva.save(r);
            }
        }

        return repositorioEvento.save(evento);
    }
}