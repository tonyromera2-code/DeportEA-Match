package com.example.deporteamatchfrontend.screen.eventos

import android.location.Address
import android.location.Geocoder
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.deporteamatchfrontend.data.Evento
import com.example.deporteamatchfrontend.ui.components.CATALOGO_ACTIVIDADES
import com.example.deporteamatchfrontend.ui.components.DeportEATopBar
import com.example.deporteamatchfrontend.ui.components.FilaBotonesNivel
import com.example.deporteamatchfrontend.ui.components.obtenerColoresNivel
import com.example.deporteamatchfrontend.ui.components.obtenerEtiquetaNivel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun String.normalizarBusqueda(): String {
    return Normalizer.normalize(this.lowercase().trim(), Normalizer.Form.NFD)
        .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
}

private fun construirUbicacionEnriquecida(textoUsuario: String, dir: Address): String {
    val base = textoUsuario.trim()
    val partesExtra = listOfNotNull(
        dir.subLocality,
        dir.locality,
        dir.postalCode,
        dir.subAdminArea,
        dir.adminArea
    ).map { it.trim() }.filter { it.isNotBlank() }.distinct()

    if (base.isBlank()) {
        return dir.getAddressLine(0) ?: partesExtra.joinToString(", ")
    }

    val baseNorm = base.normalizarBusqueda()
    val faltantes = partesExtra.filter { parte ->
        !baseNorm.contains(parte.normalizarBusqueda())
    }

    return if (faltantes.isEmpty()) base else "$base, ${faltantes.joinToString(", ")}"
}

