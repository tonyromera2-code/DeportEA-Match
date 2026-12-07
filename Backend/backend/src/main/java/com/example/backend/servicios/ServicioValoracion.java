package com.example.backend.servicios;

import com.example.backend.entidades.Evento;
import com.example.backend.entidades.Usuario;
import com.example.backend.entidades.Valoracion;
import com.example.backend.repositorios.RepositorioEvento;
import com.example.backend.repositorios.RepositorioUsuario;
import com.example.backend.repositorios.RepositorioValoracion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
public class ServicioValoracion {

    private static final ZoneId ZONA_HORARIA = ZoneId.of("Europe/Madrid");

    @Autowired
    private RepositorioValoracion repositorioValoracion;

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @Autowired
    private RepositorioEvento repositorioEvento;

    // --- 1. MÉTODOS CRUD BÁSICOS ---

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

    // --- 2. BÚSQUEDAS AVANZADAS ---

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

    // --- 3. VALORAR Y DENUNCIAR CON REGLAS DE NEGOCIO (RF 8, RF 11, RN 6, RN 8, CU 07) ---

    @Transactional
    public Valoracion emitirValoracion(String correoEvaluador, Long evaluadoId, Long eventoId,
                                       Integer puntuacion, String nota, Boolean esDenuncia) {
        Usuario evaluador = repositorioUsuario.findByCorreo(correoEvaluador)
                .orElseThrow(() -> new RuntimeException("Usuario evaluador no encontrado"));

        Usuario evaluado = repositorioUsuario.findById(evaluadoId)
                .orElseThrow(() -> new RuntimeException("Usuario evaluado no encontrado"));

        Evento evento = repositorioEvento.findById(eventoId)
                .orElseThrow(() -> new RuntimeException("Evento no encontrado"));

        if (evaluador.getId().equals(evaluado.getId())) {
            throw new RuntimeException("No puedes valorarte a ti mismo");
        }

        // RN 6: Solo se puede valorar una vez finalizado el evento según la hora oficial de España
        LocalDateTime ahoraMadrid = LocalDateTime.now(ZONA_HORARIA);
        int duracionMin = evento.getDuracion() != null ? evento.getDuracion() : 0;
        LocalDateTime finEvento = evento.getFechaEvento().plusMinutes(duracionMin);
        if (!"COMPLETADO".equalsIgnoreCase(evento.getEstado()) && ahoraMadrid.isBefore(finEvento)) {
            throw new RuntimeException("Solo puedes valorar a los participantes una vez haya finalizado el evento");
        }

        // RN 6: Impedir doble valoración al mismo usuario en el mismo evento
        if (repositorioValoracion.existsByEvaluadorIdAndEvaluadoIdAndEventoId(evaluador.getId(), evaluado.getId(), eventoId)) {
            throw new RuntimeException("Ya has valorado a este usuario en este evento");
        }

        if (puntuacion == null || puntuacion < 1 || puntuacion > 5) {
            throw new RuntimeException("La puntuación debe estar entre 1 y 5 estrellas");
        }

        boolean denunciaActiva = Boolean.TRUE.equals(esDenuncia);

        Valoracion valoracion = new Valoracion();
        valoracion.setEvaluador(evaluador);
        valoracion.setEvaluado(evaluado);
        valoracion.setEvento(evento);
        valoracion.setPuntuacion(puntuacion);
        valoracion.setNota(nota);
        valoracion.setEsDenuncia(denunciaActiva);
        valoracion.setFechaValoracion(ahoraMadrid);

        Valoracion guardada = repositorioValoracion.save(valoracion);

        // RN 8: Si acumula 2 denuncias en eventos distintos, pasa a estado "EN_REVISION"
        if (denunciaActiva) {
            long denunciasDistintas = repositorioValoracion.contarDenunciasDistintas(evaluado.getId());
            if (denunciasDistintas >= 2 && "ACTIVA".equalsIgnoreCase(evaluado.getEstadoCuenta())) {
                evaluado.setEstadoCuenta("EN_REVISION");
                repositorioUsuario.save(evaluado);
            }
        }

        return guardada;
    }
}