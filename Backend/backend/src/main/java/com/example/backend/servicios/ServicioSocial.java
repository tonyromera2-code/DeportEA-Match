package com.example.backend.servicios;

import com.example.backend.entidades.*;
import com.example.backend.repositorios.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * Servicio que articula las funciones sociales entre deportistas: consulta de perfiles
 * públicos, gestión de solicitudes de amistad y publicación en muros privados.
 *
 * @see "RF12 Red Social de Deportistas y Gestión de Amistades"
 * @see "RF13 Muro Social Privado entre Amigos"
 */
@Service
@Transactional
public class ServicioSocial {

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
    private RepositorioAmistad repositorioAmistad;

    @Autowired
    private RepositorioMensajeAmigo repositorioMensajeAmigo;

    private LocalDateTime ahoraMadrid() {
        return LocalDateTime.now(ZONA_HORARIA);
    }

    /**
     * Construye la ficha pública de un usuario incluyendo sus estadísticas deportivas,
     * su estado de amistad respecto al solicitante y los mensajes de su muro si son amigos (RF 12 / RF 13).
     *
     * @param correoActual correo del usuario que consulta el perfil
     * @param objetivoId   identificador del perfil consultado
     * @return mapa con toda la información pública y social del deportista
     */
    public Map<String, Object> obtenerPerfilPublico(String correoActual, Long objetivoId) {
        Usuario actual = repositorioUsuario.findByCorreo(correoActual)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        Usuario objetivo = repositorioUsuario.findById(objetivoId)
                .orElseThrow(() -> new RuntimeException("Perfil no encontrado"));

        List<Evento> creados = repositorioEvento.findByOrganizadorIdOrderByFechaEventoDesc(objetivoId);
        long participados = repositorioReserva.findByUsuarioId(objetivoId).stream()
                .filter(r -> "ACTIVA".equalsIgnoreCase(r.getEstado()))
                .count();
        List<Valoracion> valoraciones = repositorioValoracion.findByEvaluadoId(objetivoId);

        String mediaTexto = "Nuevo";
        if (!valoraciones.isEmpty()) {
            double suma = valoraciones.stream().mapToInt(Valoracion::getPuntuacion).sum();
            mediaTexto = String.format(Locale.US, "%.1f", suma / valoraciones.size());
        }

        List<Map<String, Object>> listaVal = new ArrayList<>();
        for (Valoracion v : valoraciones) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", v.getId());
            item.put("puntuacion", v.getPuntuacion());
            item.put("nota", v.getNota());
            item.put("esDenuncia", v.getEsDenuncia());
            item.put("evaluadorNombre", v.getEvaluador() != null ? v.getEvaluador().getNombre() : "Compañero");
            item.put("eventoTitulo", v.getEvento() != null ? v.getEvento().getTitulo() : "");
            listaVal.add(item);
        }

        String estadoAmistad = "NINGUNA";
        Long amistadId = null;

        if (actual.getId().equals(objetivoId)) {
            estadoAmistad = "YO";
        } else {
            Optional<Amistad> relOpt = repositorioAmistad.buscarRelacionEntre(actual.getId(), objetivoId);
            if (relOpt.isPresent()) {
                Amistad rel = relOpt.get();
                amistadId = rel.getId();
                if ("ACEPTADA".equalsIgnoreCase(rel.getEstado())) {
                    estadoAmistad = "AMIGOS";
                } else if (rel.getSolicitante().getId().equals(actual.getId())) {
                    estadoAmistad = "PENDIENTE_ENVIADA";
                } else {
                    estadoAmistad = "PENDIENTE_RECIBIDA";
                }
            }
        }