/**
 * Pantalla dual para la publicación de nuevos encuentros y la edición de eventos
 * existentes, integrando catálogo por categorías, selector de nivel 0-10,
 * DatePicker/TimePicker y mapa interactivo de Google Maps con Geocoder.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CrearEditarEventoScreen(
    eventosViewModel: EventosViewModel,
    eventoEditar: Evento? = null,
    notificaciones: List<String> = emptyList(),
    notificacionesLeidas: Set<String> = emptySet(),
    onMarcarNotificacionLeida: ((String) -> Unit)? = null,
    onMarcarTodasLeidas: (() -> Unit)? = null,
    onPulsarNotificacion: ((String) -> Unit)? = null,
    onVolver: () -> Unit
) {
    val cargando by eventosViewModel.cargando.collectAsState()
    val mensajeError by eventosViewModel.mensajeError.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val categoriasDisponibles = remember {
        CATALOGO_ACTIVIDADES.map { it.categoria }.distinct() + "Otra actividad"
    }

    val categoriaInicial = remember(eventoEditar?.actividad) {
        val act = eventoEditar?.actividad
        if (act.isNullOrBlank()) {
            categoriasDisponibles.firstOrNull() ?: "Deportivas"
        } else {
            CATALOGO_ACTIVIDADES.find { it.nombre.equals(act, ignoreCase = true) }?.categoria
                ?: "Otra actividad"
        }
    }

    val nivelInicialInt = remember(eventoEditar?.nivelExigido) {
        val raw = eventoEditar?.nivelExigido ?: ""
        val match = """^(\d{1,2})/10""".toRegex().find(raw)
        when {
            match != null -> match.groupValues[1].toIntOrNull()?.coerceIn(0, 10) ?: 5
            raw.contains("Principiante", ignoreCase = true) -> 2
            raw.contains("Avanzado", ignoreCase = true) -> 8
            else -> 5
        }
    }

    val fechaHoraInicial = remember(eventoEditar?.fechaEvento) {
        try {
            if (!eventoEditar?.fechaEvento.isNullOrBlank()) {
                LocalDateTime.parse(eventoEditar!!.fechaEvento)
            } else {
                LocalDateTime.now(ZoneId.of("Europe/Madrid")).plusDays(1).withHour(18).withMinute(0).withSecond(0)
            }
        } catch (_: Exception) {
            LocalDateTime.now(ZoneId.of("Europe/Madrid")).plusDays(1).withHour(18).withMinute(0).withSecond(0)
        }
    }

    var titulo by remember { mutableStateOf(eventoEditar?.titulo ?: "") }
    var categoriaSeleccionada by remember { mutableStateOf(categoriaInicial) }
    var actividad by remember { mutableStateOf(eventoEditar?.actividad ?: "") }
    var menuActividadesAbierto by remember { mutableStateOf(false) }

    var nivelNumerico by remember { mutableIntStateOf(nivelInicialInt) }
    var vacantes by remember { mutableStateOf(eventoEditar?.vacantes?.toString() ?: "4") }
    var ubicacion by remember { mutableStateOf(eventoEditar?.ubicacion ?: "") }
    var ubicacionEnriquecidaAuto by remember { mutableStateOf<String?>(null) }
    var duracion by remember { mutableStateOf(eventoEditar?.duracion?.toString() ?: "60") }
    var resolviendoUbicacion by remember { mutableStateOf(false) }

    var fechaSeleccionada by remember { mutableStateOf(fechaHoraInicial.toLocalDate()) }
    var horaSeleccionada by remember { mutableStateOf(fechaHoraInicial.toLocalTime()) }

    var mostrarDatePicker by remember { mutableStateOf(false) }
    var mostrarTimePicker by remember { mutableStateOf(false) }

    var coordenadasPin by remember { mutableStateOf(LatLng(40.4168, -3.7038)) }
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(coordenadasPin, 6f)
    }
    val markerState = rememberMarkerState(position = coordenadasPin)

    LaunchedEffect(coordenadasPin) {
        markerState.position = coordenadasPin
        cameraState.position = CameraPosition.fromLatLngZoom(coordenadasPin, 15f)
    }

    LaunchedEffect(eventoEditar?.ubicacion) {
        if (!eventoEditar?.ubicacion.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                try {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    @Suppress("DEPRECATION")
                    val resultados = geocoder.getFromLocationName(eventoEditar!!.ubicacion!!, 1)
                    if (!resultados.isNullOrEmpty()) {
                        coordenadasPin = LatLng(resultados[0].latitude, resultados[0].longitude)
                    }
                } catch (_: Exception) { }
            }
        }
    }

    val formatoFecha = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val formatoHora = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val formatoIsoApi = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss") }

    val sugerenciasActividades = remember(categoriaSeleccionada, actividad) {
        val termino = actividad.normalizarBusqueda()
        if (termino.isEmpty()) {
            CATALOGO_ACTIVIDADES.filter { it.categoria == categoriaSeleccionada }
        } else {
            CATALOGO_ACTIVIDADES.filter {
                it.nombre.normalizarBusqueda().contains(termino) ||
                        it.categoria.normalizarBusqueda().contains(termino)
            }.sortedByDescending { it.categoria == categoriaSeleccionada }
        }
    }

    Scaffold(
        topBar = {
            DeportEATopBar(
                titulo = if (eventoEditar == null) "Publicar Evento" else "Editar Evento",
                notificaciones = notificaciones,
                notificacionesLeidas = notificacionesLeidas,
                onMarcarNotificacionLeida = onMarcarNotificacionLeida,
                onMarcarTodasLeidas = onMarcarTodasLeidas,
                onPulsarNotificacion = onPulsarNotificacion,
                navigateBack = {
                    eventosViewModel.limpiarMensajes()
                    onVolver()
                }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it },
                label = { Text("Título del encuentro *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Text("1. Categoría de actividad *", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categoriasDisponibles.forEach { cat ->
                    FilterChip(
                        selected = categoriaSeleccionada == cat,
                        onClick = {
                            if (categoriaSeleccionada != cat) {
                                categoriaSeleccionada = cat
                                actividad = ""
                                menuActividadesAbierto = cat != "Otra actividad"
                            }
                        },
                        label = { Text(cat) }
                    )
                }
            }

            Text("2. Selecciona o escribe la actividad *", style = MaterialTheme.typography.labelLarge)
            if (categoriaSeleccionada == "Otra actividad") {
                OutlinedTextField(
                    value = actividad,
                    onValueChange = { actividad = it },
                    label = { Text("Escribe el nombre de la actividad *") },
                    placeholder = { Text("Ej. Petanca, Orientación, Calistenia...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                ExposedDropdownMenuBox(
                    expanded = menuActividadesAbierto,
                    onExpandedChange = { menuActividadesAbierto = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = actividad,
                        onValueChange = { nuevoTexto ->
                            actividad = nuevoTexto
                            menuActividadesAbierto = true
                            val exacta = CATALOGO_ACTIVIDADES.find {
                                it.nombre.equals(nuevoTexto.trim(), ignoreCase = true)
                            }
                            if (exacta != null) {
                                categoriaSeleccionada = exacta.categoria
                            }
                        },
                        label = { Text("Busca o elige actividad *") },
                        placeholder = { Text("Escribe (ej. sende...) o despliega") },
                        singleLine = true,
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (actividad.isNotEmpty()) {
                                    IconButton(onClick = {
                                        actividad = ""
                                        menuActividadesAbierto = true
                                    }) {
                                        Icon(Icons.Default.Close, contentDescription = "Borrar actividad")
                                    }
                                }
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuActividadesAbierto)
                            }
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = menuActividadesAbierto,
                        onDismissRequest = { menuActividadesAbierto = false }
                    ) {
                        if (sugerenciasActividades.isEmpty()) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Usar \"${actividad.trim()}\" como actividad personalizada",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                onClick = { menuActividadesAbierto = false }
                            )
                        } else {
                            sugerenciasActividades.forEach { item ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(item.nombre)
                                            if (item.categoria != categoriaSeleccionada) {
                                                Text(
                                                    text = item.categoria,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        actividad = item.nombre
                                        categoriaSeleccionada = item.categoria
                                        menuActividadesAbierto = false
                                    }
                                )
                            }
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Otra actividad (escribir manualmente)...",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            onClick = {
                                menuActividadesAbierto = false
                                categoriaSeleccionada = "Otra actividad"
                                actividad = ""
                            }
                        )
                    }
                }
            }

            // Nivel recomendado del 0 al 10
            val etiquetaNivel = obtenerEtiquetaNivel(nivelNumerico)
            val (fondoNivel, textoNivel) = obtenerColoresNivel(nivelNumerico)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Nivel recomendado (0 a 10):", style = MaterialTheme.typography.labelLarge)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(fondoNivel)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$nivelNumerico/10 · $etiquetaNivel",
                        color = textoNivel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            FilaBotonesNivel(
                nivelActual = nivelNumerico,
                onNivelSeleccionado = { nivelNumerico = it }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = vacantes,
                    onValueChange = { if (it.all { c -> c.isDigit() }) vacantes = it },
                    label = { Text("Plazas totales *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = duracion,
                    onValueChange = { if (it.all { c -> c.isDigit() }) duracion = it },
                    label = { Text("Duración (min) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Fecha y hora del encuentro *", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { mostrarDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Seleccionar fecha",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Fecha", style = MaterialTheme.typography.labelSmall)
                            Text(fechaSeleccionada.format(formatoFecha), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                OutlinedCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { mostrarTimePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = "Seleccionar hora",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Hora", style = MaterialTheme.typography.labelSmall)
                            Text(horaSeleccionada.format(formatoHora), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = ubicacion,
                onValueChange = {
                    ubicacion = it
                    ubicacionEnriquecidaAuto = null
                },
                label = { Text("Punto de encuentro (escribe o marca en el mapa) *") },
                placeholder = { Text("Ej. Polideportivo Municipal, Parque Central, Calle Mayor...") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = {
                        if (ubicacion.isNotBlank()) {
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val geocoder = Geocoder(context, Locale.getDefault())
                                    @Suppress("DEPRECATION")
                                    val res = geocoder.getFromLocationName(ubicacion, 1)
                                    if (!res.isNullOrEmpty()) {
                                        val enriquecida = construirUbicacionEnriquecida(ubicacion, res[0])
                                        withContext(Dispatchers.Main) {
                                            coordenadasPin = LatLng(res[0].latitude, res[0].longitude)
                                            ubicacion = enriquecida
                                            ubicacionEnriquecidaAuto = enriquecida
                                        }
                                    }
                                } catch (_: Exception) { }
                            }
                        }
                    }) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Localizar y completar dirección")
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Pulsa sobre cualquier punto del mapa para fijar la ubicación (se detectarán municipio, zona, CP y región):",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraState,
                    onMapClick = { latLng ->
                        coordenadasPin = latLng
                        scope.launch(Dispatchers.IO) {
                            try {
                                val geocoder = Geocoder(context, Locale.getDefault())
                                @Suppress("DEPRECATION")
                                val direcciones = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
                                val direccionResuelta = if (!direcciones.isNullOrEmpty()) {
                                    construirUbicacionEnriquecida("", direcciones[0])
                                } else {
                                    String.format(Locale.US, "%.5f, %.5f", latLng.latitude, latLng.longitude)
                                }
                                withContext(Dispatchers.Main) {
                                    ubicacion = direccionResuelta
                                    ubicacionEnriquecidaAuto = direccionResuelta
                                }
                            } catch (_: Exception) {
                                withContext(Dispatchers.Main) {
                                    ubicacion = String.format(Locale.US, "%.5f, %.5f", latLng.latitude, latLng.longitude)
                                }
                            }
                        }
                    }
                ) {
                    Marker(
                        state = markerState,
                        title = "Punto de encuentro",
                        snippet = ubicacion.ifBlank { "Ubicación marcada" }
                    )
                }
            }

            if (mensajeError != null) {
                Text(
                    text = mensajeError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    val nivelFormateado = "$nivelNumerico/10 · ${obtenerEtiquetaNivel(nivelNumerico)}"
                    val fechaIsoEnviar = LocalDateTime.of(fechaSeleccionada, horaSeleccionada)
                        .format(formatoIsoApi)

                    scope.launch {
                        resolviendoUbicacion = true
                        val ubicacionFinal = if (ubicacionEnriquecidaAuto != null && ubicacion == ubicacionEnriquecidaAuto) {
                            ubicacion.trim()
                        } else if (ubicacion.isNotBlank()) {
                            withContext(Dispatchers.IO) {
                                try {
                                    val geocoder = Geocoder(context, Locale.getDefault())
                                    @Suppress("DEPRECATION")
                                    val res = geocoder.getFromLocationName(ubicacion.trim(), 1)
                                    if (!res.isNullOrEmpty()) {
                                        construirUbicacionEnriquecida(ubicacion, res[0])
                                    } else {
                                        ubicacion.trim()
                                    }
                                } catch (_: Exception) {
                                    ubicacion.trim()
                                }
                            }
                        } else {
                            ""
                        }
                        resolviendoUbicacion = false

                        if (eventoEditar == null) {
                            eventosViewModel.crearEvento(
                                titulo, actividad, nivelFormateado, vacantes, ubicacionFinal, fechaIsoEnviar, duracion,
                                onExito = onVolver
                            )
                        } else {
                            eventosViewModel.modificarEvento(
                                eventoEditar.id!!, titulo, actividad, nivelFormateado, vacantes, ubicacionFinal, fechaIsoEnviar, duracion,
                                onExito = onVolver
                            )
                        }
                    }
                },
                enabled = !cargando && !resolviendoUbicacion,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (eventoEditar == null) "Publicar Evento" else "Guardar Cambios",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (mostrarDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = fechaSeleccionada.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        fechaSeleccionada = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    mostrarDatePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (mostrarTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = horaSeleccionada.hour,
            initialMinute = horaSeleccionada.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { mostrarTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    horaSeleccionada = LocalTime.of(timePickerState.hour, timePickerState.minute)
                    mostrarTimePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarTimePicker = false }) { Text("Cancelar") }
            },
            text = { TimePicker(state = timePickerState) }
        )
    }
}