package com.example.deporteamatchfrontend.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.example.deporteamatchfrontend.data.Evento
import com.example.deporteamatchfrontend.screen.auth.AuthViewModel
import com.example.deporteamatchfrontend.screen.auth.LoginScreen
import com.example.deporteamatchfrontend.screen.auth.RegistroScreen
import com.example.deporteamatchfrontend.screen.eventos.*
import com.example.deporteamatchfrontend.screen.perfil.PerfilScreen
import com.example.deporteamatchfrontend.screen.perfil.PerfilViewModel
import com.example.deporteamatchfrontend.screen.social.PerfilPublicoScreen
import com.example.deporteamatchfrontend.ui.components.DeportEABottomBar
import kotlinx.coroutines.delay

/**
 * Contenedor principal de navegación de DeportEA Match.
 * Separa el flujo público (Login y Registro) del flujo autenticado con barra inferior,
 * refresco periódico de notificaciones y navegación directa al pulsar un aviso.
 *
 * @see "OET4 Interfaz Gráfica Nativa"
 * @see "RF1 Registro y autenticación"
 * @see "RF10 Notificaciones"
 * @see "RNF3 Usabilidad"
 */
@Composable
fun NavigationWrapper() {
    val authViewModel: AuthViewModel = viewModel()
    val perfilViewModel: PerfilViewModel = viewModel()
    val eventosViewModel: EventosViewModel = viewModel()

    val sesionIniciada by authViewModel.sesionIniciada.collectAsState()
    val backStack = remember {
        mutableStateListOf<Routes>(if (sesionIniciada) Routes.Explorar else Routes.Login)
    }

    LaunchedEffect(sesionIniciada) {
        backStack.clear()
        backStack.add(if (sesionIniciada) Routes.Explorar else Routes.Login)
    }

    if (!sesionIniciada) {
        NavDisplay(
            backStack = backStack,
            onBack = {
                if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
            },
            entryProvider = { ruta ->
                when (ruta) {
                    is Routes.Registro -> NavEntry(ruta) {
                        RegistroScreen(
                            authViewModel = authViewModel,
                            navigateBack = {
                                if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                            }
                        )
                    }
                    else -> NavEntry(ruta) {
                        LoginScreen(
                            authViewModel = authViewModel,
                            navigateToRegistro = { backStack.add(Routes.Registro) }
                        )
                    }
                }
            }
        )
    } else {
        // Carga inicial y sondeo periódico cada 10s para mantener las notificaciones al día (RF 10)
        LaunchedEffect(Unit) {
            perfilViewModel.cargarDatosPerfil()
            eventosViewModel.cargarEventosFiltrados()
            eventosViewModel.cargarMisActividades()
            while (true) {
                delay(10_000)
                perfilViewModel.cargarDatosPerfil()
            }
        }

        val estadisticas by perfilViewModel.estadisticas.collectAsState()
        val notificaciones = estadisticas.notificaciones.orEmpty().filterNotNull()
        val notificacionesLeidas by perfilViewModel.notificacionesLeidas.collectAsState()
        val eventoSeleccionado by eventosViewModel.eventoSeleccionado.collectAsState()

        val rutaActual = backStack.lastOrNull() ?: Routes.Explorar
        val seccionBottomBar = when (rutaActual) {
            is Routes.Explorar -> 0
            is Routes.MisActividades -> 1
            is Routes.Perfil -> 2
            else -> -1
        }

        val cerrarSesionGlobal: () -> Unit = {
            authViewModel.cerrarSesion()
        }

        // Redirige al usuario a la pantalla y sección concreta cuando pulsa una notificación (RF 10)
        val navegarDesdeNotificacion: (String) -> Unit = { aviso ->
            perfilViewModel.marcarNotificacionComoLeida(aviso)
            if (aviso.startsWith("🤝") || aviso.startsWith("📝")) {
                backStack.clear()
                backStack.add(Routes.Perfil(abrirEnAmigos = aviso.startsWith("🤝")))
                perfilViewModel.cargarDatosPerfil()
            } else {
                val esComentario = aviso.startsWith("💬")
                val limpio = aviso
                    .removePrefix("💬 ")
                    .removePrefix("⚠️ ")
                    .removePrefix("📩 ")
                    .removePrefix("✅ ")
                    .removePrefix("❌ ")
                    .trim()
                val tituloEvento = if (esComentario) {
                    limpio.substringBefore("): ").substringBeforeLast(" (").trim()
                } else {
                    limpio.substringBefore(": ").trim()
                }

                val eventoDestino: Evento? =
                    eventosViewModel.eventosDisponibles.value.find {
                        it.titulo.equals(tituloEvento, ignoreCase = true)
                    } ?: eventosViewModel.misEventosCreados.value.find {
                        it.titulo.equals(tituloEvento, ignoreCase = true)
                    } ?: eventosViewModel.misReservas.value.mapNotNull { it.evento }.find {
                        it.titulo.equals(tituloEvento, ignoreCase = true)
                    }?.let { rEv ->
                        Evento(
                            id = rEv.id,
                            titulo = rEv.titulo,
                            actividad = rEv.actividad,
                            nivelExigido = rEv.nivelExigido,
                            vacantes = rEv.vacantes,
                            ubicacion = rEv.ubicacion,
                            fechaEvento = rEv.fechaEvento,
                            duracion = rEv.duracion,
                            estado = rEv.estado,
                            organizador = rEv.organizador
                        )
                    }

                if (eventoDestino != null) {
                    eventosViewModel.seleccionarEvento(eventoDestino)
                    if (backStack.lastOrNull() is Routes.DetalleEvento) {
                        backStack.removeAt(backStack.lastIndex)
                    }
                    backStack.add(Routes.DetalleEvento(abrirEnComentarios = esComentario))
                }
            }
        }

        Scaffold(
            bottomBar = {
                if (seccionBottomBar >= 0) {
                    DeportEABottomBar(
                        seccionActual = seccionBottomBar,
                        onSeleccionarSeccion = { indice ->
                            val destino = when (indice) {
                                0 -> Routes.Explorar
                                1 -> Routes.MisActividades
                                else -> Routes.Perfil()
                            }
                            backStack.clear()
                            backStack.add(destino)
                            perfilViewModel.cargarDatosPerfil()
                        }
                    )
                }
            }
        ) { innerPadding ->
            Surface(modifier = Modifier.padding(innerPadding)) {
                NavDisplay(
                    backStack = backStack,
                    onBack = {
                        if (backStack.size > 1) {
                            backStack.removeAt(backStack.lastIndex)
                            perfilViewModel.cargarDatosPerfil()
                        }
                    },
                    entryProvider = { ruta ->
                        when (ruta) {
                            is Routes.Explorar -> NavEntry(ruta) {
                                ExplorarEventosScreen(
                                    eventosViewModel = eventosViewModel,
                                    notificaciones = notificaciones,
                                    notificacionesLeidas = notificacionesLeidas,
                                    onMarcarNotificacionLeida = { aviso ->
                                        perfilViewModel.marcarNotificacionComoLeida(aviso)
                                    },
                                    onMarcarTodasLeidas = {
                                        perfilViewModel.marcarTodasComoLeidas()
                                    },
                                    onPulsarNotificacion = navegarDesdeNotificacion,
                                    onCerrarSesion = cerrarSesionGlobal,
                                    onAbrirDetalle = { evento ->
                                        eventosViewModel.seleccionarEvento(evento)
                                        backStack.add(Routes.DetalleEvento(abrirEnComentarios = false))
                                    },
                                    onIrACrearEvento = { backStack.add(Routes.CrearEvento) }
                                )
                            }
                            is Routes.MisActividades -> NavEntry(ruta) {
                                MisActividadesScreen(
                                    eventosViewModel = eventosViewModel,
                                    notificaciones = notificaciones,
                                    notificacionesLeidas = notificacionesLeidas,
                                    onMarcarNotificacionLeida = { aviso ->
                                        perfilViewModel.marcarNotificacionComoLeida(aviso)
                                    },
                                    onMarcarTodasLeidas = {
                                        perfilViewModel.marcarTodasComoLeidas()
                                    },
                                    onPulsarNotificacion = navegarDesdeNotificacion,
                                    onCerrarSesion = cerrarSesionGlobal,
                                    onAbrirDetalle = { evento ->
                                        eventosViewModel.seleccionarEvento(evento)
                                        backStack.add(Routes.DetalleEvento(abrirEnComentarios = false))
                                    },
                                    onIrACrearEvento = { backStack.add(Routes.CrearEvento) }
                                )
                            }
                            is Routes.Perfil -> NavEntry(ruta) {
                                PerfilScreen(
                                    perfilViewModel = perfilViewModel,
                                    abrirEnAmigos = ruta.abrirEnAmigos,
                                    notificacionesLeidas = notificacionesLeidas,
                                    onMarcarNotificacionLeida = { aviso ->
                                        perfilViewModel.marcarNotificacionComoLeida(aviso)
                                    },
                                    onMarcarTodasLeidas = {
                                        perfilViewModel.marcarTodasComoLeidas()
                                    },
                                    onPulsarNotificacion = navegarDesdeNotificacion,
                                    onVerPerfilUsuario = { uid ->
                                        backStack.add(Routes.PerfilPublico(uid))
                                    },
                                    navigateToLogin = cerrarSesionGlobal
                                )
                            }
                            is Routes.CrearEvento -> NavEntry(ruta) {
                                CrearEditarEventoScreen(
                                    eventosViewModel = eventosViewModel,
                                    eventoEditar = null,
                                    notificaciones = notificaciones,
                                    notificacionesLeidas = notificacionesLeidas,
                                    onMarcarNotificacionLeida = { aviso ->
                                        perfilViewModel.marcarNotificacionComoLeida(aviso)
                                    },
                                    onMarcarTodasLeidas = {
                                        perfilViewModel.marcarTodasComoLeidas()
                                    },
                                    onPulsarNotificacion = navegarDesdeNotificacion,
                                    onVolver = {
                                        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                    }
                                )
                            }
                            is Routes.EditarEvento -> NavEntry(ruta) {
                                CrearEditarEventoScreen(
                                    eventosViewModel = eventosViewModel,
                                    eventoEditar = eventoSeleccionado,
                                    notificaciones = notificaciones,
                                    notificacionesLeidas = notificacionesLeidas,
                                    onMarcarNotificacionLeida = { aviso ->
                                        perfilViewModel.marcarNotificacionComoLeida(aviso)
                                    },
                                    onMarcarTodasLeidas = {
                                        perfilViewModel.marcarTodasComoLeidas()
                                    },
                                    onPulsarNotificacion = navegarDesdeNotificacion,
                                    onVolver = {
                                        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                    }
                                )
                            }
                            is Routes.DetalleEvento -> NavEntry(ruta) {
                                DetalleEventoScreen(
                                    eventosViewModel = eventosViewModel,
                                    notificaciones = notificaciones,
                                    notificacionesLeidas = notificacionesLeidas,
                                    onMarcarNotificacionLeida = { aviso ->
                                        perfilViewModel.marcarNotificacionComoLeida(aviso)
                                    },
                                    onMarcarTodasLeidas = {
                                        perfilViewModel.marcarTodasComoLeidas()
                                    },
                                    irAComentarios = ruta.abrirEnComentarios,
                                    onPulsarNotificacion = navegarDesdeNotificacion,
                                    onVerPerfilUsuario = { uid ->
                                        backStack.add(Routes.PerfilPublico(uid))
                                    },
                                    onIrAEditar = { backStack.add(Routes.EditarEvento) },
                                    onVolver = {
                                        eventosViewModel.seleccionarEvento(null)
                                        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                        perfilViewModel.cargarDatosPerfil()
                                    }
                                )
                            }
                            is Routes.PerfilPublico -> NavEntry(ruta) {
                                PerfilPublicoScreen(
                                    usuarioId = ruta.usuarioId,
                                    notificaciones = notificaciones,
                                    notificacionesLeidas = notificacionesLeidas,
                                    onMarcarNotificacionLeida = { aviso ->
                                        perfilViewModel.marcarNotificacionComoLeida(aviso)
                                    },
                                    onMarcarTodasLeidas = {
                                        perfilViewModel.marcarTodasComoLeidas()
                                    },
                                    onPulsarNotificacion = navegarDesdeNotificacion,
                                    onVerPerfilUsuario = { uid ->
                                        if (uid != ruta.usuarioId) {
                                            backStack.add(Routes.PerfilPublico(uid))
                                        }
                                    },
                                    onVolver = {
                                        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                    }
                                )
                            }
                            else -> NavEntry(ruta) { }
                        }
                    }
                )
            }
        }
    }
}