        List<Map<String, Object>> mensajesMuro = new ArrayList<>();
        if ("AMIGOS".equals(estadoAmistad) || "YO".equals(estadoAmistad)) {
            for (MensajeAmigo m : repositorioMensajeAmigo.findByDestinatarioIdOrderByFechaAsc(objetivoId)) {
                Map<String, Object> msg = new HashMap<>();
                msg.put("id", m.getId());
                msg.put("autorId", m.getAutor() != null ? m.getAutor().getId() : null);
                msg.put("autorNombre", m.getAutor() != null ? m.getAutor().getNombre() : "Deportista");
                msg.put("texto", m.getTexto());
                msg.put("fecha", m.getFecha() != null ? m.getFecha().toString() : "");
                mensajesMuro.add(msg);
            }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("id", objetivo.getId());
        res.put("nombre", objetivo.getNombre());
        res.put("edad", objetivo.getEdad());
        res.put("biografia", objetivo.getBiografia());
        res.put("nivelDeportivo", objetivo.getNivelDeportivo());
        res.put("fotoPerfilBase64", objetivo.getFotoPerfil() != null
                ? Base64.getEncoder().encodeToString(objetivo.getFotoPerfil()) : null);
        res.put("eventosCreados", creados.size());
        res.put("eventosParticipados", participados);
        res.put("valoracionMedia", mediaTexto);
        res.put("totalValoraciones", valoraciones.size());
        res.put("valoracionesRecibidas", listaVal);
        res.put("estadoAmistad", estadoAmistad);
        res.put("amistadId", amistadId);
        res.put("mensajesMuro", mensajesMuro);

        return res;
    }

    /**
     * Envía una petición de amistad o la acepta automáticamente si la otra persona ya la había enviado (RF 12).
     *
     * @param correoActual correo del solicitante
     * @param receptorId   identificador del destinatario
     * @return mensaje informativo del resultado
     */
    public Map<String, Object> solicitarAmistad(String correoActual, Long receptorId) {
        Usuario actual = repositorioUsuario.findByCorreo(correoActual)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        Usuario receptor = repositorioUsuario.findById(receptorId)
                .orElseThrow(() -> new RuntimeException("Usuario destino no encontrado"));

        if (actual.getId().equals(receptorId)) {
            throw new RuntimeException("No puedes enviarte una solicitud a ti mismo");
        }

        Optional<Amistad> existente = repositorioAmistad.buscarRelacionEntre(actual.getId(), receptorId);
        if (existente.isPresent()) {
            Amistad a = existente.get();
            if ("PENDIENTE".equalsIgnoreCase(a.getEstado()) && a.getReceptor().getId().equals(actual.getId())) {
                a.setEstado("ACEPTADA");
                repositorioAmistad.save(a);
                return Map.of("mensaje", "¡Ahora sois amigos!");
            }
            return Map.of("mensaje", "Ya existe una solicitud o amistad activa");
        }

        Amistad nueva = new Amistad();
        nueva.setSolicitante(actual);
        nueva.setReceptor(receptor);
        nueva.setEstado("PENDIENTE");
        nueva.setFechaSolicitud(ahoraMadrid());
        repositorioAmistad.save(nueva);

        return Map.of("mensaje", "Solicitud de amistad enviada");
    }

