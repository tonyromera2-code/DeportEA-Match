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
 * Servicio que implementa la lógica de negocio para la creación, filtrado,
 * modificación, cancelación y cierre automático de eventos socio-deportivos.
 *
 * @see "RF3 Creación de Eventos"
 * @see "RF4 Búsqueda y Matchmaking"
 * @see "RN2 Colisión Horaria"
 * @see "RN3 Privilegios de Modificación"
 * @see "RN5 Filtro temporal"
 * @see "RNF8 Consistencia Horaria"
 */
@Service
public class ServicioEvento {

    public static final ZoneId ZONA_HORARIA = ZoneId.of("Europe/Madrid");

    @Autowired
    private RepositorioEvento repositorioEvento;

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @Autowired
    private RepositorioReserva repositorioReserva;

    /**
     * Obtiene la fecha y hora actual en la zona horaria oficial de España.
     *
     * @return {@link LocalDateTime} en Europe/Madrid
     */
    public static LocalDateTime ahoraMadrid() {
        return LocalDateTime.now(ZONA_HORARIA);
    }

    // --- 1. CONSULTAS Y MANTENIMIENTO DE ESTADOS ---

    @Transactional
    public List<Evento> listarEventos() {
        List<Evento> todos = repositorioEvento.findAll();
        actualizarEstadosFinalizados(todos);
        return todos;
    }

    @Transactional
    public Optional<Evento> buscarPorId(Long id) {
        Optional<Evento> opt = repositorioEvento.findById(id);
        opt.ifPresent(ev -> actualizarEstadosFinalizados(List.of(ev)));
        return opt;
    }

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

    @Transactional
    public List<Evento> buscarPorOrganizador(Long organizadorId) {
        List<Evento> lista = repositorioEvento.findByOrganizadorIdOrderByFechaEventoDesc(organizadorId);
        actualizarEstadosFinalizados(lista);
        return lista;
    }

    public List<Evento> buscarProximosEventos(LocalDateTime fechaActual) {
        return repositorioEvento.findByFechaEventoAfter(fechaActual);
    }

    // --- 2. LÓGICA DE NEGOCIO Y OPERACIONES AUTENTICADAS ---

