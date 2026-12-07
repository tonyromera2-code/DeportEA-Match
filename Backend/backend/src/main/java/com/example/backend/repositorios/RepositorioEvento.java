package com.example.backend.repositorios;

import com.example.backend.entidades.Evento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repositorio JPA para la gestión y consulta de eventos socio-deportivos.
 * Incluye actualizaciones atómicas de vacantes en base de datos para garantizar
 * la integridad del aforo ante peticiones concurrentes (RN 1).
 *
 * @see "OET2 Persistencia Relacional"
 * @see "RF4 Búsqueda y Matchmaking"
 * @see "RN1 Control de Aforo"
 */
@Repository
public interface RepositorioEvento extends JpaRepository<Evento, Long> {

    List<Evento> findByEstado(String estado);

    List<Evento> findByActividad(String actividad);

    List<Evento> findByUbicacionContainingIgnoreCase(String ubicacion);

    List<Evento> findByNivelExigido(String nivelExigido);

    List<Evento> findByOrganizadorId(Long organizadorId);

    List<Evento> findByOrganizadorIdOrderByFechaEventoDesc(Long organizadorId);

    List<Evento> findByFechaEventoAfter(LocalDateTime fechaActual);

    List<Evento> findByEstadoAndFechaEventoAfterOrderByFechaEventoAsc(String estado, LocalDateTime fechaActual);

    /**
     * Descuenta una plaza disponible de forma atómica solo si aún quedan vacantes.
     * Evita que dos aceptaciones simultáneas superen el aforo máximo (RN 1 / RN 9).
     *
     * @param id identificador del evento
     * @return número de filas afectadas (1 si se descontó plaza, 0 si estaba lleno)
     */
    @Modifying
    @Query("UPDATE Evento e SET e.vacantes = e.vacantes - 1 WHERE e.id = :id AND e.vacantes > 0")
    int decrementarVacante(@Param("id") Long id);

    /**
     * Libera una plaza cuando un participante cancela su reserva activa a tiempo.
     *
     * @param id identificador del evento
     * @return número de filas actualizadas
     */
    @Modifying
    @Query("UPDATE Evento e SET e.vacantes = e.vacantes + 1 WHERE e.id = :id")
    int incrementarVacante(@Param("id") Long id);
}