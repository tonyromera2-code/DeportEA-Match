package com.example.backend.entidades;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "valoraciones",
        uniqueConstraints = @UniqueConstraint(columnNames = {"id_evaluador", "id_evaluado", "id_evento"})
)
public class Valoracion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer puntuacion; // De 1 a 5 estrellas

    @Lob
    @Column(columnDefinition = "TEXT")
    private String nota; // Reseña o motivo de denuncia

    @Column(name = "fecha_valoracion", nullable = false)
    private LocalDateTime fechaValoracion = LocalDateTime.now();

    @Column(name = "es_denuncia")
    private Boolean esDenuncia = false;

    // Usuario que emite la valoración
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_evaluador", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Usuario evaluador;

    // Usuario que recibe la valoración
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_evaluado", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Usuario evaluado;

    // Evento en el cual se realiza la valoración
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_evento", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Evento evento;

    // Constructor vacío obligatorio por JPA
    public Valoracion() {
    }

    // Constructor principal
    public Valoracion(Integer puntuacion, String nota, Usuario evaluador, Usuario evaluado, Evento evento) {
        this.puntuacion = puntuacion;
        this.nota = nota;
        this.evaluador = evaluador;
        this.evaluado = evaluado;
        this.evento = evento;
        this.fechaValoracion = LocalDateTime.now();
    }

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getPuntuacion() { return puntuacion; }
    public void setPuntuacion(Integer puntuacion) { this.puntuacion = puntuacion; }

    public String getNota() { return nota; }
    public void setNota(String nota) { this.nota = nota; }

    public LocalDateTime getFechaValoracion() { return fechaValoracion; }
    public void setFechaValoracion(LocalDateTime fechaValoracion) { this.fechaValoracion = fechaValoracion; }

    public Boolean getEsDenuncia() { return esDenuncia; }
    public void setEsDenuncia(Boolean esDenuncia) { this.esDenuncia = esDenuncia; }

    public Usuario getEvaluador() { return evaluador; }
    public void setEvaluador(Usuario evaluador) { this.evaluador = evaluador; }

    public Usuario getEvaluado() { return evaluado; }
    public void setEvaluado(Usuario evaluado) { this.evaluado = evaluado; }

    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
}