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

@RestController
@RequestMapping("/api/usuarios")
public class ControladorUsuario {

    @Autowired
    private ServicioUsuario servicioUsuario;

    // --- 1. ENDPOINTS CRUD BÁSICOS ---

    // GET: Obtener todos los usuarios -> http://localhost:8080/api/usuarios
    @GetMapping
    public List<Usuario> listarUsuarios() {
        return servicioUsuario.listarUsuarios();
    }

    // GET: Buscar usuario por ID -> http://localhost:8080/api/usuarios/1
    @GetMapping("/{id}")
    public Optional<Usuario> buscarPorId(@PathVariable Long id) {
        return servicioUsuario.buscarPorId(id);
    }

    // POST: Crear o registrar un usuario -> http://localhost:8080/api/usuarios
    @PostMapping
    public Usuario guardarUsuario(@RequestBody Usuario usuario) {
        return servicioUsuario.guardarUsuario(usuario);
    }

    // DELETE: Eliminar un usuario por ID -> http://localhost:8080/api/usuarios/1
    @DeleteMapping("/{id}")
    public void eliminarUsuario(@PathVariable Long id) {
        servicioUsuario.eliminarUsuario(id);
    }


    // --- 2. ENDPOINTS DE BÚSQUEDAS AVANZADAS ---

    // GET: Buscar por correo -> http://localhost:8080/api/usuarios/correo?correo=test@test.com
    @GetMapping("/correo")
    public Optional<Usuario> buscarPorCorreo(@RequestParam String correo) {
        return servicioUsuario.buscarPorCorreo(correo);
    }

    // GET: Buscar por nombre -> http://localhost:8080/api/usuarios/nombre?nombre=Carlos
    @GetMapping("/nombre")
    public List<Usuario> buscarPorNombre(@RequestParam String nombre) {
        return servicioUsuario.buscarPorNombre(nombre);
    }

    // GET: Buscar por nivel deportivo -> http://localhost:8080/api/usuarios/nivel?nivelDeportivo=Avanzado
    @GetMapping("/nivel")
    public List<Usuario> buscarPorNivelDeportivo(@RequestParam String nivelDeportivo) {
        return servicioUsuario.buscarPorNivelDeportivo(nivelDeportivo);
    }

    // GET: Buscar por edad exacta -> http://localhost:8080/api/usuarios/edad?edad=25
    @GetMapping("/edad")
    public List<Usuario> buscarPorEdad(@RequestParam Integer edad) {
        return servicioUsuario.buscarPorEdad(edad);
    }

    // GET: Buscar por rango de edad -> http://localhost:8080/api/usuarios/edad-rango?min=18&max=30
    @GetMapping("/edad-rango")
    public List<Usuario> buscarPorRangoEdad(@RequestParam Integer min, @RequestParam Integer max) {
        return servicioUsuario.buscarPorRangoEdad(min, max);
    }

    // GET: Buscar por rol -> http://localhost:8080/api/usuarios/rol?rol=USER
    @GetMapping("/rol")
    public List<Usuario> buscarPorRol(@RequestParam String rol) {
        return servicioUsuario.buscarPorRol(rol);
    }


    // --- 3. ENDPOINTS DE PERFIL Y ESTADÍSTICAS DEL USUARIO AUTENTICADO (JWT) ---

    // GET: Obtener perfil propio (CU 02) -> http://localhost:8080/api/usuarios/perfil
    @GetMapping("/perfil")
    public ResponseEntity<?> obtenerMiPerfil(Authentication auth) {
        return ResponseEntity.ok(servicioUsuario.obtenerPerfilPorCorreo(auth.getName()));
    }

    // PUT: Actualizar perfil propio y foto LOB (RF 2 / CU 02) -> http://localhost:8080/api/usuarios/perfil
    @PutMapping("/perfil")
    public ResponseEntity<?> actualizarPerfil(Authentication auth, @RequestBody Map<String, Object> datos) {
        return ResponseEntity.ok(servicioUsuario.actualizarPerfil(auth.getName(), datos));
    }

    // GET: Obtener estadísticas y alertas (RF 9 / RF 10 / CU 08) -> http://localhost:8080/api/usuarios/estadisticas
    @GetMapping("/estadisticas")
    public ResponseEntity<?> obtenerEstadisticas(Authentication auth) {
        return ResponseEntity.ok(servicioUsuario.obtenerEstadisticas(auth.getName()));
    }
    // DELETE: Eliminar cuenta propia -> http://localhost:8080/api/usuarios/perfil
    @DeleteMapping("/perfil")
    public ResponseEntity<?> eliminarMiPerfil(Authentication auth) {
        servicioUsuario.eliminarMiPerfil(auth.getName());
        return ResponseEntity.ok(Map.of("mensaje", "Cuenta eliminada correctamente"));
    }
}