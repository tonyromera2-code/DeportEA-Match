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

    List<Evento> findByEstado(String estado);

    List<Evento> findByActividad(String actividad);

    List<Evento> findByUbicacionContainingIgnoreCase(String ubicacion);

    List<Evento> findByNivelExigido(String nivelExigido);

    List<Evento> findByOrganizadorId(Long organizadorId);

    List<Evento> findByOrganizadorIdOrderByFechaEventoDesc(Long organizadorId);

    List<Evento> findByFechaEventoAfter(LocalDateTime fechaActual);

    List<Evento> findByEstadoAndFechaEventoAfterOrderByFechaEventoAsc(String estado, LocalDateTime fechaActual);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Evento e WHERE e.id = :id")
    Optional<Evento> findByIdConBloqueo(@Param("id") Long id);
}