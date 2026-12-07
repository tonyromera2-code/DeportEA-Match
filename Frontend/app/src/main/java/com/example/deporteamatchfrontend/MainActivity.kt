package com.example.deporteamatchfrontend

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.deporteamatchfrontend.navigation.NavigationWrapper
import com.example.deporteamatchfrontend.ui.theme.DeportEAMatchFrontendTheme

/**
 * Actividad principal de la aplicación Android que carga el tema Material 3
 * y arranca el grafo de navegación en Jetpack Compose.
 *
 * @see "OET4 Interfaz Gráfica Nativa"
 * @see "RNF3 Usabilidad"
 * @see "RNF4 Compatibilidad y Portabilidad"
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DeportEAMatchFrontendTheme {
                NavigationWrapper()
            }
        }
    }
}