package com.example.backend.entidades;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad JPA que representa un mensaje publicado en el tablón interno de un evento.
 * Permite a organizador y participantes inscritos coordinar detalles de última hora.
 *
 * @see "OET2 Persistencia Relacional"
 * @see "RF7 Comunicación Interna"
 * @see "CU06 Publicar Comentario"
 */
@Entity
@Table(name = "comentarios")
public class Comentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String texto;

    @Column(name = "fecha_publicacion", nullable = false)
    private LocalDateTime fechaPublicacion = LocalDateTime.now();

    // Carga EAGER para que Jackson serialice siempre los datos básicos del autor
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    // Se ignora en JSON para evitar bucles de serialización al listar comentarios del evento
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_evento", nullable = false)
    private Evento evento;

    /**
     * Constructor vacío obligatorio para JPA.
     */
    public Comentario() {
    }

    /**
     * Crea un comentario nuevo vinculado a su autor y al evento correspondiente.
     *
     * @param texto   contenido del mensaje
     * @param usuario usuario que publica el mensaje
     * @param evento  evento al que pertenece el tablón
     */
    public Comentario(String texto, Usuario usuario, Evento evento) {
        this.texto = texto;
        this.usuario = usuario;
        this.evento = evento;
        this.fechaPublicacion = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }

    public LocalDateTime getFechaPublicacion() { return fechaPublicacion; }
    public void setFechaPublicacion(LocalDateTime fechaPublicacion) { this.fechaPublicacion = fechaPublicacion; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
}