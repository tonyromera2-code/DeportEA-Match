package com.example.backend.servicios;

import com.example.backend.entidades.Comentario;
import com.example.backend.entidades.Evento;
import com.example.backend.entidades.Reserva;
import com.example.backend.entidades.Usuario;
import com.example.backend.entidades.Valoracion;
import com.example.backend.repositorios.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * Servicio encargado de la gestión del perfil socio-deportivo, fotografía en formato LOB,
 * cálculo de estadísticas personales, recopilación de avisos y eliminación en cascada.
 *
 * @see "RF2 Gestión de Perfil"
 * @see "RF9 Historial y Estadísticas"
 * @see "RF10 Notificaciones"
 * @see "RN7 Eliminación en Cascada"
 */
@Service
public class ServicioUsuario {

    private static final ZoneId ZONA_HORARIA = ZoneId.of("Europe/Madrid");

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @Autowired
    private RepositorioEvento repositorioEvento;

    @Autowired
    private RepositorioReserva repositorioReserva;

    @Autowired
    private RepositorioValoracion repositorioValoracion;

    @Autowired
    private RepositorioComentario repositorioComentario;

    @Autowired
    private RepositorioAmistad repositorioAmistad;

    @Autowired
    private RepositorioMensajeAmigo repositorioMensajeAmigo;

    private LocalDateTime ahoraMadrid() {
        return LocalDateTime.now(ZONA_HORARIA);
    }

    // --- 1. BÚSQUEDAS DE CONSULTA ---

    public Optional<Usuario> buscarPorCorreo(String correo) {
        return repositorioUsuario.findByCorreo(correo);
    }

    public List<Usuario> buscarPorNombre(String nombre) {
        return repositorioUsuario.findByNombreContainingIgnoreCase(nombre);
    }

    public List<Usuario> buscarPorNivelDeportivo(String nivelDeportivo) {
        return repositorioUsuario.findByNivelDeportivo(nivelDeportivo);
    }

    public List<Usuario> buscarPorEdad(Integer edad) {
        return repositorioUsuario.findByEdad(edad);
    }

    public List<Usuario> buscarPorRangoEdad(Integer min, Integer max) {
        return repositorioUsuario.findByEdadBetween(min, max);
    }

    public List<Usuario> buscarPorRol(String rol) {
        return repositorioUsuario.findByRol(rol);
    }

    // --- 2. PERFIL AUTENTICADO, ESTADÍSTICAS Y BORRADO EN CASCADA ---

    @Transactional(readOnly = true)
    public Map<String, Object> obtenerPerfilPorCorreo(String correo) {
        Usuario usuario = repositorioUsuario.findByCorreo(correo)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        return construirRespuestaPerfil(usuario);
    }

    /**
     * Actualiza los datos editables del perfil y decodifica la imagen Base64 para almacenarla como LOB (RF 2 / CU 02).
     *
     * @param correo correo del usuario autenticado
     * @param datos  mapa con los campos modificados desde la interfaz
     * @return representación actualizada del perfil
     */
    @Transactional
    public Map<String, Object> actualizarPerfil(String correo, Map<String, Object> datos) {
        Usuario usuario = repositorioUsuario.findByCorreo(correo)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (datos.containsKey("nombre") && datos.get("nombre") != null) {
            usuario.setNombre((String) datos.get("nombre"));
        }
        if (datos.containsKey("edad") && datos.get("edad") != null) {
            usuario.setEdad(Integer.valueOf(datos.get("edad").toString()));
        }
        if (datos.containsKey("biografia")) {
            usuario.setBiografia((String) datos.get("biografia"));
        }
        if (datos.containsKey("nivelDeportivo")) {
            usuario.setNivelDeportivo((String) datos.get("nivelDeportivo"));
        }
        if (datos.containsKey("fotoPerfilBase64") && datos.get("fotoPerfilBase64") != null) {
            String base64 = (String) datos.get("fotoPerfilBase64");
            if (!base64.isEmpty()) {
                usuario.setFotoPerfil(Base64.getDecoder().decode(base64));
            }
        }

        Usuario actualizado = repositorioUsuario.save(usuario);
        return construirRespuestaPerfil(actualizado);
    }

