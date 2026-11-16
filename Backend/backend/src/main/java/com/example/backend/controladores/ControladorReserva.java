package com.example.backend.controladores;

import com.example.backend.entidades.Reserva;
import com.example.backend.servicios.ServicioReserva;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/reservas")
public class ControladorReserva {

    @Autowired
    private ServicioReserva servicioReserva;

    // --- CRUD BÁSICO ---
    @GetMapping
    public List<Reserva> listarReservas() {
        return servicioReserva.listarReservas();
    }

    @GetMapping("/{id}")
    public Optional<Reserva> buscarPorId(@PathVariable Long id) {
        return servicioReserva.buscarPorId(id);
    }

    @PostMapping
    public Reserva guardarReserva(@RequestBody Reserva reserva) {
        return servicioReserva.guardarReserva(reserva);
    }

    @DeleteMapping("/{id}")
    public void eliminarReserva(@PathVariable Long id) {
        servicioReserva.eliminarReserva(id);
    }

    // --- BÚSQUEDAS AVANZADAS ---
    @GetMapping("/usuario/{usuarioId}")
    public List<Reserva> buscarPorUsuario(@PathVariable Long usuarioId) {
        return servicioReserva.buscarPorUsuario(usuarioId);
    }

    @GetMapping("/evento/{eventoId}")
    public List<Reserva> buscarPorEvento(@PathVariable Long eventoId) {
        return servicioReserva.buscarPorEvento(eventoId);
    }

    @GetMapping("/buscar")
    public Optional<Reserva> buscarPorUsuarioYEvento(@RequestParam Long usuarioId, @RequestParam Long eventoId) {
        return servicioReserva.buscarPorUsuarioYEvento(usuarioId, eventoId);
    }

    @GetMapping("/estado")
    public List<Reserva> buscarPorEstado(@RequestParam String estado) {
        return servicioReserva.buscarPorEstado(estado);
    }
}