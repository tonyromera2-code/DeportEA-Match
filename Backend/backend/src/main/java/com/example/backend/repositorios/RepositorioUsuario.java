package com.example.backend.repositorios;

import com.example.backend.entidades.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para operaciones de acceso a datos sobre la tabla {@code usuarios}.
 *
 * @see "OET2 Persistencia Relacional"
 * @see "RF1 Registro y autenticación"
 */
@Repository
public interface RepositorioUsuario extends JpaRepository<Usuario, Long> {

    /**
     * Localiza un usuario por su correo electrónico exacto.
     *
     * @param correo correo electrónico del usuario
     * @return {@link Optional} con el usuario si existe
     */
    Optional<Usuario> findByCorreo(String correo);

    /**
     * Comprueba si ya existe una cuenta registrada con ese correo (CU 01).
     *
     * @param correo correo a comprobar
     * @return {@code true} si ya está dado de alta
     */
    boolean existsByCorreo(String correo);

    List<Usuario> findByNombreContainingIgnoreCase(String nombre);

    List<Usuario> findByNivelDeportivo(String nivelDeportivo);

    List<Usuario> findByEdad(Integer edad);

    List<Usuario> findByEdadBetween(Integer edadMin, Integer edadMax);

    List<Usuario> findByRol(String rol);
}