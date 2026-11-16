package com.example.backend.repositorios;

import com.example.backend.entidades.Comentario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RepositorioComentario extends JpaRepository<Comentario, Long> {

    // Buscar todos los comentarios de un evento ordenados cronológicamente (del más antiguo al más nuevo)
    List<Comentario> findByEventoIdOrderByFechaPublicacionAsc(Long eventoId);

    // Buscar todos los comentarios escritos por un usuario en concreto
    List<Comentario> findByUsuarioId(Long usuarioId);
}