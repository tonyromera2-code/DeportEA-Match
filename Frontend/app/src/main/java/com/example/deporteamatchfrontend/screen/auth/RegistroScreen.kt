package com.example.deporteamatchfrontend.screen.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.deporteamatchfrontend.ui.components.DeportEATopBar
import com.example.deporteamatchfrontend.ui.components.SelectorDeportesConNivel
import com.example.deporteamatchfrontend.ui.components.calcularNivelGlobal
import com.example.deporteamatchfrontend.ui.components.formatearDeportesABiografia

/**
 * Pantalla de registro de usuario en dos fases:
 * 1. Formulario de alta con selección de deportes y nivel 0-10.
 * 2. Verificación de correo electrónico mediante código de 6 dígitos.
 */
@Composable
fun RegistroScreen(
    authViewModel: AuthViewModel,
    navigateBack: () -> Unit
) {
    val cargando by authViewModel.cargando.collectAsState()
    val mensajeError by authViewModel.mensajeError.collectAsState()
    val mensajeInfo by authViewModel.mensajeInfo.collectAsState()
    val correoPendiente by authViewModel.correoPendienteVerificacion.collectAsState()

    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var confirmarContrasena by remember { mutableStateOf("") }
    var errorValidacion by remember { mutableStateOf<String?>(null) }
    var edad by remember { mutableStateOf("") }
    var deportesSeleccionados by remember { mutableStateOf(emptyMap<String, Int>()) }
    var notaExtra by remember { mutableStateOf("") }
    var codigoIntroducido by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            DeportEATopBar(
                titulo = if (correoPendiente == null) "Crear Cuenta" else "Verificar Correo",
                mostrarCampanita = false,
                navigateBack = {
                    authViewModel.cancelarVerificacion()
                    navigateBack()
                }
            )
        }
    ) { padding ->
        if (correoPendiente != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MarkEmailRead,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Confirma tu correo electrónico",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = mensajeInfo ?: "Introduce el código de 6 dígitos enviado a $correoPendiente",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = codigoIntroducido,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) codigoIntroducido = it },
                    label = { Text("Código de 6 dígitos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                if (mensajeError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = mensajeError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { authViewModel.verificarCodigo(codigoIntroducido) },
                    enabled = !cargando && codigoIntroducido.length == 6,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Verificar y Entrar", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(
                    enabled = !cargando,
                    onClick = { authViewModel.reenviarCodigoVerificacion() }
                ) {
                    Text("Reenviar código de verificación")
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre completo *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        autoCorrectEnabled = false
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = correo,
                    onValueChange = { correo = it },
                    label = { Text("Correo electrónico *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = contrasena,
                    onValueChange = {
                        contrasena = it
                        errorValidacion = null
                    },
                    label = { Text("Contraseña *") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = confirmarContrasena,
                    onValueChange = {
                        confirmarContrasena = it
                        errorValidacion = null
                    },
                    label = { Text("Repetir contraseña *") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = confirmarContrasena.isNotEmpty() && contrasena != confirmarContrasena,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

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
                Spacer(modifier = Modifier.height(14.dp))

                SelectorDeportesConNivel(
                    seleccionados = deportesSeleccionados,
                    onSeleccionChange = { deportesSeleccionados = it },
                    notaExtra = notaExtra,
                    onNotaExtraChange = { notaExtra = it }
                )

                val errorActual = errorValidacion ?: mensajeError
                if (errorActual != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorActual,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        when {
                            contrasena.length < 6 -> {
                                errorValidacion = "La contraseña debe tener al menos 6 caracteres"
                            }
                            contrasena != confirmarContrasena -> {
                                errorValidacion = "Las contraseñas introducidas no coinciden"
                            }
                            else -> {
                                errorValidacion = null
                                authViewModel.registrarUsuario(
                                    nombre = nombre.trim(),
                                    correo = correo.trim(),
                                    contrasena = contrasena,
                                    edadTexto = edad,
                                    nivelDeportivo = calcularNivelGlobal(deportesSeleccionados),
                                    biografia = formatearDeportesABiografia(deportesSeleccionados, notaExtra)
                                )
                            }
                        }
                    },
                    enabled = !cargando,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Registrarme", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(onClick = {
                    authViewModel.limpiarError()
                    navigateBack()
                }) {
                    Text("Ya tengo cuenta · Volver al inicio")
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}