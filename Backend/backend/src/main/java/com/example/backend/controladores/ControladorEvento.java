package com.example.backend.controladores;

import com.example.backend.entidades.Evento;
import com.example.backend.servicios.ServicioEvento;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/eventos")
public class ControladorEvento {

    @Autowired
    private ServicioEvento servicioEvento;

    // --- CRUD BÁSICO ---
    @GetMapping
    public List<Evento> listarEventos() {
        return servicioEvento.listarEventos();
    }

    @GetMapping("/{id}")
    public Optional<Evento> buscarPorId(@PathVariable Long id) {
        return servicioEvento.buscarPorId(id);
    }

    @PostMapping
    public Evento guardarEvento(@RequestBody Evento evento) {
        return servicioEvento.guardarEvento(evento);
    }

    @DeleteMapping("/{id}")
    public void eliminarEvento(@PathVariable Long id) {
        servicioEvento.eliminarEvento(id);
    }

    // --- BÚSQUEDAS AVANZADAS ---
    @GetMapping("/estado")
    public List<Evento> buscarPorEstado(@RequestParam String estado) {
        return servicioEvento.buscarPorEstado(estado);
    }

    @GetMapping("/actividad")
    public List<Evento> buscarPorActividad(@RequestParam String actividad) {
        return servicioEvento.buscarPorActividad(actividad);
    }

    @GetMapping("/ubicacion")
    public List<Evento> buscarPorUbicacion(@RequestParam String ubicacion) {
        return servicioEvento.buscarPorUbicacion(ubicacion);
    }

    @GetMapping("/nivel-exigido")
    public List<Evento> buscarPorNivelExigido(@RequestParam String nivelExigido) {
        return servicioEvento.buscarPorNivelExigido(nivelExigido);
    }

    @GetMapping("/organizador/{organizadorId}")
    public List<Evento> buscarPorOrganizador(@PathVariable Long organizadorId) {
        return servicioEvento.buscarPorOrganizador(organizadorId);
    }

    @GetMapping("/proximos")
    public List<Evento> buscarProximosEventos(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaActual) {
        return servicioEvento.buscarProximosEventos(fechaActual);
    }
}