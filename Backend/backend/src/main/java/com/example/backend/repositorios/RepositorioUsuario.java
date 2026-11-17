package com.example.backend.repositorios;

import com.example.backend.entidades.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RepositorioUsuario extends JpaRepository<Usuario, Long> {

    // Buscar usuario por correo (para login y registro)
    Optional<Usuario> findByCorreo(String correo);

    // Comprobar si un correo ya existe antes de registrar (CU 01)
    boolean existsByCorreo(String correo);

    // Buscar usuarios por nombre (o parte del nombre)
    List<Usuario> findByNombreContainingIgnoreCase(String nombre);

    // Buscar usuarios según su nivel deportivo
    List<Usuario> findByNivelDeportivo(String nivelDeportivo);

    // Buscar usuarios por una edad exacta
    List<Usuario> findByEdad(Integer edad);

    // Buscar usuarios dentro de un rango de edad (ej: de 18 a 35 años)
    List<Usuario> findByEdadBetween(Integer edadMin, Integer edadMax);

    // Buscar usuarios por rol (ej: "USUARIO", "ADMIN")
    List<Usuario> findByRol(String rol);
}