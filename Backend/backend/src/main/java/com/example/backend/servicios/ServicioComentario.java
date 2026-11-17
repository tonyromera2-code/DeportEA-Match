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

    // --- 1. MÉTODOS CRUD BÁSICOS ---

    public List<Comentario> listarComentarios() {
        return repositorioComentario.findAll();
    }

    public Optional<Comentario> buscarPorId(Long id) {
        return repositorioComentario.findById(id);
    }

    public Comentario guardarComentario(Comentario comentario) {
        return repositorioComentario.save(comentario);
    }

    public void eliminarComentario(Long id) {
        repositorioComentario.deleteById(id);
    }

    // --- 2. BÚSQUEDAS AVANZADAS ---

    public List<Comentario> buscarPorEventoOrdenados(Long eventoId) {
        return repositorioComentario.findByEventoIdOrderByFechaPublicacionAsc(eventoId);
    }

    public List<Comentario> buscarPorUsuario(Long usuarioId) {
        return repositorioComentario.findByUsuarioId(usuarioId);
    }

    // --- 3. PUBLICACIÓN VALIDADA EN TABLÓN DEL EVENTO (RF 7 / CU 06) ---

    public Comentario publicarComentarioAutenticado(Long eventoId, String correoUsuario, String texto) {
        // CU 06 (Alternativa): Impedir mensajes vacíos
        if (texto == null || texto.trim().isEmpty()) {
            throw new RuntimeException("El comentario no puede estar vacío");
        }

        Usuario usuario = repositorioUsuario.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        Evento evento = repositorioEvento.findById(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        // CU 06 (Precondición): Debe ser el organizador o tener una reserva activa en el evento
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