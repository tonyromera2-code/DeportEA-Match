package com.example.backend.controladores;

import com.example.backend.entidades.Usuario;
import com.example.backend.servicios.ServicioUsuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Controlador REST para la gestión del perfil propio, estadísticas y consultas
 * filtradas de usuarios. Los endpoints CRUD genéricos sin validación de propiedad
 * han sido eliminados por seguridad (RNF 2).
 *
 * @see "RF2 Gestión de Perfil"
 * @see "RF9 Historial y Estadísticas"
 * @see "RF10 Notificaciones"
 * @see "RNF2 Seguridad y Privacidad"
 */
@RestController
@RequestMapping("/api/usuarios")
public class ControladorUsuario {

    @Autowired
    private ServicioUsuario servicioUsuario;

    // --- 1. BÚSQUEDAS DE CONSULTA ---

    @GetMapping("/correo")
    public Optional<Usuario> buscarPorCorreo(@RequestParam String correo) {
        return servicioUsuario.buscarPorCorreo(correo);
    }

    @GetMapping("/nombre")
    public List<Usuario> buscarPorNombre(@RequestParam String nombre) {
        return servicioUsuario.buscarPorNombre(nombre);
    }

    @GetMapping("/nivel")
    public List<Usuario> buscarPorNivelDeportivo(@RequestParam String nivelDeportivo) {
        return servicioUsuario.buscarPorNivelDeportivo(nivelDeportivo);
    }

    @GetMapping("/edad")
    public List<Usuario> buscarPorEdad(@RequestParam Integer edad) {
        return servicioUsuario.buscarPorEdad(edad);
    }

    @GetMapping("/edad-rango")
    public List<Usuario> buscarPorRangoEdad(@RequestParam Integer min, @RequestParam Integer max) {
        return servicioUsuario.buscarPorRangoEdad(min, max);
    }

    @GetMapping("/rol")
    public List<Usuario> buscarPorRol(@RequestParam String rol) {
        return servicioUsuario.buscarPorRol(rol);
    }

    // --- 2. OPERACIONES PROTEGIDAS DEL PERFIL PROPIO (JWT) ---

    @GetMapping("/perfil")
    public ResponseEntity<?> obtenerMiPerfil(Authentication auth) {
        return ResponseEntity.ok(servicioUsuario.obtenerPerfilPorCorreo(auth.getName()));
    }

    @PutMapping("/perfil")
    public ResponseEntity<?> actualizarPerfil(Authentication auth, @RequestBody Map<String, Object> datos) {
        return ResponseEntity.ok(servicioUsuario.actualizarPerfil(auth.getName(), datos));
    }

    @GetMapping("/estadisticas")
    public ResponseEntity<?> obtenerEstadisticas(Authentication auth) {
        return ResponseEntity.ok(servicioUsuario.obtenerEstadisticas(auth.getName()));
    }

    @DeleteMapping("/perfil")
    public ResponseEntity<?> eliminarMiPerfil(Authentication auth) {
        servicioUsuario.eliminarMiPerfil(auth.getName());
        return ResponseEntity.ok(Map.of("mensaje", "Cuenta eliminada correctamente"));
    }
}