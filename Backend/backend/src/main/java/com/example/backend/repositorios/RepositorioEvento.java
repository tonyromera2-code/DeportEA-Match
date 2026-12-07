package com.example.backend.repositorios;

import com.example.backend.entidades.Evento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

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

    @Modifying
    @Query("UPDATE Evento e SET e.vacantes = e.vacantes - 1 WHERE e.id = :id AND e.vacantes > 0")
    int decrementarVacante(@Param("id") Long id);

    @Modifying
    @Query("UPDATE Evento e SET e.vacantes = e.vacantes + 1 WHERE e.id = :id")
    int incrementarVacante(@Param("id") Long id);
}