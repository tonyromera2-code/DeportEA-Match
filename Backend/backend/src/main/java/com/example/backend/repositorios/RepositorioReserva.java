package com.example.backend.repositorios;

import com.example.backend.entidades.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RepositorioReserva extends JpaRepository<Reserva, Long> {

    // Buscar todas las reservas realizadas por un usuario específico (sus partidos apuntados)
    List<Reserva> findByUsuarioId(Long usuarioId);

    // Buscar todas las reservas de un evento específico (la lista de participantes de un partido)
    List<Reserva> findByEventoId(Long eventoId);

    // Comprobar si un usuario ya está apuntado a un evento concreto (vital para evitar doble reserva)
    Optional<Reserva> findByUsuarioIdAndEventoId(Long usuarioId, Long eventoId);

    // Comprobación rápida booleana de reserva existente
    boolean existsByUsuarioIdAndEventoId(Long usuarioId, Long eventoId);

    // Buscar reservas según su estado (ACTIVA, CANCELADA)
    List<Reserva> findByEstado(String estado);
}