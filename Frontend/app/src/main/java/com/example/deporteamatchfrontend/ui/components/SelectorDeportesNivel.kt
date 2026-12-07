package com.example.deporteamatchfrontend.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Catálogo maestro de actividades (Deportivas, Sociodeportivas, Culturales,
 * Ocio y Con mascotas), utilidades de cálculo/parseo de nivel 0-10 y componentes
 * de selección y visualización de perfil deportivo.
 */
data class ActividadCatalogo(
    val nombre: String,
    val categoria: String
)

val CATEGORIAS_ACTIVIDADES = listOf(
    "Todas",
    "Deportivas",
    "Sociodeportivas",
    "Culturales",
    "Ocio",
    "Con mascotas"
)

val CATALOGO_ACTIVIDADES = listOf(
    // --- DEPORTIVAS (más practicadas a nivel estatal) ---
    ActividadCatalogo("Fútbol 11 / Fútbol 7", "Deportivas"),
    ActividadCatalogo("Fútbol Sala", "Deportivas"),
    ActividadCatalogo("Baloncesto", "Deportivas"),
    ActividadCatalogo("Pádel", "Deportivas"),
    ActividadCatalogo("Tenis", "Deportivas"),
    ActividadCatalogo("Running / Atletismo", "Deportivas"),
    ActividadCatalogo("Ciclismo de Carretera", "Deportivas"),
    ActividadCatalogo("MTB / Ciclismo de Montaña", "Deportivas"),
    ActividadCatalogo("Natación", "Deportivas"),
    ActividadCatalogo("Gimnasio / Musculación", "Deportivas"),
    ActividadCatalogo("Fitness / Clases Dirigidas", "Deportivas"),
    ActividadCatalogo("CrossFit / Funcional", "Deportivas"),
    ActividadCatalogo("Calistenia", "Deportivas"),
    ActividadCatalogo("Voleibol / Vóley Playa", "Deportivas"),
    ActividadCatalogo("Balonmano", "Deportivas"),
    ActividadCatalogo("Bádminton", "Deportivas"),
    ActividadCatalogo("Tenis de Mesa", "Deportivas"),
    ActividadCatalogo("Frontón / Pelota", "Deportivas"),
    ActividadCatalogo("Golf", "Deportivas"),
    ActividadCatalogo("Patinaje / Skate", "Deportivas"),
    ActividadCatalogo("Escalada / Rocódromo", "Deportivas"),
    ActividadCatalogo("Yoga / Pilates", "Deportivas"),
    ActividadCatalogo("Artes Marciales (Judo, Karate, Taekwondo)", "Deportivas"),
    ActividadCatalogo("Boxeo / Kickboxing", "Deportivas"),
    ActividadCatalogo("Piragüismo / Kayak / Paddle Surf", "Deportivas"),
    ActividadCatalogo("Surf / Windsurf / Vela", "Deportivas"),
    ActividadCatalogo("Esquí / Snowboard", "Deportivas"),
    ActividadCatalogo("Triatlón / Duatlón", "Deportivas"),
    ActividadCatalogo("Rugby", "Deportivas"),
    ActividadCatalogo("Hockey", "Deportivas"),

    // --- SOCIODEPORTIVAS Y NATURALEZA ---
    ActividadCatalogo("Senderismo / Rutas de Montaña", "Sociodeportivas"),
    ActividadCatalogo("Trail Running", "Sociodeportivas"),
    ActividadCatalogo("Carreras de Orientación", "Sociodeportivas"),
    ActividadCatalogo("Carreras Populares (5K / 10K / Media)", "Sociodeportivas"),
    ActividadCatalogo("Marcha Nórdica / Caminatas Saludables", "Sociodeportivas"),
    ActividadCatalogo("Cicloturismo / Quedadas en Bici", "Sociodeportivas"),
    ActividadCatalogo("Rutas en Patines en Grupo", "Sociodeportivas"),
    ActividadCatalogo("Quedadas Multideporte", "Sociodeportivas"),
    ActividadCatalogo("Torneos Amateur / Pachangas", "Sociodeportivas"),
    ActividadCatalogo("Gymkhanas y Juegos al Aire Libre", "Sociodeportivas"),
    ActividadCatalogo("Plogging (Deporte y Ecología)", "Sociodeportivas"),
    ActividadCatalogo("Acampada / Vivac en Naturaleza", "Sociodeportivas"),

    // --- CULTURALES ---
    ActividadCatalogo("Rutas Culturales y Patrimonio", "Culturales"),
    ActividadCatalogo("Visitas a Museos y Exposiciones", "Culturales"),
    ActividadCatalogo("Fotografía Urbana y Naturaleza", "Culturales"),
    ActividadCatalogo("Intercambio de Idiomas", "Culturales"),
    ActividadCatalogo("Cinefórum / Teatro / Artes Escénicas", "Culturales"),
    ActividadCatalogo("Conciertos y Música en Vivo", "Culturales"),
    ActividadCatalogo("Club de Lectura / Tertulias", "Culturales"),
    ActividadCatalogo("Talleres de Pintura / Cerámica", "Culturales"),
    ActividadCatalogo("Gastronomía y Catas Culturales", "Culturales"),
    ActividadCatalogo("Astronomía / Observación Nocturna", "Culturales"),

    // --- OCIO Y TIEMPO LIBRE ---
    ActividadCatalogo("Juegos de Mesa y Estrategia", "Ocio"),
    ActividadCatalogo("Juegos de Rol", "Ocio"),
    ActividadCatalogo("Ajedrez", "Ocio"),
    ActividadCatalogo("Escape Rooms", "Ocio"),
    ActividadCatalogo("Baile Social (Salsa, Bachata, Swing)", "Ocio"),
    ActividadCatalogo("Bolos / Billar / Dardos", "Ocio"),
    ActividadCatalogo("Senderismo Gastronómico / Ruta de Tapas", "Ocio"),
    ActividadCatalogo("Picnics y Quedadas en Parques", "Ocio"),
    ActividadCatalogo("Geocaching / Búsqueda del Tesoro", "Ocio"),
    ActividadCatalogo("Voluntariado Social y Comunitario", "Ocio"),

    // --- ACTIVIDADES CON MASCOTAS ---
    ActividadCatalogo("Paseos y Quedadas con Perros", "Con mascotas"),
    ActividadCatalogo("Senderismo con Mascotas (Dog Trekking)", "Con mascotas"),
    ActividadCatalogo("Canicross", "Con mascotas"),
    ActividadCatalogo("Agility / Entrenamiento Canino", "Con mascotas"),
    ActividadCatalogo("Bikejoring / Patinete con Perro", "Con mascotas"),
    ActividadCatalogo("Playas y Parques Caninos", "Con mascotas")
)

