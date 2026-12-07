package com.example.deporteamatchfrontend.screen.eventos

import android.location.Geocoder
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.deporteamatchfrontend.data.Evento
import com.example.deporteamatchfrontend.ui.components.CATALOGO_ACTIVIDADES
import com.example.deporteamatchfrontend.ui.components.CATEGORIAS_ACTIVIDADES
import com.example.deporteamatchfrontend.ui.components.DeportEATopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.Locale

private fun String.normalizarTexto(): String {
    return Normalizer.normalize(this.lowercase().trim(), Normalizer.Form.NFD)
        .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
}

// Relación de municipios con sus pedanías y núcleos cercanos
private val PEDANIAS_POR_MUNICIPIO: Map<String, List<String>> = mapOf(
    "caravaca" to listOf(
        "caravaca", "caravaca de la cruz", "barranda", "archivel", "singla",
        "pinilla", "caneja", "navares", "la almudema", "almudema", "el moralejo",
        "moralejo", "los prados", "royos", "la encarnacion", "encarnacion",
        "fuentes del marques", "las fuentes", "benablon", "tarragoya"
    ),
    "cehegin" to listOf(
        "cehegin", "canara", "valentin", "campillo de los jimenez", "el chaparral",
        "burete", "algezares", "escobar"
    ),
    "bullas" to listOf(
        "bullas", "la copa", "copa de bullas", "salto del usero"
    ),
    "moratalla" to listOf(
        "moratalla", "benizar", "sabinar", "calasparra", "campo de san juan",
        "zaen", "la puerta", "otazo", "inazares"
    ),
    "calasparra" to listOf(
        "calasparra", "valentin", "el espinal", "cañada manzano"
    ),
    "murcia" to listOf(
        "murcia", "el palmar", "espinardo", "la alberca", "alcantarilla",
        "santomera", "beniajan", "cabezo de torres", "puente tocinos", "guadalupe",
        "la ñora", "sangonera", "algezares", "santo angel", "los garres",
        "torreaguera", "monteagudo", "churra", "sucina", "corvera"
    ),
    "cartagena" to listOf(
        "cartagena", "cabo de palos", "la manga", "los belones", "el algar",
        "la union", "pozo estrecho", "la palma", "isla plana", "la azohia",
        "canteras", "molinos marfagones", "perin", "tallante"
    ),
    "lorca" to listOf(
        "lorca", "la hoya", "puerto lumbreras", "zarcilla de ramos", "la paca",
        "coy", "aviles", "almendricos", "purias", "ramonete", "puntas de calnegre"
    )
)

private fun expandirTerminosBusqueda(terminoNormalizado: String): List<String> {
    if (terminoNormalizado.isBlank()) return emptyList()
    val resultado = linkedSetOf(terminoNormalizado)
    for ((claveMunicipio, localidades) in PEDANIAS_POR_MUNICIPIO) {
        if (terminoNormalizado.contains(claveMunicipio) || claveMunicipio.contains(terminoNormalizado)) {
            resultado.addAll(localidades)
        }
    }
    return resultado.toList()
}

private fun resolverCategoriaActividad(nombreActividad: String?): String {
    if (nombreActividad.isNullOrBlank()) return "Deportivas"
    val normalizada = nombreActividad.normalizarTexto()
    val encontrada = CATALOGO_ACTIVIDADES.find {
        val catNorm = it.nombre.normalizarTexto()
        catNorm.contains(normalizada) || normalizada.contains(catNorm)
    }
    return encontrada?.categoria ?: "Deportivas"
}

