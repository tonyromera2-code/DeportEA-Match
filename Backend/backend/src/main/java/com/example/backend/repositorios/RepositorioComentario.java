package com.example.backend.repositorios;

import com.example.backend.entidades.Comentario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio JPA para los mensajes del tablón de cada evento.
 *
 * @see "RF7 Comunicación Interna"
 * @see "CU06 Publicar Comentario"
 */
@Repository
public interface RepositorioComentario extends JpaRepository<Comentario, Long> {

    List<Comentario> findByEventoIdOrderByFechaPublicacionAsc(Long eventoId);

    List<Comentario> findByUsuarioId(Long usuarioId);
}