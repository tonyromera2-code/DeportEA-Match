package com.example.backend.controladores;

import com.example.backend.servicios.ServicioSocial;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controlador REST para la capa social de DeportEA Match: consulta de perfiles públicos,
 * envío y respuesta a solicitudes de amistad y gestión de muros personales.
 *
 * @see "RF12 Red Social de Deportistas y Gestión de Amistades"
 * @see "RF13 Muro Social Privado entre Amigos"
 */
@RestController
@RequestMapping("/api/social")
public class ControladorSocial {

    @Autowired
    private ServicioSocial servicioSocial;

    @GetMapping("/perfil/{usuarioId}")
    public ResponseEntity<?> verPerfilPublico(Authentication auth, @PathVariable Long usuarioId) {
        try {
            return ResponseEntity.ok(servicioSocial.obtenerPerfilPublico(auth.getName(), usuarioId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/amigos")
    public ResponseEntity<?> misAmigos(Authentication auth) {
        return ResponseEntity.ok(servicioSocial.listarAmigosYSolicitudes(auth.getName()));
    }

    @PostMapping("/amistad/solicitar/{receptorId}")
    public ResponseEntity<?> solicitarAmistad(Authentication auth, @PathVariable Long receptorId) {
        try {
            return ResponseEntity.ok(servicioSocial.solicitarAmistad(auth.getName(), receptorId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/amistad/{amistadId}/aceptar")
    public ResponseEntity<?> aceptarAmistad(Authentication auth, @PathVariable Long amistadId) {
        try {
            return ResponseEntity.ok(servicioSocial.aceptarAmistad(auth.getName(), amistadId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/amistad/{amistadId}")
    public ResponseEntity<?> eliminarAmistad(Authentication auth, @PathVariable Long amistadId) {
        try {
            return ResponseEntity.ok(servicioSocial.eliminarAmistad(auth.getName(), amistadId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/muro/{destinatarioId}")
    public ResponseEntity<?> escribirMuro(Authentication auth,
                                          @PathVariable Long destinatarioId,
                                          @RequestBody(required = false) Map<String, String> cuerpo) {
        try {
            String texto = cuerpo != null ? cuerpo.get("texto") : null;
            return ResponseEntity.ok(servicioSocial.publicarEnMuro(auth.getName(), destinatarioId, texto));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/muro/{mensajeId}")
    public ResponseEntity<?> borrarMensajeMuro(Authentication auth, @PathVariable Long mensajeId) {
        try {
            return ResponseEntity.ok(servicioSocial.eliminarMensajeMuro(auth.getName(), mensajeId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
