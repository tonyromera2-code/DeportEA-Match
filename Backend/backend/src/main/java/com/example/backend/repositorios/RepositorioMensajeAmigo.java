package com.example.backend.repositorios;

import com.example.backend.entidades.MensajeAmigo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RepositorioMensajeAmigo extends JpaRepository<MensajeAmigo, Long> {
    List<MensajeAmigo> findByDestinatarioIdOrderByFechaAsc(Long destinatarioId);
}