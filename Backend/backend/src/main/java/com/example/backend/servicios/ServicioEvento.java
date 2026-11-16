package com.example.backend.servicios;

import com.example.backend.entidades.Evento;
import com.example.backend.repositorios.RepositorioEvento;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ServicioEvento {

    @Autowired
    private RepositorioEvento repositorioEvento;

    // --- 1. CRUD BÁSICO ---

    // Obtener todos los eventos
    public List<Evento> listarEventos() {
        return repositorioEvento.findAll();
    }

    // Buscar evento por ID
    public Optional<Evento> buscarPorId(Long id) {
        return repositorioEvento.findById(id);
    }

    // Guardar o actualizar un evento
    public Evento guardarEvento(Evento evento) {
        return repositorioEvento.save(evento);
    }

    // Eliminar un evento por ID
    public void eliminarEvento(Long id) {
        repositorioEvento.deleteById(id);
    }


    // --- 2. BÚSQUEDAS AVANZADAS ---

    // Buscar eventos según su estado (ej: "ACTIVO", "CANCELADO")
    public List<Evento> buscarPorEstado(String estado) {
        return repositorioEvento.findByEstado(estado);
    }

    // Buscar eventos por tipo de actividad (ej: "Fútbol", "Pádel")
    public List<Evento> buscarPorActividad(String actividad) {
        return repositorioEvento.findByActividad(actividad);
    }

    // Buscar eventos por ubicación o ciudad (sin importar mayúsculas/minúsculas)
    public List<Evento> buscarPorUbicacion(String ubicacion) {
        return repositorioEvento.findByUbicacionContainingIgnoreCase(ubicacion);
    }

    // Buscar eventos por nivel exigido (ej: "Intermedio")
    public List<Evento> buscarPorNivelExigido(String nivelExigido) {
        return repositorioEvento.findByNivelExigido(nivelExigido);
    }

    // Buscar eventos creados por un organizador específico
    public List<Evento> buscarPorOrganizador(Long organizadorId) {
        return repositorioEvento.findByOrganizadorId(organizadorId);
    }

    // Buscar próximos eventos disponibles (posteriores a la fecha actual)
    public List<Evento> buscarProximosEventos(LocalDateTime fechaActual) {
        return repositorioEvento.findByFechaEventoAfter(fechaActual);
    }
}