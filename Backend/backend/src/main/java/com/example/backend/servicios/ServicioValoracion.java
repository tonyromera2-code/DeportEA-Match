package com.example.backend.servicios;

import com.example.backend.entidades.Valoracion;
import com.example.backend.repositorios.RepositorioValoracion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ServicioValoracion {

    @Autowired
    private RepositorioValoracion repositorioValoracion;

    // --- CRUD BÁSICO ---
    public List<Valoracion> listarValoraciones() {
        return repositorioValoracion.findAll();
    }

    public Optional<Valoracion> buscarPorId(Long id) {
        return repositorioValoracion.findById(id);
    }

    public Valoracion guardarValoracion(Valoracion valoracion) {
        return repositorioValoracion.save(valoracion);
    }

    public void eliminarValoracion(Long id) {
        repositorioValoracion.deleteById(id);
    }

    // --- BÚSQUEDAS AVANZADAS ---
    public List<Valoracion> buscarPorEvaluado(Long evaluadoId) {
        return repositorioValoracion.findByEvaluadoId(evaluadoId);
    }

    public List<Valoracion> buscarPorEvaluador(Long evaluadorId) {
        return repositorioValoracion.findByEvaluadorId(evaluadorId);
    }

    public List<Valoracion> buscarPorEvento(Long eventoId) {
        return repositorioValoracion.findByEventoId(eventoId);
    }

    public List<Valoracion> buscarPorPuntuacion(Integer puntuacion) {
        return repositorioValoracion.findByPuntuacion(puntuacion);
    }
}