    /**
     * Elimina de forma permanente la cuenta del usuario autenticado junto con todos sus registros
     * dependientes para mantener la integridad referencial en MySQL (RF 2 / RN 7).
     *
     * @param correo correo del titular de la cuenta
     */
    @Transactional
    public void eliminarMiPerfil(String correo) {
        Usuario usuario = repositorioUsuario.findByCorreo(correo)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        Long uid = usuario.getId();

        repositorioComentario.deleteAll(repositorioComentario.findByUsuarioId(uid));
        repositorioValoracion.deleteAll(repositorioValoracion.findByEvaluadorId(uid));
        repositorioValoracion.deleteAll(repositorioValoracion.findByEvaluadoId(uid));
        repositorioReserva.deleteAll(repositorioReserva.findByUsuarioId(uid));

        List<Evento> creados = repositorioEvento.findByOrganizadorIdOrderByFechaEventoDesc(uid);
        for (Evento ev : creados) {
            repositorioComentario.deleteAll(repositorioComentario.findByEventoIdOrderByFechaPublicacionAsc(ev.getId()));
            repositorioValoracion.deleteAll(repositorioValoracion.findByEventoId(ev.getId()));
            repositorioReserva.deleteAll(repositorioReserva.findByEventoId(ev.getId()));
        }
        repositorioEvento.deleteAll(creados);

        repositorioMensajeAmigo.deleteAll(
                repositorioMensajeAmigo.findAll().stream()
                        .filter(m -> (m.getAutor() != null && m.getAutor().getId().equals(usuario.getId()))
                                || (m.getDestinatario() != null && m.getDestinatario().getId().equals(usuario.getId())))
                        .toList()
        );
        repositorioAmistad.deleteAll(
                repositorioAmistad.findAll().stream()
                        .filter(a -> (a.getSolicitante() != null && a.getSolicitante().getId().equals(usuario.getId()))
                                || (a.getReceptor() != null && a.getReceptor().getId().equals(usuario.getId())))
                        .toList()
        );

        repositorioUsuario.delete(usuario);
    }

    /**
     * Calcula las estadísticas personales y construye la lista de notificaciones del usuario (RF 9 / RF 10 / CU 08).
     *
     * @param correo correo del usuario autenticado
     * @return mapa con contadores, valoración media, reseñas recibidas y notificaciones
     */
    @Transactional(readOnly = true)
    public Map<String, Object> obtenerEstadisticas(String correo) {
        Usuario usuario = repositorioUsuario.findByCorreo(correo)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        LocalDateTime ahora = ahoraMadrid();

        List<Evento> creados = repositorioEvento.findByOrganizadorIdOrderByFechaEventoDesc(usuario.getId());
        long creadosAbiertos = creados.stream()
                .filter(e -> "ACTIVO".equalsIgnoreCase(e.getEstado()) && !eventoHaFinalizado(e, ahora))
                .count();

        List<Reserva> reservas = repositorioReserva.findByUsuarioId(usuario.getId());
        List<Reserva> reservasActivas = reservas.stream()
                .filter(r -> "ACTIVA".equalsIgnoreCase(r.getEstado()))
                .toList();
        long inscritosAbiertos = reservasActivas.stream()
                .filter(r -> r.getEvento() != null
                        && "ACTIVO".equalsIgnoreCase(r.getEvento().getEstado())
                        && !eventoHaFinalizado(r.getEvento(), ahora))
                .count();

        List<Valoracion> valoraciones = repositorioValoracion.findByEvaluadoId(usuario.getId());

        String mediaTexto = "Nuevo";
        if (!valoraciones.isEmpty()) {
            double suma = valoraciones.stream().mapToInt(Valoracion::getPuntuacion).sum();
            mediaTexto = String.format(Locale.US, "%.1f", suma / valoraciones.size());
        }

        List<Map<String, Object>> listaValoraciones = new ArrayList<>();
        for (Valoracion v : valoraciones) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", v.getId());
            item.put("puntuacion", v.getPuntuacion());
            item.put("nota", v.getNota());
            item.put("esDenuncia", v.getEsDenuncia());
            item.put("evaluadorNombre", v.getEvaluador() != null ? v.getEvaluador().getNombre() : "Compañero");
            item.put("eventoTitulo", v.getEvento() != null ? v.getEvento().getTitulo() : "");
            item.put("fecha", v.getFechaValoracion() != null ? v.getFechaValoracion().toString() : "");
            listaValoraciones.add(item);
        }

        List<String> notificaciones = new ArrayList<>();
        Set<Long> eventosRevisados = new HashSet<>();

        for (Reserva r : reservas) {
            if (r.getEvento() != null) {
                String tituloEv = r.getEvento().getTitulo();
                if ("ACTIVA".equalsIgnoreCase(r.getEstado())) {
                    notificaciones.add("✅ " + tituloEv + ": Tu inscripción ha sido aceptada");
                } else if ("RECHAZADA".equalsIgnoreCase(r.getEstado())) {
                    notificaciones.add("❌ " + tituloEv + ": Tu solicitud de inscripción fue rechazada");
                }

                String aviso = r.getEvento().getAvisoCambio();
                if (aviso != null && !aviso.isEmpty()) {
                    notificaciones.add("⚠️ " + tituloEv + ": " + aviso);
                }
                if ("ACTIVA".equalsIgnoreCase(r.getEstado()) && eventosRevisados.add(r.getEvento().getId())) {
                    List<Comentario> coms = repositorioComentario.findByEventoIdOrderByFechaPublicacionAsc(r.getEvento().getId());
                    for (Comentario c : coms) {
                        if (c.getUsuario() != null && !c.getUsuario().getId().equals(usuario.getId())) {
                            notificaciones.add("💬 " + tituloEv + " (" + c.getUsuario().getNombre() + "): " + c.getTexto());
                        }
                    }
                }
            }
        }

