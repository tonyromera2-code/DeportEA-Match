package com.example.backend.repositorios;

import com.example.backend.entidades.MensajeAmigo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * Repositorio JPA para los mensajes escritos en el muro personal de un usuario.
 *
 * @see "RF13 Muro Social Privado entre Amigos"
 */
public interface RepositorioMensajeAmigo extends JpaRepository<MensajeAmigo, Long> {

    List<MensajeAmigo> findByDestinatarioIdOrderByFechaAsc(Long destinatarioId);
}