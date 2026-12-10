package com.example.deporteamatchfrontend.screen.perfil

import android.app.Application
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.example.deporteamatchfrontend.data.MensajeMuro
import com.example.deporteamatchfrontend.data.ResumenAmistad
import com.example.deporteamatchfrontend.repository.ApiRepository
import com.example.deporteamatchfrontend.ui.components.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Pantalla del perfil personal del usuario: avatar, métricas de actividad,
 * bandejas desplegables de avisos, amigos/solicitudes, tablón de comentarios propio
 * y valoraciones recibidas, edición de deportes/nivel y eliminación definitiva de la cuenta.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun PerfilScreen(
    perfilViewModel: PerfilViewModel,
    abrirEnAmigos: Boolean = false,
    notificacionesLeidas: Set<String> = emptySet(),
    onMarcarNotificacionLeida: ((String) -> Unit)? = null,
    onMarcarTodasLeidas: (() -> Unit)? = null,
    onPulsarNotificacion: ((String) -> Unit)? = null,
    onVerPerfilUsuario: ((Long) -> Unit)? = null,
    navigateToLogin: () -> Unit
) {
    val context = LocalContext.current
    val socialRepository = remember { ApiRepository(context.applicationContext as Application) }
    val scope = rememberCoroutineScope()

    val perfil by perfilViewModel.perfil.collectAsState()
    val stats by perfilViewModel.estadisticas.collectAsState()
    val mensaje by perfilViewModel.mensaje.collectAsState()
    val cargando by perfilViewModel.cargando.collectAsState()
    val avisos = stats.notificaciones.orEmpty().filterNotNull()
    val valoracionesRecibidas = stats.valoracionesRecibidas.orEmpty()

    var solicitudesAmistad by remember { mutableStateOf<List<ResumenAmistad>>(emptyList()) }
    var listaAmigos by remember { mutableStateOf<List<ResumenAmistad>>(emptyList()) }
    var mensajesMiMuro by remember { mutableStateOf<List<MensajeMuro>>(emptyList()) }
    var nuevoMensajeMiMuro by remember { mutableStateOf("") }
    var enviandoMensajeMuro by remember { mutableStateOf(false) }
    var errorMuro by remember { mutableStateOf<String?>(null) }

    val miUsuarioId = remember(perfil?.id) {
        perfil?.id ?: socialRepository.obtenerUsuarioIdActual().takeIf { it > 0L }
    }

    suspend fun recargarMuroPropio(uid: Long) {
        try {
            val resMuro = socialRepository.obtenerPerfilPublico(uid)
            if (resMuro.isSuccessful && resMuro.body() != null) {
                mensajesMiMuro = resMuro.body()!!.mensajesMuro.orEmpty()
            }
        } catch (_: Exception) { }
    }

    fun recargarSocial() {
        scope.launch {
            try {
                val res = socialRepository.obtenerAmigosYSolicitudes()
                if (res.isSuccessful && res.body() != null) {
                    solicitudesAmistad = res.body()!!.solicitudesRecibidas.orEmpty()
                    listaAmigos = res.body()!!.amigos.orEmpty()
                }
            } catch (_: Exception) { }
            miUsuarioId?.let { recargarMuroPropio(it) }
        }
    }

    LaunchedEffect(Unit) {
        perfilViewModel.cargarDatosPerfil()
        recargarSocial()
    }

    // Refresco periódico del muro propio mientras el usuario está en su perfil
    LaunchedEffect(miUsuarioId) {
        val uid = miUsuarioId ?: return@LaunchedEffect
        recargarMuroPropio(uid)
        while (true) {
            delay(8_000)
            recargarMuroPropio(uid)
        }
    }

    val (deportesIniciales, notaInicial) = remember(perfil?.biografia) {
        parsearBiografiaADeportes(perfil?.biografia)
    }

    var nombre by remember(perfil) { mutableStateOf(perfil?.nombre ?: "") }
    var edad by remember(perfil) { mutableStateOf(perfil?.edad?.toString() ?: "") }
    var deportesSeleccionados by remember(deportesIniciales) {
        mutableStateOf(deportesIniciales.toMap())
    }
    var notaExtra by remember(notaInicial) { mutableStateOf(notaInicial) }
    var fotoSeleccionadaUri by remember { mutableStateOf<Uri?>(null) }

    var avisosExpandidos by remember { mutableStateOf(false) }
    var valoracionesExpandidas by remember { mutableStateOf(false) }
    var amigosExpandidos by remember(abrirEnAmigos) { mutableStateOf(abrirEnAmigos) }
    var muroExpandido by remember { mutableStateOf(true) }
    var confirmarEliminarCuenta by remember { mutableStateOf(false) }

    val selectorGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        fotoSeleccionadaUri = uri
    }

    val bytesFotoServidor = remember(perfil?.fotoPerfilBase64) {
        try {
            if (!perfil?.fotoPerfilBase64.isNullOrEmpty()) {
                Base64.decode(perfil!!.fotoPerfilBase64, Base64.DEFAULT)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    val modeloImagen: Any? = fotoSeleccionadaUri ?: bytesFotoServidor
    val verdeActivo = Color(0xFF2E7D32)

    Scaffold(
        topBar = {
            DeportEATopBar(
                titulo = "Mi Perfil",
                notificaciones = avisos,
                notificacionesLeidas = notificacionesLeidas,
                onMarcarNotificacionLeida = onMarcarNotificacionLeida,
                onMarcarTodasLeidas = onMarcarTodasLeidas,
                onPulsarNotificacion = { aviso ->
                    if (aviso.startsWith("🤝")) {
                        amigosExpandidos = true
                    } else if (aviso.startsWith("📝")) {
                        muroExpandido = true
                        miUsuarioId?.let { uid -> scope.launch { recargarMuroPropio(uid) } }
                    }
                    onPulsarNotificacion?.invoke(aviso)
                },
                onCerrarSesion = navigateToLogin
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable { selectorGaleria.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (modeloImagen != null) {
                    GlideImage(
                        model = modeloImagen,
                        contentDescription = "Foto de perfil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Subir foto",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Text(
                text = if (fotoSeleccionadaUri != null) "Nueva foto lista para guardar" else "Toca el círculo para cambiar foto",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Tarjeta de estadísticas
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stats.eventosCreados ?: 0}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Creados", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "(${stats.eventosCreadosAbiertos ?: 0} abiertos)",
                            style = MaterialTheme.typography.labelSmall,
                            color = verdeActivo,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stats.eventosParticipados ?: 0}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Inscritos", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "(${stats.eventosParticipadosAbiertos ?: 0} activos)",
                            style = MaterialTheme.typography.labelSmall,
                            color = verdeActivo,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { valoracionesExpandidas = !valoracionesExpandidas }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stats.valoracionMedia ?: "Nuevo",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text("Valoración", style = MaterialTheme.typography.labelMedium)
                        val totalVal = stats.totalValoraciones ?: 0
                        Text(
                            text = if (totalVal == 0) "Sin reseñas aún" else "($totalVal reseñas)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (totalVal == 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Desplegable plegable de avisos clicables
            if (avisos.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { avisosExpandidos = !avisosExpandidos },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Notifications, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Avisos de tus eventos (${avisos.size})",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Icon(
                                imageVector = if (avisosExpandidos) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Desplegar avisos"
                            )
                        }
                        if (avisosExpandidos) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                avisos.forEach { aviso ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onMarcarNotificacionLeida?.invoke(aviso)
                                                if (aviso.startsWith("🤝")) {
                                                    amigosExpandidos = true
                                                } else if (aviso.startsWith("📝")) {
                                                    muroExpandido = true
                                                    miUsuarioId?.let { uid -> scope.launch { recargarMuroPropio(uid) } }
                                                }
                                                onPulsarNotificacion?.invoke(aviso)
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = aviso,
                                                style = MaterialTheme.typography.bodySmall
                                            )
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
                    }
                }
            }

            // Desplegable de Amigos y Solicitudes
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { amigosExpandidos = !amigosExpandidos },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Mis Amigos (${listaAmigos.size})",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (solicitudesAmistad.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "· ${solicitudesAmistad.size} solicitud(es)",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Icon(
                            imageVector = if (amigosExpandidos) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Desplegar amigos"
                        )
                    }

                    if (amigosExpandidos) {
                        Spacer(modifier = Modifier.height(8.dp))

                        if (solicitudesAmistad.isNotEmpty()) {
                            Text(
                                text = "Solicitudes pendientes",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            solicitudesAmistad.forEach { sol ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                sol.usuarioId?.let { onVerPerfilUsuario?.invoke(it) }
                                            }
                                    ) {
                                        Text(
                                            text = sol.nombre ?: "Deportista",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "Nivel ${sol.nivelDeportivo ?: "Intermedio"} · Ver perfil",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Button(
                                            onClick = {
                                                sol.amistadId?.let { id ->
                                                    scope.launch {
                                                        socialRepository.aceptarAmistad(id)
                                                        recargarSocial()
                                                        perfilViewModel.cargarDatosPerfil()
                                                    }
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Aceptar", style = MaterialTheme.typography.labelSmall)
                                        }
                                        IconButton(onClick = {
                                            sol.amistadId?.let { id ->
                                                scope.launch {
                                                    socialRepository.eliminarAmistad(id)
                                                    recargarSocial()
                                                    perfilViewModel.cargarDatosPerfil()
                                                }
                                            }
                                        }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Rechazar",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        }

                        if (listaAmigos.isEmpty()) {
                            Text(
                                text = "Aún no tienes amigos añadidos. Entra en un evento y pulsa sobre el nombre de cualquier participante para ver su perfil y enviarle solicitud.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            listaAmigos.forEach { amigo ->
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            amigo.usuarioId?.let { onVerPerfilUsuario?.invoke(it) }
                                        }
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = amigo.nombre ?: "Amigo",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "Nivel ${amigo.nivelDeportivo ?: "Intermedio"} · Toca para abrir su muro",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Ver perfil"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tablón de comentarios de mi perfil (RF 13)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                muroExpandido = !muroExpandido
                                if (muroExpandido) {
                                    miUsuarioId?.let { uid -> scope.launch { recargarMuroPropio(uid) } }
                                }
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Forum,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tablón de comentarios de mi perfil (${mensajesMiMuro.size})",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Icon(
                            imageVector = if (muroExpandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Desplegar tablón"
                        )
                    }

                    if (muroExpandido) {
                        Spacer(modifier = Modifier.height(8.dp))

                        if (mensajesMiMuro.isEmpty()) {
                            Text(
                                text = "Aún no tienes comentarios en tu tablón. Cuando tus amigos te escriban en tu perfil aparecerán aquí.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                mensajesMiMuro.forEach { m ->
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
                                                        enabled = m.autorId != null && m.autorId != miUsuarioId
                                                    ) {
                                                        m.autorId?.let { onVerPerfilUsuario?.invoke(it) }
                                                    }
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = m.fecha?.replace("T", " ")?.take(16) ?: "",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                    if (m.id != null) {
                                                        IconButton(
                                                            onClick = {
                                                                scope.launch {
                                                                    val resDel = socialRepository.eliminarMensajeMuro(m.id)
                                                                    if (resDel.isSuccessful) {
                                                                        miUsuarioId?.let { recargarMuroPropio(it) }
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
                        }

                        if (errorMuro != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = errorMuro!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = nuevoMensajeMiMuro,
                                onValueChange = {
                                    nuevoMensajeMiMuro = it
                                    errorMuro = null
                                },
                                placeholder = { Text("Escribe en tu tablón...") },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                enabled = nuevoMensajeMiMuro.isNotBlank() && !enviandoMensajeMuro && miUsuarioId != null,
                                onClick = {
                                    val uid = miUsuarioId ?: return@IconButton
                                    val txt = nuevoMensajeMiMuro.trim()
                                    scope.launch {
                                        enviandoMensajeMuro = true
                                        errorMuro = null
                                        try {
                                            val res = socialRepository.publicarEnMuro(uid, txt)
                                            if (res.isSuccessful) {
                                                nuevoMensajeMiMuro = ""
                                                recargarMuroPropio(uid)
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
                                            enviandoMensajeMuro = false
                                        }
                                    }
                                }
                            ) {
                                if (enviandoMensajeMuro) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Publicar en mi tablón")
                                }
                            }
                        }
                    }
                }
            }

            // Desplegable de valoraciones recibidas
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { valoracionesExpandidas = !valoracionesExpandidas },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Valoraciones recibidas (${valoracionesRecibidas.size})",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Icon(
                            imageVector = if (valoracionesExpandidas) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Desplegar valoraciones"
                        )
                    }
                    if (valoracionesExpandidas) {
                        Spacer(modifier = Modifier.height(8.dp))
                        if (valoracionesRecibidas.isEmpty()) {
                            Text(
                                text = "Todavía no has recibido valoraciones. Cuando participes en eventos y finalicen, tus compañeros podrán puntuarte.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            valoracionesRecibidas.forEach { valItem ->
                                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = valItem.evaluadorNombre ?: "Compañero",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Row {
                                        val pts = valItem.puntuacion ?: 5
                                        repeat(5) { idx ->
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = if (idx < pts) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                if (!valItem.eventoTitulo.isNullOrBlank()) {
                                    Text(
                                        text = "Evento: ${valItem.eventoTitulo}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (!valItem.nota.isNullOrBlank()) {
                                    Text(
                                        text = valItem.nota,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (deportesIniciales.isNotEmpty() || notaInicial.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    ListaDeportesPerfilCard(
                        deportes = deportesIniciales,
                        notaExtra = notaInicial,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    autoCorrectEnabled = false
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = edad,
                onValueChange = { nuevo ->
                    if (nuevo.all { it.isDigit() } && nuevo.length <= 3) {
                        edad = nuevo
                    }
                },
                label = { Text("Edad") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            SelectorDeportesConNivel(
                seleccionados = deportesSeleccionados,
                onSeleccionChange = { deportesSeleccionados = it },
                notaExtra = notaExtra,
                onNotaExtraChange = { notaExtra = it }
            )

            if (mensaje != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(mensaje!!, color = MaterialTheme.colorScheme.primary)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val nivelCalculado = calcularNivelGlobal(deportesSeleccionados)
                    val biografiaFormateada = formatearDeportesABiografia(deportesSeleccionados, notaExtra)
                    perfilViewModel.actualizarPerfil(
                        nombre.trim(),
                        edad.trim(),
                        nivelCalculado,
                        biografiaFormateada,
                        fotoSeleccionadaUri
                    )
                },
                enabled = !cargando,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Guardar Cambios", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { confirmarEliminarCuenta = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Eliminar mi cuenta")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (confirmarEliminarCuenta) {
        AlertDialog(
            onDismissRequest = { confirmarEliminarCuenta = false },
            title = { Text("Eliminar cuenta permanentemente") },
            text = {
                Text("¿Estás seguro? Esta acción es irreversible y eliminará permanentemente tu perfil, tus eventos creados, tus reservas, tus amistades y tus comentarios y valoraciones asociadas.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmarEliminarCuenta = false
                        perfilViewModel.eliminarCuenta(onExito = navigateToLogin)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Sí, eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminarCuenta = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}