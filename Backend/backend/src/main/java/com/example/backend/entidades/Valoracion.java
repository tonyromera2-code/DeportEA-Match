package com.example.backend.entidades;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad JPA que registra la puntuación (1 a 5 estrellas) y posibles denuncias
 * emitidas entre participantes tras finalizar un evento.
 * La clave única compuesta (id_evaluador, id_evaluado, id_evento) evita valoraciones repetidas.
 *
 * @see "OET2 Persistencia Relacional"
 * @see "RF8 Sistema de Valoración"
 * @see "RF11 Sistema de Denuncias y Moderación"
 * @see "RN6 Valoraciones a Posteriori"
 */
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
    private Integer puntuacion; // Escala de 1 a 5 estrellas

    @Lob
    @Column(columnDefinition = "TEXT")
    private String nota; // Reseña del compromiso o motivo de la denuncia

    @Column(name = "fecha_valoracion", nullable = false)
    private LocalDateTime fechaValoracion = LocalDateTime.now();

    @Column(name = "es_denuncia")
    private Boolean esDenuncia = false;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_evaluador", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Usuario evaluador;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_evaluado", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Usuario evaluado;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_evento", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Evento evento;

    /**
     * Constructor vacío obligatorio para JPA.
     */
    public Valoracion() {
    }

    /**
     * Crea una valoración post-evento entre dos asistentes.
     *
     * @param puntuacion estrellas asignadas (1 a 5)
     * @param nota       comentario opcional sobre el desempeño o asistencia
     * @param evaluador  usuario que emite la valoración
     * @param evaluado   usuario que recibe la valoración
     * @param evento     evento ya concluido en el que coincidieron
     */
    public Valoracion(Integer puntuacion, String nota, Usuario evaluador, Usuario evaluado, Evento evento) {
        this.puntuacion = puntuacion;
        this.nota = nota;
        this.evaluador = evaluador;
        this.evaluado = evaluado;
        this.evento = evento;
        this.fechaValoracion = LocalDateTime.now();
    }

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