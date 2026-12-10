package com.example.deporteamatchfrontend.screen.social

import android.app.Application
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.example.deporteamatchfrontend.data.PerfilPublico
import com.example.deporteamatchfrontend.repository.ApiRepository
import com.example.deporteamatchfrontend.ui.components.DeportEATopBar
import com.example.deporteamatchfrontend.ui.components.ListaDeportesPerfilCard
import com.example.deporteamatchfrontend.ui.components.parsearBiografiaADeportes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Pantalla del perfil público de otro deportista: muestra su foto, nivel,
 * estadísticas, disciplinas deportivas, acciones dinámicas de amistad y su muro social.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun PerfilPublicoScreen(
    usuarioId: Long,
    notificaciones: List<String> = emptyList(),
    notificacionesLeidas: Set<String> = emptySet(),
    onMarcarNotificacionLeida: ((String) -> Unit)? = null,
    onMarcarTodasLeidas: (() -> Unit)? = null,
    onPulsarNotificacion: ((String) -> Unit)? = null,
    onVerPerfilUsuario: ((Long) -> Unit)? = null,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { ApiRepository(context.applicationContext as Application) }
    val miUsuarioId = remember { repository.obtenerUsuarioIdActual() }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var perfil by remember { mutableStateOf<PerfilPublico?>(null) }
    var cargando by remember { mutableStateOf(true) }
    var avisoAccion by remember { mutableStateOf<String?>(null) }
    var errorMuro by remember { mutableStateOf<String?>(null) }
    var enviandoMensaje by remember { mutableStateOf(false) }
    var nuevoMensajeMuro by remember { mutableStateOf("") }

    suspend fun recargarSilencioso() {
        try {
            val res = repository.obtenerPerfilPublico(usuarioId)
            if (res.isSuccessful && res.body() != null) {
                perfil = res.body()
            }
        } catch (_: Exception) { }
    }

    fun recargar() {
        scope.launch {
            if (perfil == null) cargando = true
            try {
                recargarSilencioso()
            } finally {
                cargando = false
            }
        }
    }

    // Carga inicial y refresco automático cada 5s para ver comentarios nuevos en tiempo real
    LaunchedEffect(usuarioId) {
        cargando = true
        recargarSilencioso()
        cargando = false
        while (true) {
            delay(5_000)
            recargarSilencioso()
        }
    }

    Scaffold(
        topBar = {
            DeportEATopBar(
                titulo = perfil?.nombre ?: "Perfil Deportista",
                notificaciones = notificaciones,
                notificacionesLeidas = notificacionesLeidas,
                onMarcarNotificacionLeida = onMarcarNotificacionLeida,
                onMarcarTodasLeidas = onMarcarTodasLeidas,
                onPulsarNotificacion = onPulsarNotificacion,
                navigateBack = onVolver
            )
        }
    ) { padding ->
        if (cargando && perfil == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (perfil != null) {
            val p = perfil!!
            val bytesFoto = remember(p.fotoPerfilBase64) {
                try {
                    if (!p.fotoPerfilBase64.isNullOrEmpty()) Base64.decode(p.fotoPerfilBase64, Base64.DEFAULT)
                    else null
                } catch (_: Exception) { null }
            }
            val (deportes, notaExtra) = remember(p.biografia) {
                parsearBiografiaADeportes(p.biografia)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (bytesFoto != null) {
                        GlideImage(
                            model = bytesFoto,
                            contentDescription = "Foto de ${p.nombre}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Text(
                    text = p.nombre ?: "Deportista",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = listOfNotNull(
                        p.edad?.let { "$it años" },
                        p.nivelDeportivo?.let { "Nivel $it" }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                // Botón dinámico de amistad
                when (p.estadoAmistad) {
                    "NINGUNA" -> {
                        Button(
                            onClick = {
                                scope.launch {
                                    val r = repository.solicitarAmistad(usuarioId)
                                    if (r.isSuccessful) {
                                        avisoAccion = "Solicitud de amistad enviada"
                                        recargar()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enviar petición de amistad", fontWeight = FontWeight.Bold)
                        }
                    }
                    "PENDIENTE_ENVIADA" -> {
                        OutlinedButton(
                            onClick = {
                                p.amistadId?.let { id ->
                                    scope.launch {
                                        repository.eliminarAmistad(id)
                                        avisoAccion = "Solicitud cancelada"
                                        recargar()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.HourglassTop, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Solicitud enviada (Cancelar)")
                        }
                    }
                    "PENDIENTE_RECIBIDA" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    p.amistadId?.let { id ->
                                        scope.launch {
                                            repository.aceptarAmistad(id)
                                            avisoAccion = "¡Ahora sois amigos!"
                                            recargar()
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Aceptar amistad")
                            }
                            OutlinedButton(
                                onClick = {
                                    p.amistadId?.let { id ->
                                        scope.launch {
                                            repository.eliminarAmistad(id)
                                            recargar()
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Rechazar")
                            }
                        }
                    }
                    "AMIGOS" -> {
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sois amigos", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                }
                                TextButton(onClick = {
                                    p.amistadId?.let { id ->
                                        scope.launch {
                                            repository.eliminarAmistad(id)
                                            recargar()
                                        }
                                    }
                                }) {
                                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                if (avisoAccion != null) {
                    Text(avisoAccion!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }

                // Estadísticas
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${p.eventosCreados ?: 0}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Creados", style = MaterialTheme.typography.labelMedium)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${p.eventosParticipados ?: 0}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Inscritos", style = MaterialTheme.typography.labelMedium)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.valoracionMedia ?: "Nuevo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            Text("(${p.totalValoraciones ?: 0} reseñas)", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (deportes.isNotEmpty() || notaExtra.isNotBlank()) {
                    OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        ListaDeportesPerfilCard(
                            deportes = deportes,
                            notaExtra = notaExtra,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Muro de comentarios entre amigos (RF 13)
                HorizontalDivider()
                if (p.estadoAmistad == "AMIGOS" || p.estadoAmistad == "YO") {
                    Text(
                        text = "Tablón de comentarios (${p.mensajesMuro.orEmpty().size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val mensajes = p.mensajesMuro.orEmpty()
                    if (mensajes.isEmpty()) {
                        Text(
                            text = if (p.estadoAmistad == "YO")
                                "Aún no hay mensajes en tu tablón. ¡Escribe el primero!"
                            else
                                "Aún no hay mensajes en este tablón. ¡Saluda a tu amigo!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        mensajes.forEach { m ->
                            val puedeBorrar = m.id != null && (m.autorId == miUsuarioId || p.estadoAmistad == "YO")
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = m.autorNombre ?: "Amigo",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.clickable(
                                                enabled = m.autorId != null && m.autorId != usuarioId
                                            ) {
                                                m.autorId?.let { onVerPerfilUsuario?.invoke(it) }
                                            }
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = m.fecha?.replace("T", " ")?.take(16) ?: "",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                            if (puedeBorrar) {
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            val resDel = repository.eliminarMensajeMuro(m.id!!)
                                                            if (resDel.isSuccessful) {
                                                                recargarSilencioso()
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Borrar comentario",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(m.texto ?: "", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    if (errorMuro != null) {
                        Text(
                            text = errorMuro!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = nuevoMensajeMuro,
                            onValueChange = {
                                nuevoMensajeMuro = it
                                errorMuro = null
                            },
                            placeholder = {
                                Text(if (p.estadoAmistad == "YO") "Escribe en tu tablón..." else "Escribe en su tablón...")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            enabled = nuevoMensajeMuro.isNotBlank() && !enviandoMensaje,
                            onClick = {
                                val txt = nuevoMensajeMuro.trim()
                                scope.launch {
                                    enviandoMensaje = true
                                    errorMuro = null
                                    try {
                                        val res = repository.publicarEnMuro(usuarioId, txt)
                                        if (res.isSuccessful) {
                                            nuevoMensajeMuro = ""
                                            recargarSilencioso()
                                            delay(100)
                                            scrollState.animateScrollTo(scrollState.maxValue)
                                        } else {
                                            val errJson = res.errorBody()?.string()
                                            errorMuro = try {
                                                if (errJson != null) JSONObject(errJson).optString("error", "No se pudo publicar el comentario")
                                                else "No se pudo publicar el comentario"
                                            } catch (_: Exception) {
                                                "No se pudo publicar el comentario"
                                            }
                                        }
                                    } catch (e: Exception) {
                                        errorMuro = "Error de conexión: ${e.localizedMessage}"
                                    } finally {
                                        enviandoMensaje = false
                                    }
                                }
                            }
                        ) {
                            if (enviandoMensaje) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar")
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = "Debes ser amigo de ${p.nombre ?: "este deportista"} para ver y escribir comentarios en su tablón.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}