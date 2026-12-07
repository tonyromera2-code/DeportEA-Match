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

/**
 * Controlador REST para la lectura y publicación autenticada de mensajes
 * en el tablón interno de cada evento.
 *
 * @see "RF7 Comunicación Interna"
 * @see "CU06 Publicar Comentario"
 * @see "RNF2 Seguridad y Privacidad"
 */
@RestController
@RequestMapping("/api/comentarios")
public class ControladorComentario {

    @Autowired
    private ServicioComentario servicioComentario;

    // --- 1. CONSULTAS ---

    @GetMapping("/evento/{eventoId}")
    public List<Comentario> buscarPorEventoOrdenados(@PathVariable Long eventoId) {
        return servicioComentario.buscarPorEventoOrdenados(eventoId);
    }

    @GetMapping("/usuario/{usuarioId}")
    public List<Comentario> buscarPorUsuario(@PathVariable Long usuarioId) {
        return servicioComentario.buscarPorUsuario(usuarioId);
    }

    // --- 2. PUBLICACIÓN AUTENTICADA EN TABLÓN (RF 7 / CU 06) ---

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