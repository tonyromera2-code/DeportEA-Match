package com.example.backend.servicios;

import com.example.backend.entidades.Reserva;
import com.example.backend.repositorios.RepositorioReserva;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ServicioReserva {

    @Autowired
    private RepositorioReserva repositorioReserva;

    // --- CRUD BÁSICO ---
    public List<Reserva> listarReservas() {
        return repositorioReserva.findAll();
    }

    public Optional<Reserva> buscarPorId(Long id) {
        return repositorioReserva.findById(id);
    }

    public Reserva guardarReserva(Reserva reserva) {
        return repositorioReserva.save(reserva);
    }

    public void eliminarReserva(Long id) {
        repositorioReserva.deleteById(id);
    }

    // --- BÚSQUEDAS AVANZADAS ---
    public List<Reserva> buscarPorUsuario(Long usuarioId) {
        return repositorioReserva.findByUsuarioId(usuarioId);
    }

    public List<Reserva> buscarPorEvento(Long eventoId) {
        return repositorioReserva.findByEventoId(eventoId);
    }

    public Optional<Reserva> buscarPorUsuarioYEvento(Long usuarioId, Long eventoId) {
        return repositorioReserva.findByUsuarioIdAndEventoId(usuarioId, eventoId);
    }

    public List<Reserva> buscarPorEstado(String estado) {
        return repositorioReserva.findByEstado(estado);
    }
}