package com.example.backend.repositorios;

import com.example.backend.entidades.Evento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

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

    // Buscar eventos cuya fecha sea posterior a la actual (próximos eventos disponibles)
    List<Evento> findByFechaEventoAfter(LocalDateTime fechaActual);
}