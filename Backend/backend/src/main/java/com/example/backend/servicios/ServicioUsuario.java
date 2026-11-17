package com.example.backend.servicios;

import com.example.backend.entidades.Evento;
import com.example.backend.entidades.Reserva;
import com.example.backend.entidades.Usuario;
import com.example.backend.entidades.Valoracion;
import com.example.backend.repositorios.RepositorioEvento;
import com.example.backend.repositorios.RepositorioReserva;
import com.example.backend.repositorios.RepositorioUsuario;
import com.example.backend.repositorios.RepositorioValoracion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ServicioUsuario {

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @Autowired
    private RepositorioEvento repositorioEvento;

    @Autowired
    private RepositorioReserva repositorioReserva;

    @Autowired
    private RepositorioValoracion repositorioValoracion;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // --- 1. MÉTODOS CRUD BÁSICOS ---

    public List<Usuario> listarUsuarios() {
        return repositorioUsuario.findAll();
    }

    public Optional<Usuario> buscarPorId(Long id) {
        return repositorioUsuario.findById(id);
    }

    public Usuario guardarUsuario(Usuario usuario) {
        if (usuario.getContrasena() != null && !usuario.getContrasena().startsWith("$2a$")) {
            usuario.setContrasena(passwordEncoder.encode(usuario.getContrasena()));
        }
        if (usuario.getFechaRegistro() == null) {
            usuario.setFechaRegistro(LocalDateTime.now());
        }
        if (usuario.getEstadoCuenta() == null || usuario.getEstadoCuenta().isEmpty()) {
            usuario.setEstadoCuenta("ACTIVA");
        }
        return repositorioUsuario.save(usuario);
    }

    public void eliminarUsuario(Long id) {
        repositorioUsuario.deleteById(id);
    }

    // --- 2. MÉTODOS DE BÚSQUEDAS AVANZADAS ---

    public Optional<Usuario> buscarPorCorreo(String correo) {
        return repositorioUsuario.findByCorreo(correo);
    }

    public List<Usuario> buscarPorNombre(String nombre) {
        return repositorioUsuario.findByNombreContainingIgnoreCase(nombre);
    }

    public List<Usuario> buscarPorNivelDeportivo(String nivelDeportivo) {
        return repositorioUsuario.findByNivelDeportivo(nivelDeportivo);
    }

    public List<Usuario> buscarPorEdad(Integer edad) {
        return repositorioUsuario.findByEdad(edad);
    }

    public List<Usuario> buscarPorRangoEdad(Integer min, Integer max) {
        return repositorioUsuario.findByEdadBetween(min, max);
    }

    public List<Usuario> buscarPorRol(String rol) {
        return repositorioUsuario.findByRol(rol);
    }

    // --- 3. MÉTODOS PARA PERFIL AUTENTICADO Y ESTADÍSTICAS (JWT - CU 02 / CU 08) ---

    public Map<String, Object> obtenerPerfilPorCorreo(String correo) {
        Usuario usuario = repositorioUsuario.findByCorreo(correo)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        return construirRespuestaPerfil(usuario);
    }

    public Map<String, Object> actualizarPerfil(String correo, Map<String, Object> datos) {
        Usuario usuario = repositorioUsuario.findByCorreo(correo)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (datos.containsKey("nombre") && datos.get("nombre") != null) {
            usuario.setNombre((String) datos.get("nombre"));
        }
        if (datos.containsKey("edad") && datos.get("edad") != null) {
            usuario.setEdad(Integer.valueOf(datos.get("edad").toString()));
        }
        if (datos.containsKey("biografia")) {
            usuario.setBiografia((String) datos.get("biografia"));
        }
        if (datos.containsKey("nivelDeportivo")) {
            usuario.setNivelDeportivo((String) datos.get("nivelDeportivo"));
        }
        if (datos.containsKey("fotoPerfilBase64") && datos.get("fotoPerfilBase64") != null) {
            String base64 = (String) datos.get("fotoPerfilBase64");
            if (!base64.isEmpty()) {
                usuario.setFotoPerfil(Base64.getDecoder().decode(base64));
            }
        }

        Usuario actualizado = repositorioUsuario.save(usuario);
        return construirRespuestaPerfil(actualizado);
    }

    public Map<String, Object> obtenerEstadisticas(String correo) {
        Usuario usuario = repositorioUsuario.findByCorreo(correo)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        List<Evento> creados = repositorioEvento.findByOrganizadorIdOrderByFechaEventoDesc(usuario.getId());
        List<Reserva> reservas = repositorioReserva.findByUsuarioId(usuario.getId());
        List<Valoracion> valoraciones = repositorioValoracion.findByEvaluadoId(usuario.getId());

        String mediaTexto = "Nuevo";
        if (!valoraciones.isEmpty()) {
            double suma = valoraciones.stream().mapToInt(Valoracion::getPuntuacion).sum();
            mediaTexto = String.format(Locale.US, "%.1f", suma / valoraciones.size());
        }

        List<String> notificaciones = new ArrayList<>();
        for (Reserva r : reservas) {
            String aviso = r.getEvento().getAvisoCambio();
            if (aviso != null && !aviso.isEmpty()) {
                notificaciones.add(r.getEvento().getTitulo() + ": " + aviso);
            }
        }

        Map<String, Object> resumen = new HashMap<>();
        resumen.put("eventosCreados", creados.size());
        resumen.put("eventosParticipados", reservas.size());
        resumen.put("valoracionMedia", mediaTexto);
        resumen.put("totalValoraciones", valoraciones.size());
        resumen.put("estadoCuenta", usuario.getEstadoCuenta());
        resumen.put("notificaciones", notificaciones);

        return resumen;
    }

    private Map<String, Object> construirRespuestaPerfil(Usuario usuario) {
        Map<String, Object> perfil = new HashMap<>();
        perfil.put("id", usuario.getId());
        perfil.put("nombre", usuario.getNombre());
        perfil.put("correo", usuario.getCorreo());
        perfil.put("edad", usuario.getEdad());
        perfil.put("biografia", usuario.getBiografia());
        perfil.put("nivelDeportivo", usuario.getNivelDeportivo());
        perfil.put("rol", usuario.getRol());
        perfil.put("estadoCuenta", usuario.getEstadoCuenta());
        perfil.put("fechaRegistro", usuario.getFechaRegistro());
        if (usuario.getFotoPerfil() != null) {
            perfil.put("fotoPerfilBase64", Base64.getEncoder().encodeToString(usuario.getFotoPerfil()));
        } else {
            perfil.put("fotoPerfilBase64", null);
        }
        return perfil;
    }
}