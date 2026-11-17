package com.example.backend.repositorios;

import com.example.backend.entidades.Evento;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RepositorioEvento extends JpaRepository<Evento, Long> {

    // Buscar eventos según su estado (ACTIVO, COMPLETADO, CANCELADO)
    List<Evento> findByEstado(String estado);

    // Buscar eventos por tipo de actividad (ej: "Fútbol", "Pádel", "Running")
    List<Evento> findByActividad(String actividad);

    // Buscar eventos por ubicación o ciudad (permite buscar trozos sin importar mayúsculas/minúsculas)
    List<Evento> findByUbicacionContainingIgnoreCase(String ubicacion);

    // Buscar eventos por nivel exigido (ej: "Principiante", "Intermedio", "Avanzado")
    List<Evento> findByNivelExigido(String nivelExigido);

    // Buscar los eventos creados por un organizador específico
    List<Evento> findByOrganizadorId(Long organizadorId);

    // Buscar los eventos creados por un organizador ordenados del más reciente al más antiguo
    List<Evento> findByOrganizadorIdOrderByFechaEventoDesc(Long organizadorId);

    // Buscar eventos cuya fecha sea posterior a la actual (próximos eventos disponibles)
    List<Evento> findByFechaEventoAfter(LocalDateTime fechaActual);

    // Bloqueo pesimista para evitar que dos usuarios reserven a la vez la última plaza (RN 1)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Evento e WHERE e.id = :id")
    Optional<Evento> findByIdConBloqueo(@Param("id") Long id);

    // Búsqueda combinada con filtros opcionales y ocultando eventos pasados (RF 4 y RN 5)
    @Query("SELECT e FROM Evento e WHERE e.estado = 'ACTIVO' AND e.fechaEvento > :ahora " +
            "AND (:actividad IS NULL OR LOWER(e.actividad) LIKE LOWER(CONCAT('%', :actividad, '%'))) " +
            "AND (:ubicacion IS NULL OR LOWER(e.ubicacion) LIKE LOWER(CONCAT('%', :ubicacion, '%'))) " +
            "AND (:nivel IS NULL OR e.nivelExigido = :nivel) " +
            "AND (:soloConPlazas = false OR e.vacantes > 0) " +
            "ORDER BY e.fechaEvento ASC")
    List<Evento> buscarEventosFiltrados(@Param("ahora") LocalDateTime ahora,
                                        @Param("actividad") String actividad,
                                        @Param("ubicacion") String ubicacion,
                                        @Param("nivel") String nivel,
                                        @Param("soloConPlazas") boolean soloConPlazas);
}