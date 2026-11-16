package com.example.backend.repositorios;

import com.example.backend.entidades.Valoracion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RepositorioValoracion extends JpaRepository<Valoracion, Long> {

    // Buscar todas las valoraciones que ha recibido un usuario (para mostrar en su perfil público)
    List<Valoracion> findByEvaluadoId(Long evaluadoId);

    // Buscar las valoraciones que ha emitido un usuario evaluador
    List<Valoracion> findByEvaluadorId(Long evaluadorId);

    // Buscar valoraciones asociadas a un evento en particular
    List<Valoracion> findByEventoId(Long eventoId);

    // NUEVO: Buscar valoraciones que tengan una puntuación exacta (ej: todas las de 5 estrellas)
    List<Valoracion> findByPuntuacion(Integer puntuacion);
}