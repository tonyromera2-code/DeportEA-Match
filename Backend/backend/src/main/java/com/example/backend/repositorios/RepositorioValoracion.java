package com.example.backend.repositorios;

import com.example.backend.entidades.Valoracion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RepositorioValoracion extends JpaRepository<Valoracion, Long> {

    // Buscar todas las valoraciones que ha recibido un usuario (para mostrar en su perfil público)
    List<Valoracion> findByEvaluadoId(Long evaluadoId);

    // Buscar las valoraciones que ha emitido un usuario evaluador
    List<Valoracion> findByEvaluadorId(Long evaluadorId);

    // Buscar valoraciones asociadas a un evento en particular
    List<Valoracion> findByEventoId(Long eventoId);

    // Buscar valoraciones que tengan una puntuación exacta (ej: todas las de 5 estrellas)
    List<Valoracion> findByPuntuacion(Integer puntuacion);

    // Evitar que un usuario valore dos veces a la misma persona en el mismo evento (RN 6)
    boolean existsByEvaluadorIdAndEvaluadoIdAndEventoId(Long evaluadorId, Long evaluadoId, Long eventoId);

    // Contar en cuántos eventos distintos ha sido denunciado un usuario (RN 8)
    @Query("SELECT COUNT(DISTINCT v.evento.id) FROM Valoracion v WHERE v.evaluado.id = :usuarioId AND v.esDenuncia = true")
    long contarDenunciasDistintas(@Param("usuarioId") Long usuarioId);
}