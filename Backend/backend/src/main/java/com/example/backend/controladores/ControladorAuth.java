package com.example.backend.controladores;

import com.example.backend.entidades.Usuario;
import com.example.backend.repositorios.RepositorioUsuario;
import com.example.backend.seguridad.JwtUtil;
import com.example.backend.servicios.ServicioEmail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/auth")
public class ControladorAuth {

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private ServicioEmail servicioEmail;

    private final Map<String, String> codigosVerificacion = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    @PostMapping("/registro")
    public ResponseEntity<?> registrar(@RequestBody Usuario nuevoUsuario) {
        String correo = nuevoUsuario.getCorreo() != null ? nuevoUsuario.getCorreo().trim().toLowerCase() : "";
        Optional<Usuario> existenteOpt = repositorioUsuario.findByCorreo(correo);

        if (existenteOpt.isPresent() && !"PENDIENTE_VERIFICACION".equalsIgnoreCase(existenteOpt.get().getEstadoCuenta())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "El correo electrónico ya está registrado"));
        }

        Usuario usuario = existenteOpt.orElseGet(Usuario::new);
        usuario.setNombre(nuevoUsuario.getNombre().trim());
        usuario.setCorreo(correo);
        usuario.setContrasena(passwordEncoder.encode(nuevoUsuario.getContrasena()));
        usuario.setEdad(nuevoUsuario.getEdad());
        usuario.setNivelDeportivo(nuevoUsuario.getNivelDeportivo());
        usuario.setBiografia(nuevoUsuario.getBiografia());
        usuario.setFechaRegistro(LocalDateTime.now());
        usuario.setEstadoCuenta("PENDIENTE_VERIFICACION");
        if (nuevoUsuario.getRol() == null || nuevoUsuario.getRol().isEmpty()) {
            usuario.setRol("USUARIO");
        } else {
            usuario.setRol(nuevoUsuario.getRol());
        }

        Usuario guardado = repositorioUsuario.save(usuario);

        String codigo = String.format("%06d", random.nextInt(1_000_000));
        codigosVerificacion.put(correo, codigo);
        boolean enviado = servicioEmail.enviarCodigoVerificacion(correo, guardado.getNombre(), codigo);

        if (!enviado) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "No se pudo enviar el correo de verificación. Inténtalo de nuevo en unos minutos."));
        }

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("requiereVerificacion", true);
        respuesta.put("correo", guardado.getCorreo());
        respuesta.put("nombre", guardado.getNombre());
        respuesta.put("correoEnviado", true);

        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @PostMapping("/verificar")
    public ResponseEntity<?> verificarCuenta(@RequestBody Map<String, String> datos) {
        String correo = datos.getOrDefault("correo", "").trim().toLowerCase();
        String codigo = datos.getOrDefault("codigo", "").trim();

        Optional<Usuario> usuarioOpt = repositorioUsuario.findByCorreo(correo);
        if (usuarioOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "No existe ninguna solicitud de registro para este correo"));
        }

        String codigoEsperado = codigosVerificacion.get(correo);
        if (codigoEsperado == null || !codigoEsperado.equals(codigo)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "El código introducido no es válido"));
        }

        Usuario usuario = usuarioOpt.get();
        usuario.setEstadoCuenta("ACTIVA");
        repositorioUsuario.save(usuario);
        codigosVerificacion.remove(correo);

        String token = jwtUtil.generarToken(usuario.getCorreo());

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("token", token);
        respuesta.put("usuarioId", usuario.getId());
        respuesta.put("nombre", usuario.getNombre());
        respuesta.put("correo", usuario.getCorreo());
        respuesta.put("estadoCuenta", usuario.getEstadoCuenta());

        return ResponseEntity.ok(respuesta);
    }

    @PostMapping("/reenviar-codigo")
    public ResponseEntity<?> reenviarCodigo(@RequestBody Map<String, String> datos) {
        String correo = datos.getOrDefault("correo", "").trim().toLowerCase();
        Optional<Usuario> usuarioOpt = repositorioUsuario.findByCorreo(correo);
        if (usuarioOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Correo no encontrado"));
        }

        String codigo = String.format("%06d", random.nextInt(1_000_000));
        codigosVerificacion.put(correo, codigo);
        boolean enviado = servicioEmail.enviarCodigoVerificacion(correo, usuarioOpt.get().getNombre(), codigo);

        if (!enviado) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "No se pudo reenviar el correo de verificación."));
        }

        return ResponseEntity.ok(Map.of("mensaje", "Nuevo código enviado a tu correo electrónico"));
    }

    @PostMapping("/recuperar")
    public ResponseEntity<?> recuperarContrasena(@RequestBody Map<String, String> datos) {
        String correo = datos.getOrDefault("correo", "").trim().toLowerCase();
        Optional<Usuario> usuarioOpt = repositorioUsuario.findByCorreo(correo);
        if (usuarioOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "No existe ninguna cuenta asociada a ese correo"));
        }

        Usuario usuario = usuarioOpt.get();
        String claveTemporal = "DeportEA" + String.format("%04d", random.nextInt(10_000));
        usuario.setContrasena(passwordEncoder.encode(claveTemporal));
        if ("PENDIENTE_VERIFICACION".equalsIgnoreCase(usuario.getEstadoCuenta())) {
            usuario.setEstadoCuenta("ACTIVA");
        }
        repositorioUsuario.save(usuario);

        boolean enviado = servicioEmail.enviarRecuperacionContrasena(correo, usuario.getNombre(), claveTemporal);
        if (!enviado) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "No se pudo enviar el correo de recuperación."));
        }

        return ResponseEntity.ok(Map.of("mensaje", "Hemos enviado una contraseña temporal a tu correo electrónico"));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credenciales) {
        String correo = credenciales.getOrDefault("correo", "").trim().toLowerCase();
        String contrasena = credenciales.get("contrasena");

        Optional<Usuario> usuarioOpt = repositorioUsuario.findByCorreo(correo);
        if (usuarioOpt.isEmpty() || !passwordEncoder.matches(contrasena, usuarioOpt.get().getContrasena())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Correo o contraseña incorrectos"));
        }

        Usuario usuario = usuarioOpt.get();
        if ("PENDIENTE_VERIFICACION".equalsIgnoreCase(usuario.getEstadoCuenta())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Debes verificar tu cuenta con el código enviado a tu correo antes de entrar"));
        }
        if ("BLOQUEADA".equalsIgnoreCase(usuario.getEstadoCuenta()) || "ELIMINADA".equalsIgnoreCase(usuario.getEstadoCuenta())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Esta cuenta ha sido deshabilitada o eliminada"));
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