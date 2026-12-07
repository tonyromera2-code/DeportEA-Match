package com.example.backend.entidades;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad JPA que representa a un usuario registrado en DeportEA Match.
 * Centraliza tanto sus credenciales de acceso como su perfil socio-deportivo
 * y el estado administrativo de su cuenta.
 *
 * @see "OET2 Persistencia Relacional"
 * @see "RF1 Registro y autenticación"
 * @see "RF2 Gestión de Perfil"
 * @see "RNF2 Seguridad y Privacidad (BCrypt)"
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, unique = true, length = 150)
    private String correo;

    // Nunca devolvemos el hash de la contraseña en las respuestas JSON
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(nullable = false, length = 255)
    private String contrasena;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String biografia;

    @Column(name = "nivel_deportivo", length = 50)
    private String nivelDeportivo;

    @Column(name = "edad")
    private Integer edad;

    @Column(nullable = false, length = 50)
    private String rol;

    // Se omite en la serialización estándar y se envía codificada en Base64 cuando toca
    @JsonIgnore
    @Lob
    @Column(name = "foto_perfil", columnDefinition = "LONGBLOB")
    private byte[] fotoPerfil;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    // Estados posibles: PENDIENTE_VERIFICACION, ACTIVA, EN_REVISION, BLOQUEADA
    @Column(name = "estado_cuenta")
    private String estadoCuenta = "ACTIVA";

    /**
     * Constructor vacío requerido por JPA/Hibernate.
     */
    public Usuario() {
    }

    /**
     * Crea una instancia completa de usuario con sus datos socio-deportivos.
     *
     * @param nombre         nombre público del deportista
     * @param correo         dirección de correo electrónico única
     * @param contrasena     contraseña cifrada con BCrypt
     * @param biografia      descripción personal y desglose de deportes practicados
     * @param nivelDeportivo nivel medio calculado (Principiante, Intermedio, Avanzado)
     * @param edad           edad del usuario
     * @param rol            rol dentro de la plataforma (por defecto USUARIO)
     * @param fotoPerfil     imagen de perfil almacenada como array de bytes (LOB)
     */
    public Usuario(String nombre, String correo, String contrasena, String biografia, String nivelDeportivo, Integer edad, String rol, byte[] fotoPerfil) {
        this.nombre = nombre;
        this.correo = correo;
        this.contrasena = contrasena;
        this.biografia = biografia;
        this.nivelDeportivo = nivelDeportivo;
        this.edad = edad;
        this.rol = rol;
        this.estadoCuenta = "ACTIVA";
        this.fotoPerfil = fotoPerfil;
        this.fechaRegistro = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }

    public String getBiografia() { return biografia; }
    public void setBiografia(String biografia) { this.biografia = biografia; }

    public String getNivelDeportivo() { return nivelDeportivo; }
    public void setNivelDeportivo(String nivelDeportivo) { this.nivelDeportivo = nivelDeportivo; }

    public Integer getEdad() { return edad; }
    public void setEdad(Integer edad) { this.edad = edad; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public byte[] getFotoPerfil() { return fotoPerfil; }
    public void setFotoPerfil(byte[] fotoPerfil) { this.fotoPerfil = fotoPerfil; }

    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    public String getEstadoCuenta() { return estadoCuenta; }
    public void setEstadoCuenta(String estadoCuenta) { this.estadoCuenta = estadoCuenta; }
}