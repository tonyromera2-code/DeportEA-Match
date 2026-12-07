package com.example.backend.entidades;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad JPA intermedia que vincula a un usuario participante con un evento.
 * Incorpora una restricción de unicidad sobre (id_usuario, id_evento) para impedir
 * solicitudes duplicadas y soporta el flujo de aprobación por el organizador.
 *
 * @see "OET2 Persistencia Relacional"
 * @see "RF5 Gestión de Reservas"
 * @see "RN9 Admisión por el Organizador"
 */
@Entity
@Table(
        name = "reservas",
        uniqueConstraints = @UniqueConstraint(columnNames = {"id_usuario", "id_evento"})
)
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Estados posibles: PENDIENTE, ACTIVA, RECHAZADA, CANCELADA
    @Column(nullable = false, length = 50)
    private String estado;

    @Column(name = "fecha_reserva", nullable = false)
    private LocalDateTime fechaReserva = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_evento", nullable = false)
    private Evento evento;

    /**
     * Constructor vacío obligatorio para JPA/Hibernate.
     */
    public Reserva() {
    }

    /**
     * Crea una reserva asociando un usuario a un evento concreto.
     *
     * @param estado  estado inicial de la inscripción
     * @param usuario deportista que solicita la plaza
     * @param evento  actividad seleccionada
     */
    public Reserva(String estado, Usuario usuario, Evento evento) {
        this.estado = estado;
        this.usuario = usuario;
        this.evento = evento;
        this.fechaReserva = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public LocalDateTime getFechaReserva() { return fechaReserva; }
    public void setFechaReserva(LocalDateTime fechaReserva) { this.fechaReserva = fechaReserva; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
}