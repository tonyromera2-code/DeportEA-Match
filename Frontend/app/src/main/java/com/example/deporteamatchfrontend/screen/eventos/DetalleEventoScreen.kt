package com.example.deporteamatchfrontend.screen.eventos

import android.content.Intent
import android.location.Geocoder
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.deporteamatchfrontend.ui.components.DeportEATopBar
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/**
 * Pantalla con la ficha completa de un evento: datos generales, mapa del punto de encuentro,
 * gestión de solicitudes y reservas, tablón de comentarios y valoraciones post-evento.
 *
 * @see "RF5 Gestión de Reservas"
 * @see "RF6 Geolocalización y Mapas"
 * @see "RF7 Comunicación Interna"
 * @see "RF8 Sistema de Valoración"
 * @see "RF11 Sistema de Denuncias y Moderación"
 * @see "RN6 Valoraciones a Posteriori"
 * @see "RN9 Admisión por el Organizador"
 * @see "RN11 Validación de Participación Real en Valoraciones"
 * @see "CU05 Localizar Evento en Mapa"
 * @see "CU06 Publicar Comentario"
 * @see "CU07 Valorar/Denunciar al Usuario"
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetalleEventoScreen(
    eventosViewModel: EventosViewModel,
    notificaciones: List<String> = emptyList(),
    notificacionesLeidas: Set<String> = emptySet(),
    onMarcarNotificacionLeida: ((String) -> Unit)? = null,
    onMarcarTodasLeidas: (() -> Unit)? = null,
    irAComentarios: Boolean = false,
    onPulsarNotificacion: ((String) -> Unit)? = null,
    onVerPerfilUsuario: ((Long) -> Unit)? = null,
    onIrAEditar: () -> Unit,
    onVolver: () -> Unit
) {
    val evento = eventosViewModel.eventoSeleccionado.collectAsState().value ?: return
    val eventoId = evento.id ?: return
    val participantes by eventosViewModel.participantesEvento.collectAsState()
    val comentarios by eventosViewModel.comentariosEvento.collectAsState()
    val mensajeExito by eventosViewModel.mensajeExito.collectAsState()
    val mensajeError by eventosViewModel.mensajeError.collectAsState()
    val cargando by eventosViewModel.cargando.collectAsState()
    val todosEventos by eventosViewModel.eventosDisponibles.collectAsState()

    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val requesterComentarios = remember { BringIntoViewRequester() }

    val organizadorReal = remember(evento, todosEventos) {
        evento.organizador ?: todosEventos.find { it.id == eventoId }?.organizador
    }

    // Comprobamos en hora peninsular si la actividad ya ha empezado (RNF 8)
    val eventoYaComenzo = remember(evento.fechaEvento, evento.estado) {
        if (evento.estado.equals("COMPLETADO", ignoreCase = true) ||
            evento.estado.equals("CANCELADO", ignoreCase = true)
        ) {
            true
        } else {
            try {
                if (!evento.fechaEvento.isNullOrBlank()) {
                    LocalDateTime.now(ZoneId.of("Europe/Madrid"))
                        .isAfter(LocalDateTime.parse(evento.fechaEvento))
                } else false
            } catch (_: Exception) {
                false
            }
        }
    }

    // Comprobamos si ya ha pasado la hora de inicio más la duración estimada (RN 6)
    val eventoYaFinalizo = remember(evento.fechaEvento, evento.duracion, evento.estado) {
        if (evento.estado.equals("COMPLETADO", ignoreCase = true)) {
            true
        } else {
            try {
                if (!evento.fechaEvento.isNullOrBlank()) {
                    val inicio = LocalDateTime.parse(evento.fechaEvento)
                    val duracionMin = (evento.duracion ?: 60).toLong()
                    LocalDateTime.now(ZoneId.of("Europe/Madrid"))
                        .isAfter(inicio.plusMinutes(duracionMin))
                } else false
            } catch (_: Exception) {
                false
            }
        }
    }

    var nuevoComentario by remember { mutableStateOf("") }
    var usuarioAValorarId by remember { mutableStateOf<Long?>(null) }
    var usuarioAValorarNombre by remember { mutableStateOf("") }
    var estrellas by remember { mutableIntStateOf(5) }
    var notaValoracion by remember { mutableStateOf("") }
    var marcarDenuncia by remember { mutableStateOf(false) }

    // Refresco periódico de participantes y mensajes mientras la pantalla está abierta
    LaunchedEffect(eventoId) {
        eventosViewModel.limpiarMensajes()
        while (true) {
            eventosViewModel.cargarDetalleEvento(eventoId)
            delay(5_000)
        }
    }

    // Si venimos desde una notificación de comentario, bajamos directo al tablón
    LaunchedEffect(eventoId, irAComentarios, comentarios.size) {
        if (irAComentarios) {
            delay(200)
            requesterComentarios.bringIntoView()
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    var coordenadas by remember { mutableStateOf(LatLng(38.1075, -1.8636)) }
    var mapaDisponible by remember { mutableStateOf(true) }

    // Geocodificación de la dirección del evento para colocar el marcador en Google Maps (CU 05)
    LaunchedEffect(evento.ubicacion) {
        withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val resultados = geocoder.getFromLocationName(evento.ubicacion ?: "", 1)
                if (!resultados.isNullOrEmpty()) {
                    coordenadas = LatLng(resultados[0].latitude, resultados[0].longitude)
                }
            } catch (_: Exception) {
                mapaDisponible = false
            }
        }
    }

    val esOrganizador = organizadorReal?.id == eventosViewModel.usuarioActualId
    val miReserva = participantes.find { it.usuario?.id == eventosViewModel.usuarioActualId }
    val yaInscritoActivo = miReserva?.estado == "ACTIVA"
    val solicitudPendiente = miReserva?.estado == "PENDIENTE"
    val solicitudRechazada = miReserva?.estado == "RECHAZADA"

    // RN 6 y RN 11: solo puede valorar o denunciar quien haya organizado o asistido con reserva activa
    val puedeValorar = eventoYaFinalizo && (esOrganizador || yaInscritoActivo)

    val pendientesAprobacion = participantes.filter { it.estado == "PENDIENTE" }
    val activos = participantes.filter { it.estado == "ACTIVA" }

    Scaffold(
        topBar = {
            DeportEATopBar(
                titulo = evento.titulo ?: "Detalle",
                notificaciones = notificaciones,
                notificacionesLeidas = notificacionesLeidas,
                onMarcarNotificacionLeida = onMarcarNotificacionLeida,
                onMarcarTodasLeidas = onMarcarTodasLeidas,
                onPulsarNotificacion = onPulsarNotificacion,
                navigateBack = onVolver,
                acciones = {
                    IconButton(onClick = {
                        val fechaFormateada = evento.fechaEvento?.replace("T", " ")?.take(16) ?: ""
                        val textoCompartir = "¡Únete a '${evento.titulo}' (${evento.actividad}) en DeportEA Match!\n" +
                                "📅 $fechaFormateada\n" +
                                "📍 ${evento.ubicacion ?: ""}\n" +
                                "Plazas disponibles: ${evento.vacantes}"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, textoCompartir)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Compartir actividad"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Compartir evento")
                    }
                    if (esOrganizador && evento.estado == "ACTIVO" && !eventoYaComenzo) {
                        IconButton(onClick = onIrAEditar) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar evento")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!evento.avisoCambio.isNullOrEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Text(
                        text = "Aviso: ${evento.avisoCambio}",
                        modifier = Modifier.padding(12.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val estadoMostrado = when {
                        evento.estado.equals("CANCELADO", ignoreCase = true) -> "CANCELADO"
                        eventoYaFinalizo -> "FINALIZADO"
                        eventoYaComenzo -> "EN CURSO"
                        else -> evento.estado ?: "ACTIVO"
                    }
                    Text("Actividad: ${evento.actividad} · Nivel: ${evento.nivelExigido}", fontWeight = FontWeight.Bold)
                    Text("Fecha: ${evento.fechaEvento?.replace("T", " ")} (${evento.duracion} min)")
                    Text("Plazas disponibles: ${evento.vacantes} · Estado: $estadoMostrado")

                    val nombreOrganizador = organizadorReal?.nombre?.takeIf { it.isNotBlank() } ?: "Organizador"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = organizadorReal?.id != null) {
                                organizadorReal?.id?.let { onVerPerfilUsuario?.invoke(it) }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Organizador: ")
                        Text(
                            text = nombreOrganizador,
                            color = if (organizadorReal?.id != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (organizadorReal?.id != null) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (organizadorReal?.id != null) {
                            Text(
                                text = " (Ver perfil)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Text("Punto de encuentro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(evento.ubicacion ?: "", style = MaterialTheme.typography.bodyMedium)
            }

            if (mapaDisponible) {
                val cameraState = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(coordenadas, 15f)
                }
                val markerState = rememberMarkerState(position = coordenadas)
                LaunchedEffect(coordenadas) {
                    cameraState.position = CameraPosition.fromLatLngZoom(coordenadas, 15f)
                    markerState.position = coordenadas
                }
                Card(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraState
                    ) {
                        Marker(
                            state = markerState,
                            title = evento.titulo,
                            snippet = evento.ubicacion
                        )
                    }
                }
            }

            if (mensajeExito != null) {
                Text(mensajeExito!!, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            }
            if (mensajeError != null) {
                Text(mensajeError!!, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }

            // --- ACCIONES DEL PARTICIPANTE O DEL ORGANIZADOR (RF 5 / RN 3 / RN 4 / RN 9) ---
            if (eventoYaComenzo) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = if (eventoYaFinalizo)
                            "Este evento ya ha finalizado. No se admiten inscripciones ni cancelaciones."
                        else
                            "Este evento ya ha comenzado y está en curso. No se admiten inscripciones ni cancelaciones.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else if (esOrganizador && evento.estado == "ACTIVO") {
                OutlinedButton(
                    onClick = { eventosViewModel.cancelarEvento(eventoId) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancelar Evento")
                }
            } else if (!esOrganizador && evento.estado == "ACTIVO") {
                when {
                    yaInscritoActivo -> {
                        OutlinedButton(
                            onClick = { eventosViewModel.cancelarReserva(eventoId, estabaActiva = true) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancelar mi Reserva")
                        }
                    }
                    solicitudPendiente -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.HourglassTop,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Solicitud enviada · Pendiente de aceptación por el organizador",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                OutlinedButton(
                                    onClick = { eventosViewModel.cancelarReserva(eventoId, estabaActiva = false) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Retirar Solicitud")
                                }
                            }
                        }
                    }
                    else -> {
                        if (solicitudRechazada) {
                            Text(
                                text = "Tu solicitud anterior fue rechazada por el organizador.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = { eventosViewModel.inscribirseEvento(eventoId) },
                            enabled = !cargando && (evento.vacantes ?: 0) > 0,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Solicitar Inscripción", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // --- PANEL DE APROBACIÓN PARA EL ORGANIZADOR (RN 9) ---
            if (esOrganizador && evento.estado == "ACTIVO" && !eventoYaComenzo) {
                HorizontalDivider()
                Text(
                    text = "Solicitudes pendientes de aprobación (${pendientesAprobacion.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (pendientesAprobacion.isEmpty()) {
                    Text(
                        text = "No hay peticiones nuevas pendientes de revisar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    pendientesAprobacion.forEach { sol ->
                        val peticionario = sol.usuario
                        val resId = sol.id
                        if (peticionario != null && resId != null) {
                            val nombrePet = peticionario.nombre?.takeIf { it.isNotBlank() }
                                ?: peticionario.correo?.substringBefore("@")
                                ?: "Deportista"
                            ElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(enabled = peticionario.id != null) {
                                                peticionario.id?.let { onVerPerfilUsuario?.invoke(it) }
                                            }
                                    ) {
                                        Text(
                                            text = nombrePet,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Nivel ${peticionario.nivelDeportivo ?: "Intermedio"} · Toca para ver perfil",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilledTonalIconButton(
                                            enabled = !cargando,
                                            onClick = { eventosViewModel.aceptarSolicitud(resId, eventoId) },
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = Color(0xFFE8F5E9),
                                                contentColor = Color(0xFF2E7D32)
                                            )
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = "Aceptar solicitud")
                                        }
                                        FilledTonalIconButton(
                                            enabled = !cargando,
                                            onClick = { eventosViewModel.rechazarSolicitud(resId, eventoId) },
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = Color(0xFFFFEBEE),
                                                contentColor = Color(0xFFC62828)
                                            )
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Rechazar solicitud")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- LISTA DE PARTICIPANTES CONFIRMADOS Y VALORACIONES POST-EVENTO ---
            Text(
                text = "Participantes confirmados (${activos.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (!eventoYaFinalizo && (esOrganizador || yaInscritoActivo)) {
                Text(
                    text = "Podrás valorar o reportar a los asistentes una vez que haya finalizado el evento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (activos.isEmpty()) {
                Text("Aún no hay participantes confirmados.", style = MaterialTheme.typography.bodySmall)
            } else {
                activos.forEach { res ->
                    val u = res.usuario
                    if (u != null) {
                        val nombreParticipante = u.nombre?.takeIf { it.isNotBlank() }
                            ?: u.correo?.substringBefore("@")
                            ?: "Jugador"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = u.id != null) {
                                        u.id?.let { onVerPerfilUsuario?.invoke(it) }
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• $nombreParticipante",
                                    color = if (u.id != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (u.id != null) FontWeight.Medium else FontWeight.Normal
                                )
                                if (u.id != null) {
                                    Text(
                                        text = " (Ver perfil)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (puedeValorar && u.id != eventosViewModel.usuarioActualId) {
                                TextButton(onClick = {
                                    usuarioAValorarId = u.id
                                    usuarioAValorarNombre = nombreParticipante
                                    estrellas = 5
                                    notaValoracion = ""
                                    marcarDenuncia = false
                                }) {
                                    Text("Valorar / Denunciar")
                                }
                            }
                        }
                    }
                }
            }

            if (puedeValorar && !esOrganizador && organizadorReal?.id != null) {
                TextButton(onClick = {
                    usuarioAValorarId = organizadorReal.id
                    usuarioAValorarNombre = organizadorReal.nombre?.takeIf { it.isNotBlank() } ?: "Organizador"
                    estrellas = 5
                    notaValoracion = ""
                    marcarDenuncia = false
                }) {
                    Text("Valorar al Organizador (${organizadorReal.nombre})")
                }
            }

            HorizontalDivider()

            // --- TABLÓN DE COMENTARIOS INTERNO (RF 7 / CU 06) ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(requesterComentarios),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tablón de Comentarios (${comentarios.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (comentarios.isEmpty()) {
                    Text(
                        text = "Aún no hay comentarios en este evento. ¡Escribe el primero!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    comentarios.forEach { com ->
                        val autor = com.usuario?.nombre?.takeIf { it.isNotBlank() }
                            ?: com.usuario?.correo?.substringBefore("@")
                            ?: "Participante"
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = autor,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable(enabled = com.usuario?.id != null) {
                                            com.usuario?.id?.let { onVerPerfilUsuario?.invoke(it) }
                                        }
                                    )
                                    Text(
                                        text = com.fechaPublicacion?.replace("T", " ")?.take(16) ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(com.texto ?: "", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nuevoComentario,
                        onValueChange = { nuevoComentario = it },
                        placeholder = { Text("Escribe un mensaje al grupo...") },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = nuevoComentario.isNotBlank(),
                        onClick = {
                            val texto = nuevoComentario.trim()
                            nuevoComentario = ""
                            eventosViewModel.publicarComentario(eventoId, texto)
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar mensaje")
                    }
                }
            }
        }
    }

    // Diálogo modal para puntuar de 1 a 5 estrellas o emitir denuncia (RF 8 / RF 11 / CU 07)
    if (usuarioAValorarId != null) {
        AlertDialog(
            onDismissRequest = { usuarioAValorarId = null },
            title = { Text("Valorar a $usuarioAValorarNombre") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Puntuación (1 a 5 estrellas):")
                    Row {
                        (1..5).forEach { num ->
                            IconButton(onClick = { estrellas = num }) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "$num estrellas",
                                    tint = if (num <= estrellas) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = notaValoracion,
                        onValueChange = { notaValoracion = it },
                        label = {
                            Text(
                                if (marcarDenuncia) "Motivo de la denuncia *"
                                else "Comentario sobre su compromiso"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = marcarDenuncia, onCheckedChange = { marcarDenuncia = it })
                        Text("Denunciar por inasistencia o mal comportamiento", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !cargando && (!marcarDenuncia || notaValoracion.isNotBlank()),
                    onClick = {
                        eventosViewModel.emitirValoracion(
                            evaluadoId = usuarioAValorarId!!,
                            eventoId = eventoId,
                            puntuacion = estrellas,
                            nota = notaValoracion,
                            esDenuncia = marcarDenuncia
                        )
                        usuarioAValorarId = null
                    }
                ) {
                    Text("Enviar")
                }
            },
            dismissButton = {
                TextButton(onClick = { usuarioAValorarId = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}