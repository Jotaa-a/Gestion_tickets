package com.ES.tickets.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("JwtAuthenticationFilter Tests")
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;
    @Mock
    private CustomUserDetailService userDetailService;
    @Mock
    private HandlerExceptionResolver resolver;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private UsuarioPrincipal userDetails;
    private String validToken = "valid.token.here";

    @BeforeEach
    void setUp() {
        // Create test user
        com.ES.tickets.entity.Usuario usuario = new com.ES.tickets.entity.Usuario();
        usuario.setId(1L);
        usuario.setEmail("test@example.com");
        usuario.setNombre("Test User");
        usuario.setPasswordHash("hashedPassword");
        usuario.setRolSistema(com.ES.tickets.entity.enums.RolSistema.USUARIO);
        usuario.setActivo(true);

        userDetails = new UsuarioPrincipal(usuario);

        // Clear security context
        SecurityContextHolder.clearContext();
    }

    @Nested
    @DisplayName("Sin Header Authorization")
    class SinHeaderAuthorizationTests {

        @Test
        @DisplayName("Debe continuar filtro sin header Authorization")
        void debeContinuarFiltroSinHeaderAuthorization() throws ServletException, IOException {
            when(request.getHeader("Authorization")).thenReturn(null);

            jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);
            verifyNoInteractions(jwtService, userDetailService);
        }

        @Test
        @DisplayName("Debe continuar filtro con header Authorization que no empieza con Bearer")
        void debeContinuarFiltroSinBearerPrefix() throws ServletException, IOException {
            when(request.getHeader("Authorization")).thenReturn("Basic dXNlcjpwYXNz");

            jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);
            verifyNoInteractions(jwtService, userDetailService);
        }
    }

    @Nested
    @DisplayName("Con Token Válido")
    class ConTokenValidoTests {

        @Test
        @DisplayName("Debe autenticar usuario cuando token es válido")
        void debeAutenticarUsuarioCuandoTokenEsValido() throws ServletException, IOException {
            when(request.getHeader("Authorization")).thenReturn("Bearer " + validToken);
            when(jwtService.extraerEmail(validToken)).thenReturn("test@example.com");
            when(userDetailService.loadUserByUsername("test@example.com")).thenReturn(userDetails);
            when(jwtService.esTokenValido(validToken, userDetails)).thenReturn(true);

            jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            assertThat(auth).isNotNull();
            assertThat(auth.getPrincipal()).isEqualTo(userDetails);
        }

        @Test
        @DisplayName("No debe autenticar si ya hay autenticación en contexto")
        void noDebeAutenticarSiYaHayAutenticacion() throws ServletException, IOException {
            // Set existing authentication
            Authentication existingAuth = mock(Authentication.class);
            SecurityContextHolder.getContext().setAuthentication(existingAuth);

            when(request.getHeader("Authorization")).thenReturn("Bearer " + validToken);
            when(jwtService.extraerEmail(validToken)).thenReturn("test@example.com");

            jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);
            verify(userDetailService, never()).loadUserByUsername(anyString());
            // Should keep existing authentication
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(existingAuth);
        }
    }

    @Nested
    @DisplayName("Token Inválido o Expirado")
    class TokenInvalidoTests {

        @Test
        @DisplayName("Debe continuar filtro cuando extraerEmail lanza excepción")
        void debeContinuarFiltroCuandoExtraerEmailLanzaExcepcion() throws ServletException, IOException {
            when(request.getHeader("Authorization")).thenReturn("Bearer " + validToken);
            when(jwtService.extraerEmail(validToken)).thenThrow(new RuntimeException("Invalid token"));

            jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);
            verify(userDetailService, never()).loadUserByUsername(anyString());
        }

        @Test
        @DisplayName("No debe autenticar si token no es válido")
        void noDebeAutenticarSiTokenNoEsValido() throws ServletException, IOException {
            when(request.getHeader("Authorization")).thenReturn("Bearer " + validToken);
            when(jwtService.extraerEmail(validToken)).thenReturn("test@example.com");
            when(userDetailService.loadUserByUsername("test@example.com")).thenReturn(userDetails);
            when(jwtService.esTokenValido(validToken, userDetails)).thenReturn(false);

            jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        }

        @Test
        @DisplayName("No debe autenticar si usuario no encontrado")
        void noDebeAutenticarSiUsuarioNoEncontrado() throws ServletException, IOException {
            when(request.getHeader("Authorization")).thenReturn("Bearer " + validToken);
            when(jwtService.extraerEmail(validToken)).thenReturn("nonexistent@example.com");
            when(userDetailService.loadUserByUsername("nonexistent@example.com"))
                    .thenThrow(new org.springframework.security.core.userdetails.UsernameNotFoundException("User not found"));

            jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

            // When user not found, exception propagates to outer catch, resolver is called
            verify(resolver).resolveException(eq(request), eq(response), eq(null), any(Exception.class));
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        }
    }

    @Nested
    @DisplayName("Manejo de Excepciones")
    class ManejoExcepcionesTests {

        @Test
        @DisplayName("Debe delegar excepción al resolver cuando loadUserByUsername lanza excepción")
        void debeDelegarExcepcionAlResolverCuandoLoadUserLanzaExcepcion() throws ServletException, IOException {
            RuntimeException testException = new RuntimeException("Test exception");
            when(request.getHeader("Authorization")).thenReturn("Bearer " + validToken);
            when(jwtService.extraerEmail(validToken)).thenReturn("test@example.com");
            when(userDetailService.loadUserByUsername("test@example.com")).thenThrow(testException);

            jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

            verify(resolver).resolveException(eq(request), eq(response), eq(null), eq(testException));
        }

        @Test
        @DisplayName("Debe delegar excepción al resolver cuando esTokenValido lanza excepción")
        void debeDelegarExcepcionAlResolverCuandoEsTokenValidoLanzaExcepcion() throws ServletException, IOException {
            RuntimeException testException = new RuntimeException("Test exception");
            when(request.getHeader("Authorization")).thenReturn("Bearer " + validToken);
            when(jwtService.extraerEmail(validToken)).thenReturn("test@example.com");
            when(userDetailService.loadUserByUsername("test@example.com")).thenReturn(userDetails);
            when(jwtService.esTokenValido(validToken, userDetails)).thenThrow(testException);

            jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

            verify(resolver).resolveException(eq(request), eq(response), eq(null), eq(testException));
        }
    }
}