    /**
     * Acepta una solicitud de amistad recibida (RF 12).
     *
     * @param correoActual correo del receptor
     * @param amistadId    identificador del registro de amistad
     * @return confirmación de aceptación
     */
    public Map<String, Object> aceptarAmistad(String correoActual, Long amistadId) {
        Usuario actual = repositorioUsuario.findByCorreo(correoActual)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        Amistad amistad = repositorioAmistad.findById(amistadId)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));

        if (!amistad.getReceptor().getId().equals(actual.getId())) {
            throw new RuntimeException("No tienes permiso para aceptar esta solicitud");
        }

        amistad.setEstado("ACEPTADA");
        repositorioAmistad.save(amistad);
        return Map.of("mensaje", "Solicitud de amistad aceptada");
    }

    /**
     * Cancela una solicitud pendiente o elimina una amistad existente (RF 12).
     *
     * @param correoActual correo de uno de los dos implicados
     * @param amistadId    identificador de la relación
     * @return confirmación de borrado
     */
    public Map<String, Object> eliminarAmistad(String correoActual, Long amistadId) {
        Usuario actual = repositorioUsuario.findByCorreo(correoActual)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        Amistad amistad = repositorioAmistad.findById(amistadId)
                .orElseThrow(() -> new RuntimeException("Relación no encontrada"));

        if (!amistad.getSolicitante().getId().equals(actual.getId())
                && !amistad.getReceptor().getId().equals(actual.getId())) {
            throw new RuntimeException("No tienes permiso para modificar esta relación");
        }

        repositorioAmistad.delete(amistad);
        return Map.of("mensaje", "Relación eliminada");
    }

    /**
     * Devuelve tanto las solicitudes recibidas pendientes como la lista de amigos confirmados (RF 12).
     *
     * @param correoActual correo del usuario autenticado
     * @return mapa con ambas listas
     */
    public Map<String, Object> listarAmigosYSolicitudes(String correoActual) {
        Usuario actual = repositorioUsuario.findByCorreo(correoActual)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        List<Map<String, Object>> solicitudes = new ArrayList<>();
        for (Amistad a : repositorioAmistad.findByReceptorIdAndEstado(actual.getId(), "PENDIENTE")) {
            Map<String, Object> s = new HashMap<>();
            s.put("amistadId", a.getId());
            s.put("usuarioId", a.getSolicitante().getId());
            s.put("nombre", a.getSolicitante().getNombre());
            s.put("nivelDeportivo", a.getSolicitante().getNivelDeportivo());
            solicitudes.add(s);
        }

        List<Map<String, Object>> amigos = new ArrayList<>();
        for (Amistad a : repositorioAmistad.buscarAmigosAceptados(actual.getId())) {
            Usuario otro = a.getSolicitante().getId().equals(actual.getId()) ? a.getReceptor() : a.getSolicitante();
            Map<String, Object> f = new HashMap<>();
            f.put("amistadId", a.getId());
            f.put("usuarioId", otro.getId());
            f.put("nombre", otro.getNombre());
            f.put("nivelDeportivo", otro.getNivelDeportivo());
            f.put("biografia", otro.getBiografia());
            amigos.add(f);
        }

        return Map.of(
                "solicitudesRecibidas", solicitudes,
                "amigos", amigos
        );
    }

    /**
     * Publica un comentario en el muro personal de un amigo o en el propio muro (RF 13).
     *
     * @param correoActual   correo del autor del mensaje
     * @param destinatarioId identificador del dueño del muro
     * @param texto          contenido del mensaje
     * @return datos del comentario publicado
     */
    public Map<String, Object> publicarEnMuro(String correoActual, Long destinatarioId, String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new RuntimeException("El mensaje no puede estar vacío");
        }
        Usuario actual = repositorioUsuario.findByCorreo(correoActual)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        Usuario destinatario = repositorioUsuario.findById(destinatarioId)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        boolean esMismo = actual.getId().equals(destinatarioId);
        Optional<Amistad> relOpt = repositorioAmistad.buscarRelacionEntre(actual.getId(), destinatarioId);
        boolean sonAmigos = relOpt.isPresent() && "ACEPTADA".equalsIgnoreCase(relOpt.get().getEstado());

        if (!esMismo && !sonAmigos) {
            throw new RuntimeException("Solo puedes escribir en el muro de tus amigos");
        }

        MensajeAmigo msg = new MensajeAmigo();
        msg.setAutor(actual);
        msg.setDestinatario(destinatario);
        msg.setTexto(texto.trim());
        msg.setFecha(ahoraMadrid());
        MensajeAmigo guardado = repositorioMensajeAmigo.save(msg);

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("mensaje", "Comentario publicado");
        respuesta.put("id", guardado.getId());
        respuesta.put("autorId", actual.getId());
        respuesta.put("autorNombre", actual.getNombre());
        respuesta.put("texto", guardado.getTexto());
        respuesta.put("fecha", guardado.getFecha().toString());
        return respuesta;
    }

    /**
     * Elimina un mensaje del muro si el solicitante es el autor del mensaje o el propietario del perfil (RF 13).
     *
     * @param correoActual correo del usuario autenticado
     * @param mensajeId    identificador del mensaje en el muro
     * @return confirmación de eliminación
     */
    public Map<String, Object> eliminarMensajeMuro(String correoActual, Long mensajeId) {
        Usuario actual = repositorioUsuario.findByCorreo(correoActual)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        MensajeAmigo msg = repositorioMensajeAmigo.findById(mensajeId)
                .orElseThrow(() -> new RuntimeException("Comentario no encontrado"));

        boolean esAutor = msg.getAutor() != null && msg.getAutor().getId().equals(actual.getId());
        boolean esDuenoMuro = msg.getDestinatario() != null && msg.getDestinatario().getId().equals(actual.getId());

        if (!esAutor && !esDuenoMuro) {
            throw new RuntimeException("No tienes permiso para eliminar este comentario");
        }

        repositorioMensajeAmigo.delete(msg);
        return Map.of("mensaje", "Comentario eliminado");
    }
}