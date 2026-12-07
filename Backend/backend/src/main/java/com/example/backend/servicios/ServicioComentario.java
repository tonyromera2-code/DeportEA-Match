package com.example.backend.servicios;

import com.example.backend.entidades.Comentario;
import com.example.backend.entidades.Evento;
import com.example.backend.entidades.Reserva;
import com.example.backend.entidades.Usuario;
import com.example.backend.repositorios.RepositorioComentario;
import com.example.backend.repositorios.RepositorioEvento;
import com.example.backend.repositorios.RepositorioReserva;
import com.example.backend.repositorios.RepositorioUsuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Servicio que controla el tablón de mensajes de cada evento, restringiendo
 * la escritura únicamente al organizador y a los participantes con reserva activa.
 *
 * @see "RF7 Comunicación Interna"
 * @see "CU06 Publicar Comentario"
 */
@Service
public class ServicioComentario {

    @Autowired
    private RepositorioComentario repositorioComentario;

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @Autowired
    private RepositorioEvento repositorioEvento;

    @Autowired
    private RepositorioReserva repositorioReserva;

    public List<Comentario> buscarPorEventoOrdenados(Long eventoId) {
        return repositorioComentario.findByEventoIdOrderByFechaPublicacionAsc(eventoId);
    }

    public List<Comentario> buscarPorUsuario(Long usuarioId) {
        return repositorioComentario.findByUsuarioId(usuarioId);
    }

    /**
     * Publica un comentario en el tablón de un evento previa comprobación de que el mensaje
     * no esté vacío y el autor sea organizador o participante aceptado (CU 06).
     *
     * @param eventoId      identificador del evento
     * @param correoUsuario correo del usuario autenticado
     * @param texto         contenido del comentario
     * @return comentario guardado en base de datos
     */
    public Comentario publicarComentarioAutenticado(Long eventoId, String correoUsuario, String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new RuntimeException("El comentario no puede estar vacío");
        }

        Usuario usuario = repositorioUsuario.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        Evento evento = repositorioEvento.findById(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        boolean esOrganizador = evento.getOrganizador().getId().equals(usuario.getId());
        Optional<Reserva> reserva = repositorioReserva.findByUsuarioIdAndEventoId(usuario.getId(), eventoId);
        boolean estaInscrito = reserva.isPresent() && "ACTIVA".equalsIgnoreCase(reserva.get().getEstado());

        if (!esOrganizador && !estaInscrito) {
            throw new RuntimeException("Solo el organizador o los participantes inscritos pueden comentar en este evento");
        }

        Comentario comentario = new Comentario();
        comentario.setUsuario(usuario);
        comentario.setEvento(evento);
        comentario.setTexto(texto.trim());
        comentario.setFechaPublicacion(LocalDateTime.now());

        return repositorioComentario.save(comentario);
    }
}