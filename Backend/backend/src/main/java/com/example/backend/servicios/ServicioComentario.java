package com.example.backend.servicios;

import com.example.backend.entidades.Comentario;
import com.example.backend.repositorios.RepositorioComentario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ServicioComentario {

    @Autowired
    private RepositorioComentario repositorioComentario;

    // --- CRUD BÁSICO ---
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

    // --- BÚSQUEDAS AVANZADAS ---
    public List<Comentario> buscarPorEventoOrdenados(Long eventoId) {
        return repositorioComentario.findByEventoIdOrderByFechaPublicacionAsc(eventoId);
    }

    public List<Comentario> buscarPorUsuario(Long usuarioId) {
        return repositorioComentario.findByUsuarioId(usuarioId);
    }
}