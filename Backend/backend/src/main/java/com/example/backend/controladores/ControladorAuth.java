package com.example.backend.controladores;

import com.example.backend.entidades.Usuario;
import com.example.backend.repositorios.RepositorioUsuario;
import com.example.backend.seguridad.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class ControladorAuth {

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/registro")
    public ResponseEntity<?> registrar(@RequestBody Usuario nuevoUsuario) {
        if (repositorioUsuario.existsByCorreo(nuevoUsuario.getCorreo())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "El correo electrónico ya está registrado"));
        }

        // Hash seguro de contraseña con BCrypt (RNF 2 / CU 01)
        nuevoUsuario.setContrasena(passwordEncoder.encode(nuevoUsuario.getContrasena()));
        nuevoUsuario.setFechaRegistro(LocalDateTime.now());
        nuevoUsuario.setEstadoCuenta("ACTIVA");
        if (nuevoUsuario.getRol() == null || nuevoUsuario.getRol().isEmpty()) {
            nuevoUsuario.setRol("USUARIO");
        }

        Usuario guardado = repositorioUsuario.save(nuevoUsuario);
        String token = jwtUtil.generarToken(guardado.getCorreo());

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("token", token);
        respuesta.put("usuarioId", guardado.getId());
        respuesta.put("nombre", guardado.getNombre());
        respuesta.put("correo", guardado.getCorreo());
        respuesta.put("estadoCuenta", guardado.getEstadoCuenta());

        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credenciales) {
        String correo = credenciales.get("correo");
        String contrasena = credenciales.get("contrasena");

        Optional<Usuario> usuarioOpt = repositorioUsuario.findByCorreo(correo);
        if (usuarioOpt.isEmpty() || !passwordEncoder.matches(contrasena, usuarioOpt.get().getContrasena())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Correo o contraseña incorrectos"));
        }

        Usuario usuario = usuarioOpt.get();
        if ("BLOQUEADA".equalsIgnoreCase(usuario.getEstadoCuenta())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Cuenta bloqueada por acumulación de incidencias"));
        }

        String token = jwtUtil.generarToken(usuario.getCorreo());

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("token", token);
        respuesta.put("usuarioId", usuario.getId());
        respuesta.put("nombre", usuario.getNombre());
        respuesta.put("correo", usuario.getCorreo());
        respuesta.put("estadoCuenta", usuario.getEstadoCuenta());

        return ResponseEntity.ok(respuesta);
    }
}