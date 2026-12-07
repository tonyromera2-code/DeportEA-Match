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

/**
 * Controlador REST encargado de los procesos públicos de autenticación:
 * registro con validación defensiva, verificación por correo electrónico mediante
 * código de 6 dígitos, recuperación de contraseña e inicio de sesión con JWT.
 *
 * @see "RF1 Registro y autenticación"
 * @see "RNF2 Seguridad y Privacidad"
 * @see "RN10 Verificación de Cuenta por Correo Electrónico"
 * @see "CU01 Registro e Inicio de Sesión"
 */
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

    // Almacén temporal en memoria para vincular cada correo con su OTP de 6 dígitos
    private final Map<String, String> codigosVerificacion = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    /**
     * Da de alta un nuevo usuario en estado {@code PENDIENTE_VERIFICACION} y envía el código
     * de activación a su correo electrónico. Incluye validación defensiva para devolver un
     * 400 Bad Request limpio ante peticiones incompletas (RF 1 / RNF 2 / RN 10).
     *
     * @param nuevoUsuario datos recibidos en el cuerpo JSON
     * @return respuesta HTTP 201 si se creó y envió el código, o 400/503 en caso de error
     */
    @PostMapping("/registro")
    public ResponseEntity<?> registrar(@RequestBody(required = false) Usuario nuevoUsuario) {
        if (nuevoUsuario == null
                || nuevoUsuario.getNombre() == null || nuevoUsuario.getNombre().isBlank()
                || nuevoUsuario.getCorreo() == null || nuevoUsuario.getCorreo().isBlank()
                || nuevoUsuario.getContrasena() == null || nuevoUsuario.getContrasena().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "El nombre, el correo electrónico y la contraseña son obligatorios"));
        }

        if (nuevoUsuario.getContrasena().length() < 6) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "La contraseña debe tener al menos 6 caracteres"));
        }

        String correo = nuevoUsuario.getCorreo().trim().toLowerCase();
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
        if (nuevoUsuario.getRol() == null || nuevoUsuario.getRol().isBlank()) {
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

    /**
     * Valida el código de 6 dígitos enviado al correo electrónico, activa la cuenta
     * y devuelve el token JWT para iniciar sesión automáticamente (RF 1 / RN 10).
     *
     * @param datos mapa con {@code correo} y {@code codigo}
     * @return token JWT y datos de sesión del usuario activado
     */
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

    /**
     * Genera y reenvía un nuevo código de verificación de 6 dígitos al correo indicado (RF 1).
     *
     * @param datos mapa con la clave {@code correo}
     * @return confirmación del envío
     */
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

    /**
     * Restablece la contraseña generando una clave temporal cifrada con BCrypt y enviándola
     * al correo del usuario (RF 1).
     *
     * @param datos mapa con el correo registrado
     * @return mensaje confirmando el envío
     */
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

    /**
     * Autentica las credenciales del usuario verificando el hash BCrypt y el estado de su cuenta
     * antes de emitir un token JWT válido por 24 horas (RF 1 / RNF 2 / RN 8 / RN 10).
     *
     * @param credenciales mapa con {@code correo} y {@code contrasena}
     * @return token JWT y datos básicos del perfil, o error 400/401/403
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody(required = false) Map<String, String> credenciales) {
        if (credenciales == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Debes introducir correo y contraseña"));
        }
        String correo = credenciales.getOrDefault("correo", "").trim().toLowerCase();
        String contrasena = credenciales.get("contrasena");

        if (correo.isEmpty() || contrasena == null || contrasena.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Debes introducir correo y contraseña"));
        }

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
        if ("EN_REVISION".equalsIgnoreCase(usuario.getEstadoCuenta())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Tu cuenta se encuentra en revisión por acumulación de denuncias y el acceso está temporalmente suspendido"));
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