fun obtenerEtiquetaNivel(nivel: Int): String = when {
    nivel <= 4 -> "Principiante"
    nivel <= 7 -> "Intermedio"
    else -> "Avanzado"
}

fun obtenerColoresNivel(nivel: Int): Pair<Color, Color> = when {
    nivel <= 4 -> Color(0xFFE8F5E9) to Color(0xFF2E7D32) // 0-4 Principiante (Verde)
    nivel <= 7 -> Color(0xFFE3F2FD) to Color(0xFF1565C0) // 5-7 Intermedio (Azul)
    else -> Color(0xFFFFEBEE) to Color(0xFFC62828)       // 8-10 Avanzado (Rojo/Coral)
}

fun calcularNivelGlobal(seleccionados: Map<String, Int>): String {
    if (seleccionados.isEmpty()) return "Principiante"
    val media = seleccionados.values.average().roundToInt()
    return obtenerEtiquetaNivel(media)
}

fun formatearDeportesABiografia(
    seleccionados: Map<String, Int>,
    notaExtra: String
): String {
    val partes = mutableListOf<String>()
    if (seleccionados.isNotEmpty()) {
        val listaDeportes = seleccionados.entries.joinToString(", ") { (deporte, nivel) ->
            "$deporte ($nivel/10 - ${obtenerEtiquetaNivel(nivel)})"
        }
        partes.add("Deportes: $listaDeportes")
    }
    if (notaExtra.isNotBlank()) {
        partes.add("Sobre mí: ${notaExtra.trim()}")
    }
    return partes.joinToString("\n")
}

fun parsearBiografiaADeportes(biografia: String?): Pair<HashMap<String, Int>, String> {
    if (biografia.isNullOrBlank()) return hashMapOf<String, Int>() to ""

    val deportesMap = hashMapOf<String, Int>()
    var notaExtra = ""
    val regexDeporte = """^(.+?)\s*\((\d{1,2})/10""".toRegex()

    for (linea in biografia.lines()) {
        when {
            linea.startsWith("Deportes:") -> {
                val contenido = linea.removePrefix("Deportes:").trim()
                contenido.split(",").forEach { item ->
                    val match = regexDeporte.find(item.trim())
                    if (match != null) {
                        val nombre = match.groupValues[1].trim()
                        val nivel = match.groupValues[2].toIntOrNull()?.coerceIn(0, 10) ?: 5
                        deportesMap[nombre] = nivel
                    }
                }
            }
            linea.startsWith("Sobre mí:") -> {
                notaExtra = linea.removePrefix("Sobre mí:").trim()
            }
        }
    }

    if (deportesMap.isEmpty() && notaExtra.isEmpty()) {
        notaExtra = biografia.trim()
    }

    return deportesMap to notaExtra
}

