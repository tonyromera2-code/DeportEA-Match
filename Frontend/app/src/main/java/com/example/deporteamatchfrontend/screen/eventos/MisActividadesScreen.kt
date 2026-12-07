package com.example.deporteamatchfrontend.screen.eventos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.deporteamatchfrontend.data.Evento
import com.example.deporteamatchfrontend.data.Reserva
import com.example.deporteamatchfrontend.ui.components.DeportEATopBar
import java.time.LocalDateTime

private enum class EstadoVisualActividad(
    val etiqueta: String,
    val colorCirculo: Color,
    val esConcluida: Boolean
) {
    SOLICITUD_PENDIENTE("Pendiente aprobación", Color(0xFFEF6C00), false),
    PENDIENTE("Aceptada · Próxima", Color(0xFF2E7D32), false),
    EN_DESARROLLO("En desarrollo", Color(0xFFF9A825), false),
    CONCLUIDA("Concluida", Color(0xFFD32F2F), true),
    CANCELADA("Cancelada", Color(0xFFD32F2F), true)
}

private fun calcularEstadoVisual(evento: Evento, estadoReserva: String? = null): EstadoVisualActividad {
    if (evento.estado.equals("CANCELADO", ignoreCase = true)) {
        return EstadoVisualActividad.CANCELADA
    }
    if (evento.estado.equals("COMPLETADO", ignoreCase = true)) {
        return EstadoVisualActividad.CONCLUIDA
    }
    if (estadoReserva.equals("PENDIENTE", ignoreCase = true)) {
        return EstadoVisualActividad.SOLICITUD_PENDIENTE
    }
    return try {
        val inicio = LocalDateTime.parse(evento.fechaEvento ?: "")
        val duracionMin = (evento.duracion ?: 60).toLong()
        val fin = inicio.plusMinutes(duracionMin)
        val ahora = LocalDateTime.now()
        when {
            ahora.isBefore(inicio) -> EstadoVisualActividad.PENDIENTE
            !ahora.isAfter(fin) -> EstadoVisualActividad.EN_DESARROLLO
            else -> EstadoVisualActividad.CONCLUIDA
        }
    } catch (_: Exception) {
        EstadoVisualActividad.PENDIENTE
    }
}

@Composable
fun MisActividadesScreen(
    eventosViewModel: EventosViewModel,
    notificaciones: List<String> = emptyList(),
    onPulsarNotificacion: ((String) -> Unit)? = null,
    onCerrarSesion: (() -> Unit)? = null,
    onAbrirDetalle: (Evento) -> Unit,
    onIrACrearEvento: () -> Unit
) {
    val misReservas by eventosViewModel.misReservas.collectAsState()
    val misEventosCreados by eventosViewModel.misEventosCreados.collectAsState()
    val todosEventos by eventosViewModel.eventosDisponibles.collectAsState()

    var pestanaSeleccionada by remember { mutableIntStateOf(0) }
    val titulos = listOf("Mis Reservas", "Organizados por mí")

    LaunchedEffect(Unit) {
        eventosViewModel.cargarEventosFiltrados()
        eventosViewModel.cargarMisActividades()
    }

    Scaffold(
        topBar = {
            DeportEATopBar(
                titulo = "Mis Eventos",
                notificaciones = notificaciones,
                onPulsarNotificacion = onPulsarNotificacion,
                onCerrarSesion = onCerrarSesion
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onIrACrearEvento,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                icon = { Icon(Icons.Default.Add, contentDescription = "Crear nuevo evento") },
                text = { Text("Crear evento", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(selectedTabIndex = pestanaSeleccionada) {
                titulos.forEachIndexed { index, titulo ->
                    Tab(
                        selected = pestanaSeleccionada == index,
                        onClick = { pestanaSeleccionada = index },
                        text = { Text(titulo) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val listaItems: List<Pair<Evento, String?>> = if (pestanaSeleccionada == 0) {
                misReservas
                    .filter { it.estado == "ACTIVA" || it.estado == "PENDIENTE" }
                    .mapNotNull { reserva ->
                        val ev = todosEventos.find { it.id == reserva.evento?.id }
                            ?: reserva.evento?.aEventoPrincipal()
                        ev?.let { it to reserva.estado }
                    }
            } else {
                misEventosCreados.map { it to null }
            }

            val pendientesYEnCurso = remember(listaItems) {
                listaItems.filter { (ev, est) -> !calcularEstadoVisual(ev, est).esConcluida }
            }
            val concluidas = remember(listaItems) {
                listaItems.filter { (ev, est) -> calcularEstadoVisual(ev, est).esConcluida }
            }

            if (listaItems.isEmpty()) {
                Text(
                    text = if (pestanaSeleccionada == 0)
                        "No tienes reservas ni solicitudes activas actualmente."
                    else
                        "Aún no has organizado ningún evento. ¡Pulsa + Crear evento!",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    item {
                        Text(
                            text = "Pendientes y en curso (${pendientesYEnCurso.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (pendientesYEnCurso.isEmpty()) {
                        item {
                            Text(
                                text = "No tienes actividades pendientes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(pendientesYEnCurso) { (evento, estadoRes) ->
                            TarjetaActividadConEstado(
                                evento = evento,
                                estadoReserva = estadoRes,
                                onClick = { onAbrirDetalle(evento) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Concluidas y pasadas (${concluidas.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (concluidas.isEmpty()) {
                        item {
                            Text(
                                text = "Aún no tienes actividades finalizadas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(concluidas) { (evento, estadoRes) ->
                            TarjetaActividadConEstado(
                                evento = evento,
                                estadoReserva = estadoRes,
                                onClick = { onAbrirDetalle(evento) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaActividadConEstado(
    evento: Evento,
    estadoReserva: String? = null,
    onClick: () -> Unit
) {
    val estadoVisual = remember(evento, estadoReserva) { calcularEstadoVisual(evento, estadoReserva) }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = evento.titulo ?: "Actividad",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${evento.actividad ?: ""} · Nivel ${evento.nivelExigido ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = evento.fechaEvento?.replace("T", " ")?.take(16) ?: "",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = evento.ubicacion ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = estadoVisual.colorCirculo.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(estadoVisual.colorCirculo)
                    )
                    Text(
                        text = estadoVisual.etiqueta,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = estadoVisual.colorCirculo
                    )
                }
            }
        }
    }
}

private fun Reserva.Evento.aEventoPrincipal(): Evento = Evento(
    id = this.id,
    titulo = this.titulo,
    actividad = this.actividad,
    nivelExigido = this.nivelExigido,
    vacantes = this.vacantes,
    ubicacion = this.ubicacion,
    fechaEvento = this.fechaEvento,
    duracion = this.duracion,
    estado = this.estado,
    organizador = this.organizador
)