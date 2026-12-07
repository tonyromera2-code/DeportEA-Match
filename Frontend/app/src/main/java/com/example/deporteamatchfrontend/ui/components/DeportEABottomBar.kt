package com.example.deporteamatchfrontend.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

private data class DestinoBottomBar(
    val indice: Int,
    val etiqueta: String,
    val iconoActivo: ImageVector,
    val iconoInactivo: ImageVector
)

/**
 * Barra de navegación inferior de tres secciones principales:
 * Explorar (0), Mis Eventos (1) y Perfil (2).
 */
@Composable
fun DeportEABottomBar(
    seccionActual: Int,
    onSeleccionarSeccion: (Int) -> Unit
) {
    val destinos = listOf(
        DestinoBottomBar(0, "Explorar", Icons.Filled.Search, Icons.Outlined.Search),
        DestinoBottomBar(1, "Mis Eventos", Icons.Filled.Event, Icons.Outlined.Event),
        DestinoBottomBar(2, "Perfil", Icons.Filled.Person, Icons.Outlined.Person)
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        destinos.forEach { destino ->
            val seleccionado = seccionActual == destino.indice
            NavigationBarItem(
                selected = seleccionado,
                onClick = { onSeleccionarSeccion(destino.indice) },
                icon = {
                    Icon(
                        imageVector = if (seleccionado) destino.iconoActivo else destino.iconoInactivo,
                        contentDescription = destino.etiqueta
                    )
                },
                label = { Text(destino.etiqueta) }
            )
        }
    }
}