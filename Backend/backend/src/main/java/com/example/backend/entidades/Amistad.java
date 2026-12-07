package com.example.backend.entidades;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad JPA que modela el vínculo de amistad entre dos deportistas de la plataforma.
 * Evita solicitudes duplicadas en el mismo sentido mediante restricción única en BD.
 *
 * @see "RF12 Red Social de Deportistas y Gestión de Amistades"
 */
@Entity
@Table(
        name = "amistades",
        uniqueConstraints = @UniqueConstraint(columnNames = {"id_solicitante", "id_receptor"})
)
public class Amistad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_solicitante", nullable = false)
    private Usuario solicitante;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_receptor", nullable = false)
    private Usuario receptor;

    // Estados posibles: PENDIENTE, ACEPTADA
    @Column(nullable = false, length = 30)
    private String estado = "PENDIENTE";

    @Column(name = "fecha_solicitud", nullable = false)
    private LocalDateTime fechaSolicitud = LocalDateTime.now();

    /**
     * Constructor vacío requerido por JPA.
     */
    public Amistad() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Usuario getSolicitante() { return solicitante; }
    public void setSolicitante(Usuario solicitante) { this.solicitante = solicitante; }

    public Usuario getReceptor() { return receptor; }
    public void setReceptor(Usuario receptor) { this.receptor = receptor; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDateTime fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
}
