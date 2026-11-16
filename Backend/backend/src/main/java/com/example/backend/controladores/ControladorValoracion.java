package com.example.backend.controladores;

import com.example.backend.entidades.Valoracion;
import com.example.backend.servicios.ServicioValoracion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/valoraciones")
public class ControladorValoracion {

    @Autowired
    private ServicioValoracion servicioValoracion;

    // --- CRUD BÁSICO ---
    @GetMapping
    public List<Valoracion> listarValoraciones() {
        return servicioValoracion.listarValoraciones();
    }

    @GetMapping("/{id}")
    public Optional<Valoracion> buscarPorId(@PathVariable Long id) {
        return servicioValoracion.buscarPorId(id);
    }

    @PostMapping
    public Valoracion guardarValoracion(@RequestBody Valoracion valoracion) {
        return servicioValoracion.guardarValoracion(valoracion);
    }

    @DeleteMapping("/{id}")
    public void eliminarValoracion(@PathVariable Long id) {
        servicioValoracion.eliminarValoracion(id);
    }

    // --- BÚSQUEDAS AVANZADAS ---
    @GetMapping("/evaluado/{evaluadoId}")
    public List<Valoracion> buscarPorEvaluado(@PathVariable Long evaluadoId) {
        return servicioValoracion.buscarPorEvaluado(evaluadoId);
    }

    @GetMapping("/evaluador/{evaluadorId}")
    public List<Valoracion> buscarPorEvaluador(@PathVariable Long evaluadorId) {
        return servicioValoracion.buscarPorEvaluador(evaluadorId);
    }

    @GetMapping("/evento/{eventoId}")
    public List<Valoracion> buscarPorEvento(@PathVariable Long eventoId) {
        return servicioValoracion.buscarPorEvento(eventoId);
    }

    @GetMapping("/puntuacion")
    public List<Valoracion> buscarPorPuntuacion(@RequestParam Integer puntuacion) {
        return servicioValoracion.buscarPorPuntuacion(puntuacion);
    }
}