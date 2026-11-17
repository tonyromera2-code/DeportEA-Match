package com.example.backend.entidades;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "eventos")
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 100)
    private String actividad;

    @Column(name = "nivel_exigido", length = 50)
    private String nivelExigido;

    @Column(nullable = false)
    private Integer vacantes;

    @Column(nullable = false, length = 200)
    private String ubicacion;

    @Column(name = "fecha_evento", nullable = false)
    private LocalDateTime fechaEvento;

    @Column(nullable = false)
    private Integer duracion; // Duración estimada en minutos

    @Column(nullable = false, length = 50)
    private String estado; // ACTIVO, COMPLETADO, CANCELADO

    @Column(name = "aviso_cambio")
    private String avisoCambio;

    // Relación Many-to-One: Un evento es organizado por un único usuario
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_organizador", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Usuario organizador;

    // Constructor vacío obligatorio por JPA/Hibernate
    public Evento() {
    }

    // Constructor con parámetros principales
    public Evento(String titulo, String actividad, String nivelExigido, Integer vacantes, String ubicacion, LocalDateTime fechaEvento, Integer duracion, String estado, Usuario organizador) {
        this.titulo = titulo;
        this.actividad = actividad;
        this.nivelExigido = nivelExigido;
        this.vacantes = vacantes;
        this.ubicacion = ubicacion;
        this.fechaEvento = fechaEvento;
        this.duracion = duracion;
        this.estado = estado;
        this.organizador = organizador;
    }

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getActividad() { return actividad; }
    public void setActividad(String actividad) { this.actividad = actividad; }

    public String getNivelExigido() { return nivelExigido; }
    public void setNivelExigido(String nivelExigido) { this.nivelExigido = nivelExigido; }

    public Integer getVacantes() { return vacantes; }
    public void setVacantes(Integer vacantes) { this.vacantes = vacantes; }

    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }

    public LocalDateTime getFechaEvento() { return fechaEvento; }
    public void setFechaEvento(LocalDateTime fechaEvento) { this.fechaEvento = fechaEvento; }

    public Integer getDuracion() { return duracion; }
    public void setDuracion(Integer duracion) { this.duracion = duracion; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getAvisoCambio() { return avisoCambio; }
    public void setAvisoCambio(String avisoCambio) { this.avisoCambio = avisoCambio; }

    public Usuario getOrganizador() { return organizador; }
    public void setOrganizador(Usuario organizador) { this.organizador = organizador; }
}