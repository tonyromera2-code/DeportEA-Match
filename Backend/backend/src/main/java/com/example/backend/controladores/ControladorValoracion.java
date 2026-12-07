package com.example.backend.controladores;

import com.example.backend.entidades.Valoracion;
import com.example.backend.servicios.ServicioValoracion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Controlador REST para consultar puntuaciones y emitir valoraciones o denuncias
 * tras la conclusión de un evento, verificando identidad y participación real.
 *
 * @see "RF8 Sistema de Valoración"
 * @see "RF11 Sistema de Denuncias y Moderación"
 * @see "RN11 Validación de Participación Real en Valoraciones"
 * @see "RNF2 Seguridad y Privacidad"
 */
@RestController
@RequestMapping("/api/valoraciones")
public class ControladorValoracion {

    @Autowired
    private ServicioValoracion servicioValoracion;

    // --- 1. CONSULTAS ---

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

    // --- 2. EMISIÓN AUTENTICADA DE VALORACIÓN O DENUNCIA (RF 8, RF 11, RN 6, RN 8, RN 11, CU 07) ---

    @PostMapping("/emitir")
    public ResponseEntity<?> emitirValoracion(Authentication auth, @RequestBody Map<String, Object> datos) {
        try {
            Long evaluadoId = Long.valueOf(datos.get("evaluadoId").toString());
            Long eventoId = Long.valueOf(datos.get("eventoId").toString());
            Integer puntuacion = Integer.valueOf(datos.get("puntuacion").toString());
            String nota = datos.get("nota") != null ? datos.get("nota").toString() : "";
            Boolean esDenuncia = datos.get("esDenuncia") != null && Boolean.parseBoolean(datos.get("esDenuncia").toString());

            Valoracion guardada = servicioValoracion.emitirValoracion(
                    auth.getName(), evaluadoId, eventoId, puntuacion, nota, esDenuncia);
            return ResponseEntity.status(HttpStatus.CREATED).body(guardada);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}