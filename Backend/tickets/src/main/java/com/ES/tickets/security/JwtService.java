package com.ES.tickets.security;

import com.ES.tickets.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.function.Function;

@Service
public class JwtService {
    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs
    ) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    public String generarToken(Usuario usuario) {
        Date ahora = new Date();
        Date expiration = new Date(ahora.getTime() + expirationMs);

        return Jwts.builder()
                .subject(usuario.getEmail())
                .claims(Map.of(
                        "userId", usuario.getId(),
                        "rol", usuario.getRolSistema().name(),
                        "nombre", usuario.getNombre()
                ))
                .issuedAt(ahora)
                .expiration(expiration)
                .signWith(signingKey)
                .compact();
    }

    public String extraerEmail(String token) {
        return extraerClaim(token, Claims::getSubject);
    }

    public Long extraerUserId(String token) {
        Claims claims = extraerTodosLosClaims(token);
        Object id = claims.get("userId");
        if (id instanceof Integer i) return i.longValue();
        if (id instanceof Long l) return l;
        return Long.valueOf(String.valueOf(id));
    }

    public String extraerRol(String token) {
        return extraerClaim(token, claims -> claims.get("rol", String.class));
    }

    /**
     * Valida el token completamente: firma, expiración, claims obligatorios y coincidencia con userDetails
     */
    public boolean esTokenValido(String token, UserDetails userDetails) {
        try {
            final String email = extraerEmail(token);
            final Long userId = extraerUserId(token);

            // Validar coincidencia de email
            if (!email.equalsIgnoreCase(userDetails.getUsername())) {
                return false;
            }

            // Validar coincidencia de userId si el userDetails es UsuarioPrincipal
            if (userDetails instanceof UsuarioPrincipal principal) {
                if (!userId.equals(principal.getId())) {
                    return false;
                }
            }

            // Validar expiración
            return !estaExpirado(token);
        } catch (ExpiredJwtException | MalformedJwtException | SignatureException | UnsupportedJwtException e) {
            return false;
        }
    }

    /**
     * Valida solo estructura y firma del token (sin userDetails), lanza excepción si inválido
     */
    public Claims validarToken(String token) {
        try {
            Claims claims = extraerTodosLosClaims(token);

            // Validar claims obligatorios
            if (claims.getSubject() == null || claims.getSubject().isBlank()) {
                throw new MalformedJwtException("Token sin subject (email)");
            }
            if (claims.get("userId") == null) {
                throw new MalformedJwtException("Token sin claim 'userId'");
            }
            if (claims.getExpiration() == null) {
                throw new MalformedJwtException("Token sin expiración");
            }

            return claims;
        } catch (ExpiredJwtException e) {
            throw new ExpiredJwtException(e.getHeader(), e.getClaims(), "Token expirado");
        } catch (SignatureException e) {
            throw new SignatureException("Firma de token inválida");
        } catch (MalformedJwtException | UnsupportedJwtException e) {
            throw new MalformedJwtException("Token mal formado: " + e.getMessage());
        }
    }

    public boolean estaExpirado(String token) {
        try {
            return extraerExpiracion(token).before(new Date());
        } catch (Exception e) {
            return true; // Si no se puede leer la expiración, considerar expirado
        }
    }

    public Date extraerExpiracion(String token) {
        return extraerClaim(token, Claims::getExpiration);
    }

    public <T> T extraerClaim(String token, Function<Claims, T> resolver) {
        Claims claims = extraerTodosLosClaims(token);
        return resolver.apply(claims);
    }

    public Claims extraerTodosLosClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
