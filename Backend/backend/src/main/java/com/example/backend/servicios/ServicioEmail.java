package com.example.backend.servicios;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class ServicioEmail {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String remitente;

    public boolean enviarCodigoVerificacion(String destinatario, String nombre, String codigo) {
        if (mailSender == null || remitente == null || remitente.isBlank()) {
            return false;
        }
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(destinatario);
            mensaje.setSubject("Código de verificación - DeportEA Match");
            mensaje.setText(
                    "¡Hola " + nombre + "!\n\n" +
                            "Para activar tu cuenta en DeportEA Match, introduce el siguiente código de verificación en la aplicación:\n\n" +
                            "CÓDIGO: " + codigo + "\n\n" +
                            "Si no has solicitado este registro, ignora este mensaje.\n\n" +
                            "Un saludo,\nEl equipo de DeportEA Match"
            );
            mailSender.send(mensaje);
            return true;
        } catch (Exception e) {
            System.err.println("Error enviando el correo de verificación: " + e.getMessage());
            return false;
        }
    }

    public boolean enviarRecuperacionContrasena(String destinatario, String nombre, String claveTemporal) {
        if (mailSender == null || remitente == null || remitente.isBlank()) {
            return false;
        }
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(destinatario);
            mensaje.setSubject("Recuperación de contraseña - DeportEA Match");
            mensaje.setText(
                    "Hola " + nombre + ",\n\n" +
                            "Has solicitado restablecer tu contraseña en DeportEA Match.\n" +
                            "Tu nueva contraseña temporal es:\n\n" +
                            claveTemporal + "\n\n" +
                            "Inicia sesión con ella y podrás cambiarla desde tu perfil cuando quieras.\n\n" +
                            "Un saludo,\nEl equipo de DeportEA Match"
            );
            mailSender.send(mensaje);
            return true;
        } catch (Exception e) {
            System.err.println("Error enviando el correo de recuperación: " + e.getMessage());
            return false;
        }
    }
}