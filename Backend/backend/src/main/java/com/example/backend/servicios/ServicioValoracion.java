package com.example.backend.servicios;

import com.example.backend.entidades.Evento;
import com.example.backend.entidades.Reserva;
import com.example.backend.entidades.Usuario;
import com.example.backend.entidades.Valoracion;
import com.example.backend.repositorios.RepositorioEvento;
import com.example.backend.repositorios.RepositorioReserva;
import com.example.backend.repositorios.RepositorioUsuario;
import com.example.backend.repositorios.RepositorioValoracion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Servicio responsable del sistema de reputación (1 a 5 estrellas) y moderación
 * automática por acumulación de denuncias tras finalizar cada actividad.
 *
 * @see "RF8 Sistema de Valoración"
 * @see "RF11 Sistema de Denuncias y Moderación"
 * @see "RN6 Valoraciones a Posteriori"
 * @see "RN8 Política de Exclusión"
 * @see "RN11 Validación de Participación Real en Valoraciones"
 */
@Service
public class ServicioValoracion {

    private static final ZoneId ZONA_HORARIA = ZoneId.of("Europe/Madrid");

    @Autowired
    private RepositorioValoracion repositorioValoracion;

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @Autowired
    private RepositorioEvento repositorioEvento;

    @Autowired
    private RepositorioReserva repositorioReserva;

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

    /**
     * Registra una valoración o denuncia post-evento verificando que el evento haya terminado,
     * que no exista valoración previa y que tanto evaluador como evaluado hayan participado
     * realmente en dicho encuentro (como organizador o con reserva ACTIVA).
     *
     * @param correoEvaluador correo del usuario autenticado que emite la puntuación
     * @param evaluadoId      identificador del participante u organizador valorado
     * @param eventoId        identificador del evento concluido
     * @param puntuacion      nota entre 1 y 5 estrellas
     * @param nota            comentario opcional o motivo de denuncia
     * @param esDenuncia      indica si se marca denuncia formal
     * @return valoración persistida
     */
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

        // RN 11: Comprobar que quien valora participó realmente en el evento
        boolean evaluadorParticipo = haParticipadoEnEvento(evaluador.getId(), evento);
        if (!evaluadorParticipo) {
            throw new RuntimeException("Solo puedes valorar o denunciar si has participado en este evento o lo has organizado");
        }

        // RN 11: Comprobar que el usuario valorado también participó realmente en el evento
        boolean evaluadoParticipo = haParticipadoEnEvento(evaluado.getId(), evento);
        if (!evaluadoParticipo) {
            throw new RuntimeException("Solo puedes valorar o denunciar a usuarios que hayan participado activamente en este evento");
        }

        // RN 6: Solo se habilita tras concluir el evento en hora peninsular
        LocalDateTime ahoraMadrid = LocalDateTime.now(ZONA_HORARIA);
        int duracionMin = evento.getDuracion() != null ? evento.getDuracion() : 0;
        LocalDateTime finEvento = evento.getFechaEvento().plusMinutes(duracionMin);
        if (!"COMPLETADO".equalsIgnoreCase(evento.getEstado()) && ahoraMadrid.isBefore(finEvento)) {
            throw new RuntimeException("Solo puedes valorar a los participantes una vez haya finalizado el evento");
        }

        // RN 6: Impedir doble valoración al mismo compañero en el mismo evento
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

        // RN 8: Segunda denuncia en eventos distintos pasa la cuenta a EN_REVISION y libera plazas futuras
        if (denunciaActiva) {
            long denunciasDistintas = repositorioValoracion.contarDenunciasDistintas(evaluado.getId());
            if (denunciasDistintas >= 2 && "ACTIVA".equalsIgnoreCase(evaluado.getEstadoCuenta())) {
                evaluado.setEstadoCuenta("EN_REVISION");
                repositorioUsuario.save(evaluado);

                List<Reserva> reservasUsuario = repositorioReserva.findByUsuarioId(evaluado.getId());
                for (Reserva r : reservasUsuario) {
                    String est = r.getEstado();
                    if ("ACTIVA".equalsIgnoreCase(est) || "PENDIENTE".equalsIgnoreCase(est)) {
                        r.setEstado("CANCELADA");
                        repositorioReserva.save(r);
                        if ("ACTIVA".equalsIgnoreCase(est)
                                && r.getEvento() != null
                                && "ACTIVO".equalsIgnoreCase(r.getEvento().getEstado())
                                && r.getEvento().getFechaEvento() != null
                                && r.getEvento().getFechaEvento().isAfter(ahoraMadrid)) {
                            repositorioEvento.incrementarVacante(r.getEvento().getId());
                        }
                    }
                }
            }
        }

        return guardada;
    }

    /**
     * Determina si un usuario formó parte real del evento como organizador o asistente confirmado.
     */
    private boolean haParticipadoEnEvento(Long usuarioId, Evento evento) {
        if (evento.getOrganizador() != null && evento.getOrganizador().getId().equals(usuarioId)) {
            return true;
        }
        return repositorioReserva.findByUsuarioIdAndEventoId(usuarioId, evento.getId())
                .map(r -> "ACTIVA".equalsIgnoreCase(r.getEstado()))
                .orElse(false);
    }
}