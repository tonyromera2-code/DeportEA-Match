package com.example.backend.controladores;

import com.example.backend.entidades.Evento;
import com.example.backend.servicios.ServicioEvento;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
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

    // --- ENDPOINTS CON REGLAS DE NEGOCIO Y JWT (RF 3, RF 4, RN 3, RN 5, CU 03, CU 04) ---

    @GetMapping("/filtrar")
    public List<Evento> filtrarEventos(
            @RequestParam(required = false) String actividad,
            @RequestParam(required = false) String ubicacion,
            @RequestParam(required = false) String nivel,
            @RequestParam(defaultValue = "false") boolean soloConPlazas) {
        return servicioEvento.filtrarEventosDisponibles(actividad, ubicacion, nivel, soloConPlazas);
    }

    @PostMapping("/crear")
    public ResponseEntity<?> crearEvento(Authentication auth, @RequestBody Evento evento) {
        try {
            Evento creado = servicioEvento.crearEventoAutenticado(auth.getName(), evento);
            return ResponseEntity.status(HttpStatus.CREATED).body(creado);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> modificarEvento(@PathVariable Long id, Authentication auth, @RequestBody Evento evento) {
        try {
            Evento modificado = servicioEvento.modificarEventoAutenticado(id, auth.getName(), evento);
            return ResponseEntity.ok(modificado);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/cancelar")
    public ResponseEntity<?> cancelarEvento(@PathVariable Long id, Authentication auth) {
        try {
            Evento cancelado = servicioEvento.cancelarEventoAutenticado(id, auth.getName());
            return ResponseEntity.ok(cancelado);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        }
    }
}