@Composable
fun ExplorarEventosScreen(
    eventosViewModel: EventosViewModel,
    notificaciones: List<String> = emptyList(),
    onPulsarNotificacion: ((String) -> Unit)? = null,
    onCerrarSesion: (() -> Unit)? = null,
    onAbrirDetalle: (Evento) -> Unit,
    onIrACrearEvento: () -> Unit
) {
    val todosEventos by eventosViewModel.eventosDisponibles.collectAsState()
    val cargando by eventosViewModel.cargando.collectAsState()
    val context = LocalContext.current

    // Caché de municipios resueltos por Geocoder para eventos que solo tenían nombre de pedanía/calle
    val municipiosGeocodificados = remember { mutableStateMapOf<Long, String>() }

    LaunchedEffect(todosEventos) {
        withContext(Dispatchers.IO) {
            val geocoder = Geocoder(context, Locale.getDefault())
            for (ev in todosEventos) {
                val id = ev.id ?: continue
                val ubi = ev.ubicacion?.trim() ?: continue
                if (ubi.isNotEmpty() && !municipiosGeocodificados.containsKey(id)) {
                    try {
                        @Suppress("DEPRECATION")
                        val resultados = geocoder.getFromLocationName("$ubi, España", 1)
                        if (!resultados.isNullOrEmpty()) {
                            val dir = resultados[0]
                            val infoExtra = listOfNotNull(
                                dir.locality,
                                dir.subAdminArea,
                                dir.adminArea
                            ).joinToString(" ")
                            if (infoExtra.isNotBlank()) {
                                withContext(Dispatchers.Main) {
                                    municipiosGeocodificados[id] = infoExtra
                                }
                            }
                        }
                    } catch (_: Exception) { }
                }
            }
        }
    }

    var consultaBusqueda by remember { mutableStateOf("") }
    var categoriaSeleccionada by remember { mutableStateOf("Todas") }
    var nivelSeleccionado by remember { mutableStateOf("Todos") }
    var soloConPlazas by remember { mutableStateOf(false) }

    val opcionesNivel = listOf(
        "Todos",
        "0-4 Principiante",
        "5-7 Intermedio",
        "8-10 Avanzado"
    )

    LaunchedEffect(Unit) {
        eventosViewModel.cargarEventosFiltrados()
    }

    val eventosFiltrados = remember(
        todosEventos,
        consultaBusqueda,
        categoriaSeleccionada,
        nivelSeleccionado,
        soloConPlazas,
        municipiosGeocodificados.size
    ) {
        val termino = consultaBusqueda.normalizarTexto()
        val terminosExpandidos = expandirTerminosBusqueda(termino)

        todosEventos.filter { ev ->
            val coincideTexto = if (termino.isEmpty()) true else {
                val municipioGeo = ev.id?.let { municipiosGeocodificados[it] }
                val indiceEvento = listOfNotNull(
                    ev.titulo,
                    ev.actividad,
                    ev.ubicacion,
                    municipioGeo,
                    ev.organizador?.nombre,
                    ev.fechaEvento?.replace("T", " "),
                    ev.nivelExigido
                ).joinToString(" ").normalizarTexto()

                terminosExpandidos.any { t -> indiceEvento.contains(t) }
            }

            val coincideCategoria = if (categoriaSeleccionada == "Todas") true else {
                resolverCategoriaActividad(ev.actividad).equals(categoriaSeleccionada, ignoreCase = true)
            }

            val coincideNivel = when (nivelSeleccionado) {
                "0-4 Principiante" -> ev.nivelExigido?.contains("Principiante", ignoreCase = true) == true
                "5-7 Intermedio" -> ev.nivelExigido?.contains("Intermedio", ignoreCase = true) == true
                "8-10 Avanzado" -> ev.nivelExigido?.contains("Avanzado", ignoreCase = true) == true
                else -> true
            }

            val coincidePlazas = if (!soloConPlazas) true else (ev.vacantes ?: 0) > 0

            coincideTexto && coincideCategoria && coincideNivel && coincidePlazas
        }
    }

    Scaffold(
        topBar = {
            DeportEATopBar(
                titulo = "Explorar",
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
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = consultaBusqueda,
                onValueChange = { consultaBusqueda = it },
                placeholder = { Text("Buscar por deporte, ciudad, pedanía, fecha...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
                trailingIcon = {
                    if (consultaBusqueda.isNotEmpty()) {
                        IconButton(onClick = { consultaBusqueda = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Borrar búsqueda")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CATEGORIAS_ACTIVIDADES.forEach { categoria ->
                    FilterChip(
                        selected = categoriaSeleccionada == categoria,
                        onClick = { categoriaSeleccionada = categoria },
                        label = { Text(categoria) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                opcionesNivel.forEach { nivel ->
                    FilterChip(
                        selected = nivelSeleccionado == nivel,
                        onClick = { nivelSeleccionado = nivel },
                        label = { Text(nivel) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = soloConPlazas,
                        onCheckedChange = { soloConPlazas = it }
                    )
                    Text("Solo con plazas libres", style = MaterialTheme.typography.bodySmall)
                }

                TextButton(onClick = { eventosViewModel.cargarEventosFiltrados() }) {
                    Text("Actualizar")
                }
            }

            if (cargando) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (eventosFiltrados.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No hay eventos disponibles con esos filtros.\n¡Pulsa + Crear evento para publicar el primero!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(eventosFiltrados) { evento ->
                        TarjetaEvento(evento = evento, onClick = { onAbrirDetalle(evento) })
                    }
                }
            }
        }
    }
}

@Composable
fun TarjetaEvento(evento: Evento, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = evento.titulo ?: "Sin título",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = onClick,
                    label = { Text("${evento.vacantes ?: 0} plazas") }
                )
            }

            Text(
                text = "${evento.actividad ?: ""} · Nivel: ${evento.nivelExigido ?: "Todos"}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(evento.ubicacion ?: "", style = MaterialTheme.typography.bodySmall)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${evento.fechaEvento?.replace("T", " ") ?: ""} (${evento.duracion ?: 60} min)",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Organiza: ${evento.organizador?.nombre ?: "Usuario"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}