@Composable
fun FilaBotonesNivel(
    nivelActual: Int,
    onNivelSeleccionado: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            (0..10).forEach { numero ->
                val seleccionado = numero == nivelActual
                val (_, colorActivo) = obtenerColoresNivel(numero)

                Surface(
                    onClick = { onNivelSeleccionado(numero) },
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp),
                    shape = RoundedCornerShape(7.dp),
                    color = if (seleccionado) {
                        colorActivo
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = numero.toString(),
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal,
                            color = if (seleccionado) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "0–4 Principiante",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "5–7 Intermedio",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "8–10 Avanzado",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SelectorDeportesConNivel(
    seleccionados: Map<String, Int>,
    onSeleccionChange: (Map<String, Int>) -> Unit,
    notaExtra: String,
    onNotaExtraChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filtroBusqueda by remember { mutableStateOf("") }
    var categoriaSeleccionada by remember { mutableStateOf("Todas") }
    var mostrarListaCompleta by remember { mutableStateOf(false) }

    // Estado para la opción "Otro deporte / actividad"
    var mostrarOtro by remember { mutableStateOf(false) }
    var nombreOtro by remember { mutableStateOf("") }
    var nivelOtro by remember { mutableIntStateOf(5) }

    val actividadesFiltradas = remember(filtroBusqueda, categoriaSeleccionada, mostrarListaCompleta) {
        val porCategoria = if (categoriaSeleccionada == "Todas") {
            CATALOGO_ACTIVIDADES
        } else {
            CATALOGO_ACTIVIDADES.filter { it.categoria == categoriaSeleccionada }
        }

        val porTexto = if (filtroBusqueda.isBlank()) {
            porCategoria
        } else {
            CATALOGO_ACTIVIDADES.filter {
                it.nombre.contains(filtroBusqueda.trim(), ignoreCase = true) ||
                        it.categoria.contains(filtroBusqueda.trim(), ignoreCase = true)
            }
        }

        if (filtroBusqueda.isBlank() && categoriaSeleccionada == "Todas" && !mostrarListaCompleta) {
            porTexto.take(16)
        } else {
            porTexto
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Elige tus deportes y actividades:",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )

        OutlinedTextField(
            value = filtroBusqueda,
            onValueChange = { filtroBusqueda = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Buscar (ej. orientación, mascotas, museos, pádel...)") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
            trailingIcon = {
                if (filtroBusqueda.isNotEmpty()) {
                    IconButton(onClick = { filtroBusqueda = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false
            )
        )

        // Filtro rápido por tipo de actividad
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CATEGORIAS_ACTIVIDADES.forEach { categoria ->
                FilterChip(
                    selected = categoriaSeleccionada == categoria && filtroBusqueda.isBlank(),
                    onClick = {
                        categoriaSeleccionada = categoria
                        filtroBusqueda = ""
                    },
                    label = { Text(categoria) }
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            actividadesFiltradas.forEach { actividad ->
                val estaSeleccionado = seleccionados.containsKey(actividad.nombre)
                FilterChip(
                    selected = estaSeleccionado,
                    onClick = {
                        val nuevoMapa = seleccionados.toMutableMap()
                        if (estaSeleccionado) {
                            nuevoMapa.remove(actividad.nombre)
                        } else {
                            nuevoMapa[actividad.nombre] = 5
                        }
                        onSeleccionChange(nuevoMapa)
                    },
                    label = { Text(actividad.nombre) },
                    leadingIcon = if (estaSeleccionado) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null
                )
            }

            if (filtroBusqueda.isBlank() && categoriaSeleccionada == "Todas") {
                AssistChip(
                    onClick = { mostrarListaCompleta = !mostrarListaCompleta },
                    label = {
                        Text(
                            if (mostrarListaCompleta) "Mostrar menos"
                            else "Ver todas (${CATALOGO_ACTIVIDADES.size})"
                        )
                    }
                )
            }

            // Opción siempre visible: Otro deporte / actividad
            FilterChip(
                selected = mostrarOtro,
                onClick = {
                    if (mostrarOtro) {
                        val limpia = nombreOtro.trim()
                        if (limpia.isNotEmpty()) {
                            val nuevoMapa = seleccionados.toMutableMap()
                            nuevoMapa.remove(limpia)
                            onSeleccionChange(nuevoMapa)
                        }
                        nombreOtro = ""
                        nivelOtro = 5
                        mostrarOtro = false
                    } else {
                        mostrarOtro = true
                    }
                },
                label = { Text("Otro deporte / actividad") },
                leadingIcon = {
                    Icon(
                        imageVector = if (mostrarOtro) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }

        // Cuadro desplegable al marcar "Otro deporte / actividad"
        if (mostrarOtro) {
            val etiquetaOtro = obtenerEtiquetaNivel(nivelOtro)
            val (fondoOtro, textoOtro) = obtenerColoresNivel(nivelOtro)

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Actividad personalizada",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(fondoOtro)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$nivelOtro/10 · $etiquetaOtro",
                                color = textoOtro,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = nombreOtro,
                        onValueChange = { nuevo ->
                            val anterior = nombreOtro.trim()
                            nombreOtro = nuevo
                            val actual = nuevo.trim()
                            val nuevoMapa = seleccionados.toMutableMap()
                            if (anterior.isNotEmpty() && anterior != actual) {
                                nuevoMapa.remove(anterior)
                            }
                            if (actual.isNotEmpty()) {
                                nuevoMapa[actual] = nivelOtro
                            }
                            onSeleccionChange(nuevoMapa)
                        },
                        label = { Text("Indica el tipo de deporte o actividad *") },
                        placeholder = { Text("Ej. Esgrima, Petanca, Cerámica, Surf...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            autoCorrectEnabled = false
                        )
                    )

                    FilaBotonesNivel(
                        nivelActual = nivelOtro,
                        onNivelSeleccionado = { numero ->
                            nivelOtro = numero
                            val actual = nombreOtro.trim()
                            if (actual.isNotEmpty()) {
                                val nuevoMapa = seleccionados.toMutableMap()
                                nuevoMapa[actual] = numero
                                onSeleccionChange(nuevoMapa)
                            }
                        }
                    )

                    if (nombreOtro.isNotBlank()) {
                        TextButton(
                            onClick = {
                                nombreOtro = ""
                                nivelOtro = 5
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Añadir otra actividad personalizada")
                        }
                    }
                }
            }
        }

        val tarjetasSeleccionadas = seleccionados.filterKeys { clave ->
            !(mostrarOtro && clave.equals(nombreOtro.trim(), ignoreCase = true))
        }

        if (tarjetasSeleccionadas.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = "Selecciona tu nivel del 0 al 10 en cada actividad:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            tarjetasSeleccionadas.forEach { (deporte, nivel) ->
                val etiqueta = obtenerEtiquetaNivel(nivel)
                val (fondoBadge, textoBadge) = obtenerColoresNivel(nivel)

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = deporte,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(fondoBadge)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$nivel/10 · $etiqueta",
                                    color = textoBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            IconButton(
                                onClick = {
                                    val nuevoMapa = seleccionados.toMutableMap()
                                    nuevoMapa.remove(deporte)
                                    onSeleccionChange(nuevoMapa)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Quitar $deporte",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        FilaBotonesNivel(
                            nivelActual = nivel,
                            onNivelSeleccionado = { numero ->
                                val nuevoMapa = seleccionados.toMutableMap()
                                nuevoMapa[deporte] = numero
                                onSeleccionChange(nuevoMapa)
                            }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = notaExtra,
            onValueChange = onNotaExtraChange,
            label = { Text("Sobre mí / Disponibilidad (opcional)") },
            placeholder = { Text("Ej. Suelo salir entre semana por la tarde...") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                autoCorrectEnabled = false
            )
        )
    }
}

@Composable
fun ListaDeportesPerfilCard(
    deportes: Map<String, Int>,
    notaExtra: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (deportes.isNotEmpty()) {
            Text(
                text = "Mis deportes y actividades",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            deportes.forEach { (deporte, nivel) ->
                val etiqueta = obtenerEtiquetaNivel(nivel)
                val (fondoBadge, textoBadge) = obtenerColoresNivel(nivel)

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = deporte,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(fondoBadge)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$nivel/10 · $etiqueta",
                                color = textoBadge,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (notaExtra.isNotBlank()) {
            Text(
                text = notaExtra,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}