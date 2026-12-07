package com.example.deporteamatchfrontend.ui.components

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.deporteamatchfrontend.R

/**
 * Barra superior reutilizable con identidad visual de DeportEA Match,
 * navegación hacia atrás opcional, botón de cierre de sesión y campanita
 * de notificaciones con insignia de avisos no leídos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeportEATopBar(
    titulo: String,
    navigateBack: (() -> Unit)? = null,
    notificaciones: List<String> = emptyList(),
    notificacionesLeidas: Set<String>? = null,
    onMarcarNotificacionLeida: ((String) -> Unit)? = null,
    onMarcarTodasLeidas: (() -> Unit)? = null,
    mostrarCampanita: Boolean = true,
    onPulsarNotificacion: ((String) -> Unit)? = null,
    onCerrarSesion: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("deportea_notificaciones", Context.MODE_PRIVATE)
    }

    var leidasLocal by remember {
        mutableStateOf(prefs.getStringSet("leidas", emptySet())?.toSet() ?: emptySet())
    }
    var mostrarPanelAvisos by remember { mutableStateOf(false) }

    LaunchedEffect(notificaciones, mostrarPanelAvisos) {
        leidasLocal = prefs.getStringSet("leidas", emptySet())?.toSet() ?: emptySet()
    }

    val leidasEfectivas = notificacionesLeidas ?: leidasLocal

    val sinLeer = remember(notificaciones, leidasEfectivas) {
        notificaciones.filterNot { it in leidasEfectivas }
    }

    fun marcarUnaComoLeida(aviso: String) {
        if (onMarcarNotificacionLeida != null) {
            onMarcarNotificacionLeida(aviso)
        } else {
            val actualizadas = HashSet(leidasLocal).apply { add(aviso) }
            prefs.edit().putStringSet("leidas", actualizadas).apply()
            leidasLocal = actualizadas
        }
    }

    fun marcarTodas() {
        if (onMarcarTodasLeidas != null) {
            onMarcarTodasLeidas()
        } else if (sinLeer.isNotEmpty()) {
            val actualizadas = HashSet(leidasLocal).apply { addAll(sinLeer) }
            prefs.edit().putStringSet("leidas", actualizadas).apply()
            leidasLocal = actualizadas
        }
    }

    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.icono_deportea),
                    contentDescription = "Logotipo DeportEA Match",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        navigationIcon = {
            if (navigateBack != null) {
                IconButton(onClick = navigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver atrás"
                    )
                }
            }
        },
        actions = {
            acciones()
            if (onCerrarSesion != null) {
                TextButton(
                    onClick = onCerrarSesion,
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Cerrar sesión",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Cerrar sesión",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            if (mostrarCampanita) {
                val hayNuevas = sinLeer.isNotEmpty()
                IconButton(onClick = { mostrarPanelAvisos = true }) {
                    BadgedBox(
                        badge = {
                            if (hayNuevas) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ) {
                                    Text("${sinLeer.size}")
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (hayNuevas) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                            contentDescription = "Notificaciones de actividad",
                            tint = if (hayNuevas) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )

    if (mostrarPanelAvisos) {
        val avisosRecientes = notificaciones.asReversed()
        AlertDialog(
            onDismissRequest = { mostrarPanelAvisos = false },
            title = { Text("Avisos y Actividad") },
            text = {
                if (avisosRecientes.isEmpty()) {
                    Text(
                        text = "No tienes notificaciones recientes.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        avisosRecientes.forEach { aviso ->
                            val esNuevo = aviso !in leidasEfectivas
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (esNuevo) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        marcarUnaComoLeida(aviso)
                                        mostrarPanelAvisos = false
                                        onPulsarNotificacion?.invoke(aviso)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = aviso,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (esNuevo) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (esNuevo) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Nuevo",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Toca para ir al aviso",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = {
                if (sinLeer.isNotEmpty()) {
                    TextButton(onClick = { marcarTodas() }) {
                        Text("Marcar todas como leídas")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarPanelAvisos = false }) {
                    Text("Cerrar")
                }
            }
        )
    }
}