        for (Evento evCreado : creados) {
            boolean evAbierto = "ACTIVO".equalsIgnoreCase(evCreado.getEstado()) && !eventoHaFinalizado(evCreado, ahora);
            if (evAbierto) {
                List<Reserva> reservasEvento = repositorioReserva.findByEventoId(evCreado.getId());
                for (Reserva resEv : reservasEvento) {
                    if ("PENDIENTE".equalsIgnoreCase(resEv.getEstado()) && resEv.getUsuario() != null) {
                        notificaciones.add("📩 " + evCreado.getTitulo() + ": " + resEv.getUsuario().getNombre() + " solicita unirse");
                    }
                }
            }

            if (eventosRevisados.add(evCreado.getId())) {
                List<Comentario> coms = repositorioComentario.findByEventoIdOrderByFechaPublicacionAsc(evCreado.getId());
                for (Comentario c : coms) {
                    if (c.getUsuario() != null && !c.getUsuario().getId().equals(usuario.getId())) {
                        notificaciones.add("💬 " + evCreado.getTitulo() + " (" + c.getUsuario().getNombre() + "): " + c.getTexto());
                    }
                }
            }
        }

        for (var sol : repositorioAmistad.findByReceptorIdAndEstado(usuario.getId(), "PENDIENTE")) {
            if (sol.getSolicitante() != null) {
                notificaciones.add("🤝 Solicitud de amistad de " + sol.getSolicitante().getNombre());
            }
        }

        for (var aceptada : repositorioAmistad.findBySolicitanteIdAndEstado(usuario.getId(), "ACEPTADA")) {
            if (aceptada.getReceptor() != null) {
                notificaciones.add("🤝 " + aceptada.getReceptor().getNombre() + " ha aceptado tu solicitud de amistad");
            }
        }

        for (var msgMuro : repositorioMensajeAmigo.findByDestinatarioIdOrderByFechaAsc(usuario.getId())) {
            if (msgMuro.getAutor() != null && !msgMuro.getAutor().getId().equals(usuario.getId())) {
                notificaciones.add("📝 " + msgMuro.getAutor().getNombre() + " ha escrito en tu muro: " + msgMuro.getTexto());
            }
        }

        Map<String, Object> resumen = new HashMap<>();
        resumen.put("eventosCreados", creados.size());
        resumen.put("eventosCreadosAbiertos", creadosAbiertos);
        resumen.put("eventosParticipados", reservasActivas.size());
        resumen.put("eventosParticipadosAbiertos", inscritosAbiertos);
        resumen.put("valoracionMedia", mediaTexto);
        resumen.put("totalValoraciones", valoraciones.size());
        resumen.put("valoracionesRecibidas", listaValoraciones);
        resumen.put("estadoCuenta", usuario.getEstadoCuenta());
        resumen.put("notificaciones", notificaciones);

        return resumen;
    }

    private boolean eventoHaFinalizado(Evento e, LocalDateTime ahora) {
        if (e.getFechaEvento() == null) return false;
        int duracion = e.getDuracion() != null ? e.getDuracion() : 60;
        return ahora.isAfter(e.getFechaEvento().plusMinutes(duracion));
    }

    private Map<String, Object> construirRespuestaPerfil(Usuario usuario) {
        Map<String, Object> perfil = new HashMap<>();
        perfil.put("id", usuario.getId());
        perfil.put("nombre", usuario.getNombre());
        perfil.put("correo", usuario.getCorreo());
        perfil.put("edad", usuario.getEdad());
        perfil.put("biografia", usuario.getBiografia());
        perfil.put("nivelDeportivo", usuario.getNivelDeportivo());
        perfil.put("rol", usuario.getRol());
        perfil.put("estadoCuenta", usuario.getEstadoCuenta());
        perfil.put("fechaRegistro", usuario.getFechaRegistro());
        if (usuario.getFotoPerfil() != null) {
            perfil.put("fotoPerfilBase64", Base64.getEncoder().encodeToString(usuario.getFotoPerfil()));
        } else {
            perfil.put("fotoPerfilBase64", null);
        }
        return perfil;
    }
}