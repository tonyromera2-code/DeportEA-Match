package com.example.backend.repositorios;

import com.example.backend.entidades.Valoracion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio JPA para consultar valoraciones y contabilizar denuncias por reincidencia.
 *
 * @see "RF8 Sistema de Valoración"
 * @see "RF11 Sistema de Denuncias y Moderación"
 * @see "RN6 Valoraciones a Posteriori"
 * @see "RN8 Política de Exclusión"
 */
@Repository
public interface RepositorioValoracion extends JpaRepository<Valoracion, Long> {

    List<Valoracion> findByEvaluadoId(Long evaluadoId);

    List<Valoracion> findByEvaluadorId(Long evaluadorId);

    List<Valoracion> findByEventoId(Long eventoId);

    List<Valoracion> findByPuntuacion(Integer puntuacion);

    /**
     * Comprueba si ya existe una valoración previa entre ambos usuarios en ese mismo evento (RN 6).
     *
     * @param evaluadorId identificador de quien valora
     * @param evaluadoId  identificador del valorado
     * @param eventoId    identificador del evento
     * @return {@code true} si ya emitió valoración en ese encuentro
     */
    boolean existsByEvaluadorIdAndEvaluadoIdAndEventoId(Long evaluadorId, Long evaluadoId, Long eventoId);

    /**
     * Cuenta en cuántos eventos diferentes ha recibido denuncia un usuario (RN 8).
     *
     * @param usuarioId identificador del usuario denunciado
     * @return total de eventos distintos con denuncia
     */
    @Query("SELECT COUNT(DISTINCT v.evento.id) FROM Valoracion v WHERE v.evaluado.id = :usuarioId AND v.esDenuncia = true")
    long contarDenunciasDistintas(@Param("usuarioId") Long usuarioId);
}