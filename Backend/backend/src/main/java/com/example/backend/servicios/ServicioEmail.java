package com.example.backend.servicios;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Servicio encargado del envío de correos transaccionales mediante la API REST HTTPS de Brevo.
 * Se utiliza comunicación HTTPS en lugar de SMTP tradicional para evitar bloqueos de puertos
 * salientes en servidores cloud como Render.
 *
 * @see "RF1 Registro y autenticación"
 * @see "RNF7 Despliegue Cloud y Correo Transaccional"
 * @see "RN10 Verificación de Cuenta por Correo Electrónico"
 */
@Service
public class ServicioEmail {

    @Value("${BREVO_API_KEY:}")
    private String brevoApiKey;

    @Value("${spring.mail.username:tony.romera2@gmail.com}")
    private String remitente;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    /**
     * Envía el código numérico de 6 dígitos necesario para activar una cuenta recién creada.
     *
     * @param destinatario correo del usuario
     * @param nombre       nombre del destinatario
     * @param codigo       código de verificación de 6 dígitos
     * @return {@code true} si la API de Brevo aceptó el envío
     */
    public boolean enviarCodigoVerificacion(String destinatario, String nombre, String codigo) {
        String asunto = "Código de verificación - DeportEA Match";
        String cuerpoTexto = "¡Hola " + nombre + "!\n\n" +
                "Para activar tu cuenta en DeportEA Match, introduce el siguiente código de verificación en la aplicación:\n\n" +
                "CÓDIGO: " + codigo + "\n\n" +
                "Si no has solicitado este registro, ignora este mensaje.\n\n" +
                "Un saludo,\nEl equipo de DeportEA Match";

        return enviarCorreoHttps(destinatario, nombre, asunto, cuerpoTexto);
    }

    /**
     * Envía una contraseña temporal cuando el usuario solicita recuperar su acceso.
     *
     * @param destinatario  correo asociado a la cuenta
     * @param nombre        nombre del usuario
     * @param claveTemporal nueva contraseña generada temporalmente
     * @return {@code true} si el correo se envió correctamente
     */
    public boolean enviarRecuperacionContrasena(String destinatario, String nombre, String claveTemporal) {
        String asunto = "Recuperación de contraseña - DeportEA Match";
        String cuerpoTexto = "Hola " + nombre + ",\n\n" +
                "Has solicitado restablecer tu contraseña en DeportEA Match.\n" +
                "Tu nueva contraseña temporal es:\n\n" +
                claveTemporal + "\n\n" +
                "Inicia sesión con ella y podrás cambiarla desde tu perfil cuando quieras.\n\n" +
                "Un saludo,\nEl equipo de DeportEA Match";

        return enviarCorreoHttps(destinatario, nombre, asunto, cuerpoTexto);
    }

    private boolean enviarCorreoHttps(String destinatario, String nombre, String asunto, String texto) {
        if (brevoApiKey == null || brevoApiKey.isBlank()) {
            System.err.println("Error enviando correo: falta configurar la variable BREVO_API_KEY");
            return false;
        }
        try {
            String jsonPayload = "{"
                    + "\"sender\":{\"name\":\"DeportEA Match\",\"email\":\"" + escaparJson(remitente) + "\"},"
                    + "\"to\":[{\"email\":\"" + escaparJson(destinatario) + "\",\"name\":\"" + escaparJson(nombre) + "\"}],"
                    + "\"subject\":\"" + escaparJson(asunto) + "\","
                    + "\"textContent\":\"" + escaparJson(texto) + "\""
                    + "}";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                    .timeout(Duration.ofSeconds(15))
                    .header("accept", "application/json")
                    .header("api-key", brevoApiKey.trim())
                    .header("content-type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return true;
            } else {
                System.err.println("Error API Brevo (" + response.statusCode() + "): " + response.body());
                return false;
            }
        } catch (Exception e) {
            System.err.println("Error enviando el correo por HTTPS: " + e.getMessage());
            return false;
        }
    }

    private String escaparJson(String valor) {
        if (valor == null) return "";
        return valor.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }
}