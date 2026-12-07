package com.example.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import java.util.TimeZone;

/**
 * Punto de entrada principal del servidor REST de DeportEA Match.
 * Arranca el contexto de Spring Boot y fija la zona horaria oficial de España
 * para que las validaciones de fechas no dependan de la hora UTC del servidor cloud.
 *
 * @see "RNF1 Arquitectura Cliente-Servidor"
 * @see "RNF8 Consistencia Horaria (Europe/Madrid)"
 */
@SpringBootApplication
public class BackendApplication {

    /**
     * Método principal que inicia la aplicación Spring Boot.
     *
     * @param args argumentos de línea de comandos recibidos al arrancar
     */
    public static void main(String[] args) {
        // Forzamos hora peninsular antes de levantar Spring para evitar desfases en Render
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Madrid"));
        SpringApplication.run(BackendApplication.class, args);
    }
}
