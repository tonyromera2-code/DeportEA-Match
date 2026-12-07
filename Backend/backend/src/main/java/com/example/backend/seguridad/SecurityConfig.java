package com.example.backend.seguridad;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuración global de seguridad de la API REST.
 * Define una arquitectura stateless basada en JWT, habilita BCrypt para el cifrado
 * de contraseñas y restringe todas las rutas privadas a usuarios autenticados.
 *
 * @see "OET3 Desarrollo de API REST"
 * @see "RNF2 Seguridad y Privacidad"
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtFilter jwtFilter;

    /**
     * Bean encargado de generar y comprobar hashes BCrypt para las contraseñas.
     *
     * @return implementacion {@link BCryptPasswordEncoder}
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Configura la cadena de filtros HTTP deshabilitando sesiones de servidor y CSRF
     * al tratarse de una API REST consumida mediante tokens Bearer.
     *
     * @param http constructor de seguridad HTTP de Spring
     * @return cadena de filtros configurada
     * @throws Exception si ocurre algún error de configuración
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Endpoints públicos de registro, verificación y login (CU 01)
                        .requestMatchers("/api/auth/**", "/error").permitAll()
                        // El resto de la API exige token JWT válido
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}