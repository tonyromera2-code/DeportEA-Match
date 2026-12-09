package com.example.backend;

import com.example.backend.controladores.ControladorAuth;
import com.example.backend.entidades.Evento;
import com.example.backend.entidades.Reserva;
import com.example.backend.entidades.Usuario;
import com.example.backend.entidades.Valoracion;
import com.example.backend.repositorios.RepositorioEvento;
import com.example.backend.repositorios.RepositorioReserva;
import com.example.backend.repositorios.RepositorioUsuario;
import com.example.backend.repositorios.RepositorioValoracion;
import com.example.backend.seguridad.JwtUtil;
import com.example.backend.servicios.ServicioEmail;
import com.example.backend.servicios.ServicioEvento;
import com.example.backend.servicios.ServicioReserva;
import com.example.backend.servicios.ServicioValoracion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PruebasLogicaNegocioTest {

    @Mock
    private RepositorioUsuario repositorioUsuario;

    @Mock
    private RepositorioEvento repositorioEvento;

    @Mock
    private RepositorioReserva repositorioReserva;

    @Mock
    private RepositorioValoracion repositorioValoracion;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private ServicioEmail servicioEmail;

    @Spy
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @InjectMocks
    private ControladorAuth controladorAuth;

    @InjectMocks
    private ServicioEvento servicioEvento;

    @InjectMocks
    private ServicioReserva servicioReserva;

    @InjectMocks
    private ServicioValoracion servicioValoracion;

    @Test
    void test01_ContrasenaSeAlmacenaConHashBCrypt() {
        Usuario u = new Usuario();
        u.setNombre("Antonio");
        u.setCorreo("antonio@test.com");
        u.setContrasena("clave1234");
        u.setRol("USUARIO");

        when(repositorioUsuario.findByCorreo("antonio@test.com")).thenReturn(Optional.empty());
        when(repositorioUsuario.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(servicioEmail.enviarCodigoVerificacion(anyString(), anyString(), anyString())).thenReturn(true);

        controladorAuth.registrar(u);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repositorioUsuario).save(captor.capture());

        Usuario guardado = captor.getValue();
        assertNotEquals("clave1234", guardado.getContrasena());
        assertTrue(guardado.getContrasena().startsWith("$2a$"));
    }

    @Test
    void test02_NoPermiteCrearEventoEnFechaPasada() {
        Usuario organizador = new Usuario();
        organizador.setCorreo("org@test.com");
        organizador.setEstadoCuenta("ACTIVA");

        Evento eventoPasado = new Evento();
        eventoPasado.setTitulo("Partido ayer");
        eventoPasado.setFechaEvento(LocalDateTime.now().minusDays(1));
        eventoPasado.setVacantes(5);

        when(repositorioUsuario.findByCorreo("org@test.com")).thenReturn(Optional.of(organizador));

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                servicioEvento.crearEventoAutenticado("org@test.com", eventoPasado));

        assertTrue(ex.getMessage().contains("posterior"));
    }

    @Test
    void test03_SoloElOrganizadorPuedeModificarEvento_RN3() {
        Usuario creador = new Usuario();
        creador.setCorreo("creador@test.com");

        Evento evento = new Evento();
        evento.setId(1L);
        evento.setOrganizador(creador);

        when(repositorioEvento.findById(anyLong())).thenReturn(Optional.of(evento));


        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                servicioEvento.modificarEventoAutenticado(1L, "intruso@test.com", new Evento()));

        assertTrue(ex.getMessage().contains("No tienes permisos"));
    }

    @Test
    void test04_ImpideInscripcionSinPlazasDisponibles_RN1() {
        Usuario participante = new Usuario();
        participante.setId(2L);
        participante.setCorreo("jugador@test.com");
        participante.setEstadoCuenta("ACTIVA");

        Evento eventoLleno = new Evento();
        eventoLleno.setId(10L);
        eventoLleno.setEstado("ACTIVO");
        eventoLleno.setFechaEvento(LocalDateTime.now().plusDays(2));
        eventoLleno.setVacantes(0);

        when(repositorioUsuario.findByCorreo("jugador@test.com")).thenReturn(Optional.of(participante));
        when(repositorioEvento.findById(10L)).thenReturn(Optional.of(eventoLleno));

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                servicioReserva.inscribirseAEvento(10L, "jugador@test.com"));

        assertTrue(ex.getMessage().contains("No quedan plazas"));
    }

    @Test
    void test05_DosDenunciasDistintasCambianEstadoAEnRevision_RN8() {
        Usuario evaluador = new Usuario();
        evaluador.setId(1L);

        Usuario evaluado = new Usuario();
        evaluado.setId(2L);
        evaluado.setEstadoCuenta("ACTIVA");

        Evento eventoFinalizado = new Evento();
        eventoFinalizado.setId(5L);
        eventoFinalizado.setEstado("COMPLETADO");
        eventoFinalizado.setOrganizador(evaluador); // Participó como organizador
        eventoFinalizado.setFechaEvento(LocalDateTime.now().minusHours(3));
        eventoFinalizado.setDuracion(60);

        Reserva reservaEvaluado = new Reserva();
        reservaEvaluado.setEstado("ACTIVA"); // Participó con reserva activa

        when(repositorioUsuario.findByCorreo("eval@test.com")).thenReturn(Optional.of(evaluador));
        when(repositorioUsuario.findById(2L)).thenReturn(Optional.of(evaluado));
        when(repositorioEvento.findById(5L)).thenReturn(Optional.of(eventoFinalizado));
        when(repositorioReserva.findByUsuarioIdAndEventoId(2L, 5L)).thenReturn(Optional.of(reservaEvaluado));
        when(repositorioValoracion.existsByEvaluadorIdAndEvaluadoIdAndEventoId(1L, 2L, 5L)).thenReturn(false);
        when(repositorioValoracion.save(any(Valoracion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(repositorioValoracion.contarDenunciasDistintas(2L)).thenReturn(2L);

        servicioValoracion.emitirValoracion("eval@test.com", 2L, 5L, 1, "No se presentó", true);

        assertEquals("EN_REVISION", evaluado.getEstadoCuenta());
    }
}

