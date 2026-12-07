package com.example.backend.repositorios;

import com.example.backend.entidades.Amistad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para consultar relaciones de amistad y solicitudes pendientes en ambos sentidos.
 *
 * @see "RF12 Red Social de Deportistas y Gestión de Amistades"
 */
public interface RepositorioAmistad extends JpaRepository<Amistad, Long> {

    /**
     * Busca si existe una relación de amistad entre dos usuarios sin importar quién inició la petición.
     *
     * @param u1 identificador del primer usuario
     * @param u2 identificador del segundo usuario
     * @return {@link Optional} con la relación si existe
     */
    @Query("SELECT a FROM Amistad a WHERE (a.solicitante.id = :u1 AND a.receptor.id = :u2) OR (a.solicitante.id = :u2 AND a.receptor.id = :u1)")
    Optional<Amistad> buscarRelacionEntre(@Param("u1") Long u1, @Param("u2") Long u2);

    List<Amistad> findByReceptorIdAndEstado(Long receptorId, String estado);

    List<Amistad> findBySolicitanteIdAndEstado(Long solicitanteId, String estado);

    /**
     * Devuelve todas las amistades aceptadas de un usuario tanto si fue solicitante como receptor.
     *
     * @param uid identificador del usuario
     * @return lista de relaciones en estado ACEPTADA
     */
    @Query("SELECT a FROM Amistad a WHERE (a.solicitante.id = :uid OR a.receptor.id = :uid) AND a.estado = 'ACEPTADA'")
    List<Amistad> buscarAmigosAceptados(@Param("uid") Long uid);
}