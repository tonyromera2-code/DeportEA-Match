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
import androidx.compose.ui.unit.dp
import com.example.deporteamatchfrontend.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeportEATopBar(
    titulo: String,
    navigateBack: (() -> Unit)? = null,
    notificaciones: List<String> = emptyList(),
    mostrarCampanita: Boolean = true,
    onPulsarNotificacion: ((String) -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("deportea_notificaciones", Context.MODE_PRIVATE)
    }

    var leidas by remember {
        mutableStateOf(prefs.getStringSet("leidas", emptySet())?.toSet() ?: emptySet())
    }
    var mostrarPanelAvisos by remember { mutableStateOf(false) }

    LaunchedEffect(notificaciones, mostrarPanelAvisos) {
        leidas = prefs.getStringSet("leidas", emptySet())?.toSet() ?: emptySet()
    }

    val sinLeer = remember(notificaciones, leidas) {
        notificaciones.filterNot { it in leidas }
    }

    fun marcarComoLeidas(lista: List<String>) {
        if (lista.isEmpty()) return
        val actualizadas = HashSet(leidas).apply { addAll(lista) }
        prefs.edit().putStringSet("leidas", actualizadas).apply()
        leidas = actualizadas
    }

    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.icono_deportea),
                    contentDescription = "Logotipo DeportEA Match",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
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
        val avisosVisibles = sinLeer.toList()
        AlertDialog(
            onDismissRequest = {
                marcarComoLeidas(avisosVisibles)
                mostrarPanelAvisos = false
            },
            title = { Text("Avisos y Actividad") },
            text = {
                if (avisosVisibles.isEmpty()) {
                    Text(
                        text = "No tienes notificaciones nuevas.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        avisosVisibles.forEach { aviso ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        marcarComoLeidas(avisosVisibles)
                                        mostrarPanelAvisos = false
                                        onPulsarNotificacion?.invoke(aviso)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = aviso,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Toca para ir al comentario en el evento",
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
            confirmButton = {
                TextButton(onClick = {
                    marcarComoLeidas(avisosVisibles)
                    mostrarPanelAvisos = false
                }) {
                    Text("Cerrar")
                }
            }
        )
    }
}