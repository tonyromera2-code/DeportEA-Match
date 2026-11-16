package com.example.backend.servicios;

import com.example.backend.entidades.Usuario;
import com.example.backend.repositorios.RepositorioUsuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ServicioUsuario {

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    // --- 1. CRUD BÁSICO ---

    // Obtener todos los usuarios
    public List<Usuario> listarUsuarios() {
        return repositorioUsuario.findAll();
    }

    // Buscar usuario por ID
    public Optional<Usuario> buscarPorId(Long id) {
        return repositorioUsuario.findById(id);
    }

    // Guardar o actualizar un usuario (registro / edición de perfil)
    public Usuario guardarUsuario(Usuario usuario) {
        return repositorioUsuario.save(usuario);
    }

    // Eliminar un usuario por ID
    public void eliminarUsuario(Long id) {
        repositorioUsuario.deleteById(id);
    }


    // --- 2. BÚSQUEDAS AVANZADAS ---

    // Buscar por correo (fundamental para el login)
    public Optional<Usuario> buscarPorCorreo(String correo) {
        return repositorioUsuario.findByCorreo(correo);
    }

    // Buscar usuarios por nombre o parte de él (para el buscador de la app)
    public List<Usuario> buscarPorNombre(String nombre) {
        return repositorioUsuario.findByNombreContainingIgnoreCase(nombre);
    }

    // Buscar usuarios por nivel deportivo (ej: "Avanzado")
    public List<Usuario> buscarPorNivelDeportivo(String nivelDeportivo) {
        return repositorioUsuario.findByNivelDeportivo(nivelDeportivo);
    }

    // Buscar usuarios por una edad exacta
    public List<Usuario> buscarPorEdad(Integer edad) {
        return repositorioUsuario.findByEdad(edad);
    }

    // Buscar usuarios dentro de un rango de edad (ej: de 18 a 35 años)
    public List<Usuario> buscarPorRangoEdad(Integer edadMin, Integer edadMax) {
        return repositorioUsuario.findByEdadBetween(edadMin, edadMax);
    }

    // Buscar usuarios por rol (ej: "USER", "ADMIN")
    public List<Usuario> buscarPorRol(String rol) {
        return repositorioUsuario.findByRol(rol);
    }
}