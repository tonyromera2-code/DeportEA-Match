package com.example.backend.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

/**
 * Utilidad encargada de generar, firmar y verificar tokens JSON Web Token (JWT)
 * usando el algoritmo HMAC-SHA256.
 *
 * @see "OET3 Desarrollo de API REST"
 * @see "RNF2 Seguridad y Privacidad"
 */
@Component
public class JwtUtil {

    // Clave secreta de más de 256 bits para la firma HS256
    private static final String CLAVE_SECRETA = "claveMasSeguraQueLaBibliotecaDelVatican0";
    private static final long TIEMPO_EXPIRACION = 86_400_000L; // 24 horas en milisegundos

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(CLAVE_SECRETA.getBytes());
    }

    /**
     * Genera un token JWT firmado asociando el correo del usuario como subject.
     *
     * @param correo correo electrónico del usuario autenticado
     * @return cadena JWT compacta lista para enviar al cliente
     */
    public String generarToken(String correo) {
        return Jwts.builder()
                .setSubject(correo)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + TIEMPO_EXPIRACION))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * Extrae el correo electrónico almacenado dentro de un token válido.
     *
     * @param token token JWT recibido en la cabecera Authorization
     * @return correo del usuario propietario del token
     */
    public String extraerCorreo(String token) {
        return extraerClaims(token).getSubject();
    }

    /**
     * Comprueba que la firma del token sea íntegra y que no haya caducado.
     *
     * @param token token JWT a validar
     * @return {@code true} si el token es válido y vigente
     */
    public boolean validarToken(String token) {
        try {
            Claims claims = extraerClaims(token);
            return !claims.getExpiration().before(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    private Claims extraerClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}