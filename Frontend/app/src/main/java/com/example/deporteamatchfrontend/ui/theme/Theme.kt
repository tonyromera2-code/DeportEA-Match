package com.example.deporteamatchfrontend.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = AzulMarinoLogo,
    onPrimary = Color.White,
    primaryContainer = AzulMarinoClaro,
    onPrimaryContainer = AzulMarinoOscuro,
    secondary = VerdeDeporteLogo,
    onSecondary = Color.White,
    secondaryContainer = VerdeDeporteClaro,
    onSecondaryContainer = VerdeDeporteOscuro,
    tertiary = CoralAcentoLogo,
    onTertiary = Color.White,
    tertiaryContainer = CoralAcentoClaro,
    onTertiaryContainer = Color(0xFF3E1203),
    background = FondoClaro,
    surface = SuperficieClara,
    surfaceVariant = Color(0xFFE9EEF5)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA6C8FF),
    onPrimary = AzulMarinoOscuro,
    primaryContainer = AzulMarinoLogo,
    onPrimaryContainer = AzulMarinoClaro,
    secondary = Color(0xFF96D59B),
    onSecondary = VerdeDeporteOscuro,
    secondaryContainer = VerdeDeporteLogo,
    onSecondaryContainer = VerdeDeporteClaro,
    tertiary = Color(0xFFFFB59D),
    onTertiary = Color(0xFF5C1900),
    tertiaryContainer = CoralAcentoLogo,
    onTertiaryContainer = CoralAcentoClaro,
    background = FondoOscuro,
    surface = SuperficieOscura
)

/**
 * Tema principal Material Design 3 de DeportEA Match con soporte automático
 * para modo claro y oscuro del sistema.
 *
 * @see "OET4 Interfaz Gráfica Nativa"
 * @see "RNF3 Usabilidad"
 */
@Composable
fun DeportEAMatchFrontendTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}