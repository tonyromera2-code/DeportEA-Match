package com.example.backend.controladores;

import com.example.backend.entidades.Comentario;
import com.example.backend.servicios.ServicioComentario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/comentarios")
public class ControladorComentario {

    @Autowired
    private ServicioComentario servicioComentario;

    // --- CRUD BÁSICO ---
    @GetMapping
    public List<Comentario> listarComentarios() {
        return servicioComentario.listarComentarios();
    }

    @GetMapping("/{id}")
    public Optional<Comentario> buscarPorId(@PathVariable Long id) {
        return servicioComentario.buscarPorId(id);
    }

    @PostMapping
    public Comentario guardarComentario(@RequestBody Comentario comentario) {
        return servicioComentario.guardarComentario(comentario);
    }

    @DeleteMapping("/{id}")
    public void eliminarComentario(@PathVariable Long id) {
        servicioComentario.eliminarComentario(id);
    }

    // --- BÚSQUEDAS AVANZADAS ---
    @GetMapping("/evento/{eventoId}")
    public List<Comentario> buscarPorEventoOrdenados(@PathVariable Long eventoId) {
        return servicioComentario.buscarPorEventoOrdenados(eventoId);
    }

    @GetMapping("/usuario/{usuarioId}")
    public List<Comentario> buscarPorUsuario(@PathVariable Long usuarioId) {
        return servicioComentario.buscarPorUsuario(usuarioId);
    }

    // --- ENDPOINT AUTENTICADO TABLÓN DEL EVENTO (RF 7 / CU 06) ---

    @PostMapping("/evento/{eventoId}")
    public ResponseEntity<?> publicarComentario(@PathVariable Long eventoId,
                                                Authentication auth,
                                                @RequestBody Map<String, String> cuerpo) {
        try {
            Comentario nuevo = servicioComentario.publicarComentarioAutenticado(
                    eventoId, auth.getName(), cuerpo.get("texto"));
            return ResponseEntity.status(HttpStatus.CREATED).body(nuevo);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}