package com.example.backend.repositorios;

import com.example.backend.entidades.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para gestionar las inscripciones y solicitudes de participación en eventos.
 *
 * @see "OET2 Persistencia Relacional"
 * @see "RF5 Gestión de Reservas"
 */
@Repository
public interface RepositorioReserva extends JpaRepository<Reserva, Long> {

    List<Reserva> findByUsuarioId(Long usuarioId);

    List<Reserva> findByEventoId(Long eventoId);

    Optional<Reserva> findByUsuarioIdAndEventoId(Long usuarioId, Long eventoId);

    boolean existsByUsuarioIdAndEventoId(Long usuarioId, Long eventoId);

    List<Reserva> findByEstado(String estado);
}