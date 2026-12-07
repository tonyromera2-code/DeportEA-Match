package com.example.backend.repositorios;

import com.example.backend.entidades.Amistad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RepositorioAmistad extends JpaRepository<Amistad, Long> {

    @Query("SELECT a FROM Amistad a WHERE (a.solicitante.id = :u1 AND a.receptor.id = :u2) OR (a.solicitante.id = :u2 AND a.receptor.id = :u1)")
    Optional<Amistad> buscarRelacionEntre(@Param("u1") Long u1, @Param("u2") Long u2);

    List<Amistad> findByReceptorIdAndEstado(Long receptorId, String estado);

    List<Amistad> findBySolicitanteIdAndEstado(Long solicitanteId, String estado);

    @Query("SELECT a FROM Amistad a WHERE (a.solicitante.id = :uid OR a.receptor.id = :uid) AND a.estado = 'ACEPTADA'")
    List<Amistad> buscarAmigosAceptados(@Param("uid") Long uid);
}