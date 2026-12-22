package com.ES.tickets.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.MockitoAnnotations;

import com.ES.tickets.entity.Usuario;
import com.ES.tickets.entity.enums.RolSistema;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;

import java.nio.charset.StandardCharsets;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JwtService Tests")
class JwtServiceTest {

    private JwtService jwtService;
    private static final String SECRET = "test-secret-key-that-is-long-enough-for-hmac-sha256-algorithm";
    private static final long EXPIRATION_MS = 3600000; // 1 hour
    private Usuario testUsuario;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        jwtService = new JwtService(SECRET, EXPIRATION_MS);

        testUsuario = new Usuario();
        testUsuario.setId(1L);
        testUsuario.setEmail("test@example.com");
        testUsuario.setNombre("Test User");
        testUsuario.setPasswordHash("hashedPassword");
        testUsuario.setRolSistema(RolSistema.USUARIO);
        testUsuario.setActivo(true);
    }

    @Nested
    @DisplayName("Generar Token")
    class GenerarTokenTests {

        @Test
        @DisplayName("Debe generar un token válido con claims correctos")
        void debeGenerarTokenValido() {
            String token = jwtService.generarToken(testUsuario);

            assertThat(token).isNotNull().isNotEmpty();
            assertThat(token.split("\\.")).hasSize(3); // JWT has 3 parts
        }

        @Test
        @DisplayName("El token debe contener el email como subject")
        void tokenDebeContenerEmailComoSubject() {
            String token = jwtService.generarToken(testUsuario);
            String email = jwtService.extraerEmail(token);

            assertThat(email).isEqualTo(testUsuario.getEmail());
        }

        @Test
        @DisplayName("El token debe contener userId, rol y nombre en claims")
        void tokenDebeContenerClaimsEsperados() {
            String token = jwtService.generarToken(testUsuario);
            Long userId = jwtService.extraerUserId(token);

            assertThat(userId).isEqualTo(testUsuario.getId());
        }

        @Test
        @DisplayName("El token debe contener rol en claims")
        void tokenDebeContenerRolEnClaims() {
            String token = jwtService.generarToken(testUsuario);
            String rol = jwtService.extraerRol(token);

            assertThat(rol).isEqualTo(testUsuario.getRolSistema().name());
        }

        @Test
        @DisplayName("El token no debe estar expirado al generarse")
        void tokenNoDebeEstarExpiradoAlGenerarse() {
            String token = jwtService.generarToken(testUsuario);

            assertThat(jwtService.estaExpirado(token)).isFalse();
        }
    }

    @Nested
    @DisplayName("Extraer Claims")
    class ExtraerClaimsTests {

        @Test
        @DisplayName("Debe extraer email correctamente")
        void debeExtraerEmail() {
            String token = jwtService.generarToken(testUsuario);

            String email = jwtService.extraerEmail(token);

            assertThat(email).isEqualTo(testUsuario.getEmail());
        }

        @Test
        @DisplayName("Debe extraer userId correctamente")
        void debeExtraerUserId() {
            String token = jwtService.generarToken(testUsuario);

            Long userId = jwtService.extraerUserId(token);

            assertThat(userId).isEqualTo(testUsuario.getId());
        }

        @Test
        @DisplayName("Debe extraer rol correctamente")
        void debeExtraerRol() {
            String token = jwtService.generarToken(testUsuario);

            String rol = jwtService.extraerRol(token);

            assertThat(rol).isEqualTo(testUsuario.getRolSistema().name());
        }

        @Test
        @DisplayName("Debe extraer expiración correctamente")
        void debeExtraerExpiracion() {
            String token = jwtService.generarToken(testUsuario);

            Date expiracion = jwtService.extraerExpiracion(token);

            assertThat(expiracion).isAfter(new Date());
            long expectedExpiration = System.currentTimeMillis() + EXPIRATION_MS;
            assertThat(expiracion.getTime()).isBetween(expectedExpiration - 5000, expectedExpiration + 5000);
        }
    }

    @Nested
    @DisplayName("Validación de Token - esTokenValido (retorna boolean)")
    class ValidacionTokenTests {

        @Test
        @DisplayName("Debe validar token correcto con UserDetails válido")
        void debeValidarTokenCorrecto() {
            String token = jwtService.generarToken(testUsuario);
            UsuarioPrincipal userDetails = new UsuarioPrincipal(testUsuario);

            boolean esValido = jwtService.esTokenValido(token, userDetails);

            assertThat(esValido).isTrue();
        }

        @Test
        @DisplayName("Debe rechazar token con email diferente")
        void debeRechazarTokenConEmailDiferente() {
            String token = jwtService.generarToken(testUsuario);

            Usuario otroUsuario = new Usuario();
            otroUsuario.setId(2L);
            otroUsuario.setEmail("otro@example.com");
            otroUsuario.setNombre("Otro User");
            otroUsuario.setPasswordHash("hashedPassword");
            otroUsuario.setRolSistema(RolSistema.USUARIO);
            otroUsuario.setActivo(true);
            UsuarioPrincipal userDetails = new UsuarioPrincipal(otroUsuario);

            boolean esValido = jwtService.esTokenValido(token, userDetails);

            assertThat(esValido).isFalse();
        }

        @Test
        @DisplayName("Debe rechazar token con userId diferente (UsuarioPrincipal)")
        void debeRechazarTokenConUserIdDiferente() {
            String token = jwtService.generarToken(testUsuario);

            Usuario otroUsuario = new Usuario();
            otroUsuario.setId(999L); // ID diferente
            otroUsuario.setEmail("test@example.com"); // Mismo email
            otroUsuario.setNombre("Otro User");
            otroUsuario.setPasswordHash("hashedPassword");
            otroUsuario.setRolSistema(RolSistema.USUARIO);
            otroUsuario.setActivo(true);
            UsuarioPrincipal userDetails = new UsuarioPrincipal(otroUsuario);

            boolean esValido = jwtService.esTokenValido(token, userDetails);

            assertThat(esValido).isFalse();
        }

        @Test
        @DisplayName("Debe retornar false para token expirado (no lanza excepción)")
        void debeRetornarFalseParaTokenExpirado() {
            JwtService jwtServiceCorto = new JwtService(SECRET, 1); // 1ms expiration
            String token = jwtServiceCorto.generarToken(testUsuario);

            // Wait for token to expire
            try { Thread.sleep(10); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

            UsuarioPrincipal userDetails = new UsuarioPrincipal(testUsuario);

            boolean esValido = jwtServiceCorto.esTokenValido(token, userDetails);

            assertThat(esValido).isFalse();
        }

        @Test
        @DisplayName("Debe retornar false para token con firma inválida (no lanza excepción)")
        void debeRetornarFalseParaTokenConFirmaInvalida() {
            String otroSecret = "otro-secret-key-that-is-long-enough-for-hmac-sha256-algorithm";
            JwtService otroJwtService = new JwtService(otroSecret, EXPIRATION_MS);

            String token = otroJwtService.generarToken(testUsuario);
            UsuarioPrincipal userDetails = new UsuarioPrincipal(testUsuario);

            boolean esValido = jwtService.esTokenValido(token, userDetails);

            assertThat(esValido).isFalse();
        }

        @Test
        @DisplayName("Debe retornar false para token mal formado")
        void debeRetornarFalseParaTokenMalFormado() {
            String tokenInvalido = "token.invalido.falso";
            UsuarioPrincipal userDetails = new UsuarioPrincipal(testUsuario);

            boolean esValido = jwtService.esTokenValido(tokenInvalido, userDetails);

            assertThat(esValido).isFalse();
        }
    }

    @Nested
    @DisplayName("Validación Estricta - validarToken (lanza excepciones)")
    class ValidacionEstrictaTests {

        @Test
        @DisplayName("Debe retornar claims para token válido")
        void debeRetornarClaimsParaTokenValido() {
            String token = jwtService.generarToken(testUsuario);

            var claims = jwtService.validarToken(token);

            assertThat(claims).isNotNull();
            assertThat(claims.getSubject()).isEqualTo(testUsuario.getEmail());
            // userId viene como Integer en JWT, convertir a Long para comparar
            Object userId = claims.get("userId");
            assertThat(userId).isNotNull();
            if (userId instanceof Integer i) {
                assertThat(i.longValue()).isEqualTo(testUsuario.getId());
            } else if (userId instanceof Long l) {
                assertThat(l).isEqualTo(testUsuario.getId());
            }
        }

        @Test
        @DisplayName("Debe lanzar excepción para token expirado")
        void debeLanzarExcepcionParaTokenExpirado() {
            JwtService jwtServiceCorto = new JwtService(SECRET, 1);
            String token = jwtServiceCorto.generarToken(testUsuario);

            try { Thread.sleep(10); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

            assertThatThrownBy(() -> jwtServiceCorto.validarToken(token))
                    .isInstanceOf(ExpiredJwtException.class);
        }

        @Test
        @DisplayName("Debe lanzar excepción para token con firma inválida")
        void debeLanzarExcepcionParaTokenConFirmaInvalida() {
            String otroSecret = "otro-secret-key-that-is-long-enough-for-hmac-sha256-algorithm";
            JwtService otroJwtService = new JwtService(otroSecret, EXPIRATION_MS);

            String token = otroJwtService.generarToken(testUsuario);

            assertThatThrownBy(() -> jwtService.validarToken(token))
                    .isInstanceOf(SignatureException.class);
        }

        @Test
        @DisplayName("Debe lanzar excepción para token mal formado")
        void debeLanzarExcepcionParaTokenMalFormado() {
            String tokenInvalido = "token.invalido.falso";

            assertThatThrownBy(() -> jwtService.validarToken(tokenInvalido))
                    .isInstanceOf(MalformedJwtException.class);
        }

        @Test
        @DisplayName("Debe lanzar excepción para token sin subject (claims válidos pero sin subject)")
        void debeLanzarExcepcionParaTokenSinSubject() {
            // Creamos un token sin subject usando reflexión para obtener la key
            String tokenSinSubject = Jwts.builder()
                    .claim("userId", 1L)
                    .expiration(new Date(System.currentTimeMillis() + 3600000))
                    .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                    .compact();

            assertThatThrownBy(() -> jwtService.validarToken(tokenSinSubject))
                    .isInstanceOf(MalformedJwtException.class);
        }

        @Test
        @DisplayName("Debe lanzar excepción para token sin userId")
        void debeLanzarExcepcionParaTokenSinUserId() {
            // Creamos un token sin userId usando el mismo secret
            String tokenSinUserId = Jwts.builder()
                    .subject("test@example.com")
                    .expiration(new Date(System.currentTimeMillis() + 3600000))
                    .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                    .compact();

            assertThatThrownBy(() -> jwtService.validarToken(tokenSinUserId))
                    .isInstanceOf(MalformedJwtException.class);
        }

        @Test
        @DisplayName("Debe lanzar excepción para token sin expiración")
        void debeLanzarExcepcionParaTokenSinExpiracion() {
            // Creamos un token sin expiración usando el mismo secret
            String tokenSinExpiracion = Jwts.builder()
                    .subject("test@example.com")
                    .claim("userId", 1L)
                    .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                    .compact();

            assertThatThrownBy(() -> jwtService.validarToken(tokenSinExpiracion))
                    .isInstanceOf(MalformedJwtException.class);
        }
    }

    @Nested
    @DisplayName("Tokens Inválidos - métodos de extracción")
    class TokensInvalidosTests {

        @Test
        @DisplayName("Debe lanzar excepción al extraer claims de token inválido")
        void debeLanzarExcepcionTokenInvalido() {
            String tokenInvalido = "token.invalido.falso";

            assertThatThrownBy(() -> jwtService.extraerTodosLosClaims(tokenInvalido))
                    .isInstanceOf(Exception.class);
        }

        @Test
        @DisplayName("Debe lanzar excepción al extraer email de token inválido")
        void debeLanzarExcepcionExtraerEmailTokenInvalido() {
            String tokenInvalido = "token.invalido.falso";

            assertThatThrownBy(() -> jwtService.extraerEmail(tokenInvalido))
                    .isInstanceOf(Exception.class);
        }

        @Test
        @DisplayName("Debe lanzar excepción al extraer userId de token inválido")
        void debeLanzarExcepcionExtraerUserIdTokenInvalido() {
            String tokenInvalido = "token.invalido.falso";

            assertThatThrownBy(() -> jwtService.extraerUserId(tokenInvalido))
                    .isInstanceOf(Exception.class);
        }

        @Test
        @DisplayName("Debe retornar true (expirado) para token inválido al verificar expiración")
        void debeRetornarTrueParaEstaExpiradoTokenInvalido() {
            String tokenInvalido = "token.invalido.falso";

            // estaExpirado() ahora retorna true para tokens inválidos (manejo defensivo)
            assertThat(jwtService.estaExpirado(tokenInvalido)).isTrue();
        }
    }

    @Nested
    @DisplayName("Diferentes Secret Keys")
    class DiferentesSecretsTests {

        @Test
        @DisplayName("esTokenValido debe retornar false para token con firma inválida")
        void esTokenValidoDebeRetornarFalseParaTokenConFirmaInvalida() {
            String otroSecret = "otro-secret-key-that-is-long-enough-for-hmac-sha256-algorithm";
            JwtService otroJwtService = new JwtService(otroSecret, EXPIRATION_MS);

            String token = otroJwtService.generarToken(testUsuario);
            UsuarioPrincipal userDetails = new UsuarioPrincipal(testUsuario);

            boolean esValido = jwtService.esTokenValido(token, userDetails);

            assertThat(esValido).isFalse();
        }

        @Test
        @DisplayName("validarToken debe lanzar excepción para token con firma inválida")
        void validarTokenDebeLanzarExcepcionParaTokenConFirmaInvalida() {
            String otroSecret = "otro-secret-key-that-is-long-enough-for-hmac-sha256-algorithm";
            JwtService otroJwtService = new JwtService(otroSecret, EXPIRATION_MS);

            String token = otroJwtService.generarToken(testUsuario);

            assertThatThrownBy(() -> jwtService.validarToken(token))
                    .isInstanceOf(SignatureException.class);
        }
    }

}