    /**
     * Filtra eventos activos futuros aplicando los criterios seleccionados por el usuario (RF 4 / RN 5).
     *
     * @param actividad     filtro opcional por nombre de actividad
     * @param ubicacion     filtro opcional por localidad o zona
     * @param nivel         filtro opcional por nivel exigido
     * @param soloConPlazas si es {@code true}, descarta eventos con 0 vacantes
     * @return lista de eventos disponibles ordenados cronológicamente
     */
    @Transactional
    public List<Evento> filtrarEventosDisponibles(String actividad, String ubicacion, String nivel, boolean soloConPlazas) {
        LocalDateTime ahora = ahoraMadrid();
        List<Evento> activos = repositorioEvento.findByEstadoAndFechaEventoAfterOrderByFechaEventoAsc("ACTIVO", ahora);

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

    /**
     * Publica un nuevo evento validando que la cuenta esté activa, la fecha sea futura,
     * exista al menos 1 plaza y no se solape con otras actividades del organizador (RF 3 / RN 2).
     *
     * @param correoOrganizador correo extraído del token JWT
     * @param evento            datos del nuevo evento
     * @return evento persistido en base de datos
     */
    @Transactional
    public Evento crearEventoAutenticado(String correoOrganizador, Evento evento) {
        Usuario organizador = repositorioUsuario.findByCorreo(correoOrganizador)
                .orElseThrow(() -> new RuntimeException("Usuario organizador no encontrado"));

        if (!"ACTIVA".equalsIgnoreCase(organizador.getEstadoCuenta())) {
            throw new RuntimeException("Tu cuenta se encuentra en revisión o bloqueada y no puede crear eventos");
        }

        LocalDateTime ahora = ahoraMadrid();
        if (evento.getFechaEvento() == null || !evento.getFechaEvento().isAfter(ahora)) {
            throw new RuntimeException("La fecha y hora del evento deben ser posteriores al momento actual");
        }
        // Al crear un evento nuevo sí exigimos al menos 1 plaza libre
        if (evento.getVacantes() == null || evento.getVacantes() <= 0) {
            throw new RuntimeException("El evento debe tener al menos 1 plaza disponible");
        }

        int duracion = evento.getDuracion() != null && evento.getDuracion() > 0 ? evento.getDuracion() : 60;
        validarSinColisionHoraria(organizador.getId(), null, evento.getFechaEvento(), duracion);

        evento.setDuracion(duracion);
        evento.setOrganizador(organizador);
        evento.setEstado("ACTIVO");
        evento.setAvisoCambio(null);
        return repositorioEvento.save(evento);
    }

    /**
     * Permite al organizador editar un evento activo antes de su inicio (RN 3).
     * Admite {@code vacantes == 0} para poder modificar hora, título o ubicación cuando
     * el evento ya ha completado su aforo, bloqueando únicamente valores negativos.
     *
     * @param eventoId          identificador del evento a editar
     * @param correoUsuario     correo del usuario autenticado
     * @param datosActualizados nuevos valores enviados desde la app
     * @return evento actualizado con aviso de modificación registrado
     */
    @Transactional
    public Evento modificarEventoAutenticado(Long eventoId, String correoUsuario, Evento datosActualizados) {
        Evento evento = repositorioEvento.findById(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        if (!evento.getOrganizador().getCorreo().equalsIgnoreCase(correoUsuario)) {
            throw new RuntimeException("No tienes permisos para modificar este evento");
        }

        LocalDateTime ahora = ahoraMadrid();
        if (!"ACTIVO".equalsIgnoreCase(evento.getEstado()) ||
                evento.getFechaEvento() == null ||
                !evento.getFechaEvento().isAfter(ahora)) {
            throw new RuntimeException("No puedes modificar un evento que ya ha comenzado, finalizado o sido cancelado");
        }

        LocalDateTime nuevaFecha = datosActualizados.getFechaEvento() != null
                ? datosActualizados.getFechaEvento() : evento.getFechaEvento();
        int nuevaDuracion = datosActualizados.getDuracion() != null && datosActualizados.getDuracion() > 0
                ? datosActualizados.getDuracion() : (evento.getDuracion() != null ? evento.getDuracion() : 60);

        if (!nuevaFecha.isAfter(ahora)) {
            throw new RuntimeException("La nueva fecha y hora deben ser posteriores al momento actual");
        }

        // Permitimos 0 plazas libres al editar un evento que ya se llenó, pero nunca valores negativos
        if (datosActualizados.getVacantes() != null && datosActualizados.getVacantes() < 0) {
            throw new RuntimeException("El número de plazas libres no puede ser negativo");
        }

        validarSinColisionHoraria(evento.getOrganizador().getId(), eventoId, nuevaFecha, nuevaDuracion);

        if (datosActualizados.getTitulo() != null) evento.setTitulo(datosActualizados.getTitulo());
        if (datosActualizados.getActividad() != null) evento.setActividad(datosActualizados.getActividad());
        if (datosActualizados.getNivelExigido() != null) evento.setNivelExigido(datosActualizados.getNivelExigido());
        if (datosActualizados.getVacantes() != null) evento.setVacantes(datosActualizados.getVacantes());
        if (datosActualizados.getUbicacion() != null) evento.setUbicacion(datosActualizados.getUbicacion());
        evento.setFechaEvento(nuevaFecha);
        evento.setDuracion(nuevaDuracion);

        evento.setAvisoCambio("El organizador ha modificado los detalles de este evento.");
        return repositorioEvento.save(evento);
    }

    /**
     * Cancela un evento activo y marca todas sus reservas activas o pendientes como canceladas (RN 3 / RN 4).
     *
     * @param eventoId      identificador del evento
     * @param correoUsuario correo del organizador autenticado
     * @return evento actualizado en estado CANCELADO
     */
    @Transactional
    public Evento cancelarEventoAutenticado(Long eventoId, String correoUsuario) {
        Evento evento = repositorioEvento.findById(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        if (!evento.getOrganizador().getCorreo().equalsIgnoreCase(correoUsuario)) {
            throw new RuntimeException("No tienes permisos para cancelar este evento");
        }

        if (evento.getFechaEvento() != null && !evento.getFechaEvento().isAfter(ahoraMadrid())) {
            throw new RuntimeException("No puedes cancelar un evento que ya ha comenzado o finalizado");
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

    private void validarSinColisionHoraria(Long usuarioId, Long eventoIgnorarId, LocalDateTime inicioNuevo, int duracionNuevaMin) {
        LocalDateTime finNuevo = inicioNuevo.plusMinutes(duracionNuevaMin);

        // 1. Comprobar otros eventos organizados activos por el mismo usuario
        List<Evento> organizados = repositorioEvento.findByOrganizadorId(usuarioId);
        for (Evento ev : organizados) {
            if ("ACTIVO".equalsIgnoreCase(ev.getEstado())
                    && (eventoIgnorarId == null || !ev.getId().equals(eventoIgnorarId))
                    && ev.getFechaEvento() != null) {
                int durEv = ev.getDuracion() != null ? ev.getDuracion() : 60;
                LocalDateTime inicioEv = ev.getFechaEvento();
                LocalDateTime finEv = inicioEv.plusMinutes(durEv);
                if (inicioNuevo.isBefore(finEv) && finNuevo.isAfter(inicioEv)) {
                    throw new RuntimeException("Colisión horaria: ya organizas otro evento ('" + ev.getTitulo() + "') en esa franja horaria");
                }
            }
        }

        // 2. Comprobar reservas activas o pendientes del usuario en otros eventos
        List<Reserva> reservas = repositorioReserva.findByUsuarioId(usuarioId);
        for (Reserva r : reservas) {
            boolean ocupa = "ACTIVA".equalsIgnoreCase(r.getEstado()) || "PENDIENTE".equalsIgnoreCase(r.getEstado());
            Evento ev = r.getEvento();
            if (ocupa && ev != null && "ACTIVO".equalsIgnoreCase(ev.getEstado())
                    && (eventoIgnorarId == null || !ev.getId().equals(eventoIgnorarId))
                    && ev.getFechaEvento() != null) {
                int durEv = ev.getDuracion() != null ? ev.getDuracion() : 60;
                LocalDateTime inicioEv = ev.getFechaEvento();
                LocalDateTime finEv = inicioEv.plusMinutes(durEv);
                if (inicioNuevo.isBefore(finEv) && finNuevo.isAfter(inicioEv)) {
                    throw new RuntimeException("Colisión horaria: ya tienes una reserva o solicitud en '" + ev.getTitulo() + "' a esa hora");
                }
            }
        }
    }

    private void actualizarEstadosFinalizados(List<Evento> eventos) {
        LocalDateTime ahora = ahoraMadrid();
        for (Evento e : eventos) {
            if ("ACTIVO".equalsIgnoreCase(e.getEstado()) && e.getFechaEvento() != null) {
                int duracion = e.getDuracion() != null ? e.getDuracion() : 60;
                if (ahora.isAfter(e.getFechaEvento().plusMinutes(duracion))) {
                    e.setEstado("COMPLETADO");
                    repositorioEvento.save(e);
                }
            }
        }
    }
}