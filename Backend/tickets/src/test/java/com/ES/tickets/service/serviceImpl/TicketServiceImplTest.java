package com.ES.tickets.service.serviceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import com.ES.tickets.dto.request.AsignarTicketRequest;
import com.ES.tickets.dto.request.CambiarEstadoTicketRequest;
import com.ES.tickets.dto.request.CrearTicketRequest;
import com.ES.tickets.dto.request.ReasignarTicketRequest;
import com.ES.tickets.dto.response.TicketResponse;
import com.ES.tickets.entity.Area;
import com.ES.tickets.entity.AreaMiembro;
import com.ES.tickets.entity.Ticket;
import com.ES.tickets.entity.Usuario;
import com.ES.tickets.entity.enums.EstadoTicket;
import com.ES.tickets.entity.enums.PrioridadTicket;
import com.ES.tickets.entity.enums.RolArea;
import com.ES.tickets.entity.enums.RolSistema;
import com.ES.tickets.exception.RecursoNoEncontradoException;
import com.ES.tickets.exception.SolicitudInvalidaException;
import com.ES.tickets.mapper.TicketMapper;
import com.ES.tickets.repository.AreaMiembroRepository;
import com.ES.tickets.repository.AreaRepository;
import com.ES.tickets.repository.NotificacionRepository;
import com.ES.tickets.repository.RegistroAuditoriaRepository;
import com.ES.tickets.repository.TicketComentarioRepository;
import com.ES.tickets.repository.TicketAdjuntoRepository;
import com.ES.tickets.repository.TicketRepository;
import com.ES.tickets.repository.UsuarioRepository;
import com.ES.tickets.security.TicketSecurity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TicketServiceImplTest {

    @Mock
    private TicketRepository ticketRepo;

    @Mock
    private UsuarioRepository usuarioRepo;

    @Mock
    private AreaRepository areaRepo;

    @Mock
    private AreaMiembroRepository areaMiembroRepo;

    @Mock
    private RegistroAuditoriaRepository registroRepo;

    @Mock
    private NotificacionRepository notificacionRepo;

    @Mock
    private TicketComentarioRepository comentarioRepo;

    @Mock
    private TicketAdjuntoRepository adjuntoRepo;

    @Mock
    private TicketMapper ticketMapper;

    @Mock
    private TicketSecurity ticketSecurity;

    @InjectMocks
    private TicketServiceImpl ticketService;

    private Usuario creador;
    private Usuario solicitante;
    private Usuario asignadoA;
    private Usuario asignadoPor;
    private Area area;
    private Ticket ticketPendiente;
    private Ticket ticketAsignado;
    private Ticket ticketEnProgreso;
    private Ticket ticketResuelto;
    private Ticket ticketCerrado;

    @BeforeEach
    void setUp() {
        // Setup usuarios
        creador = crearUsuario(1L, "creador@test.com", "Creador", RolSistema.ADMIN);
        solicitante = crearUsuario(2L, "solicitante@test.com", "Solicitante", RolSistema.USUARIO);
        asignadoA = crearUsuario(3L, "asignado@test.com", "Asignado", RolSistema.USUARIO);
        asignadoPor = crearUsuario(4L, "asignadoPor@test.com", "Asignador", RolSistema.USUARIO);

        // Setup area
        area = new Area();
        area.setId(1L);
        area.setNombre("Soporte TI");
        area.setActiva(true);

        // Setup tickets en diferentes estados
        ticketPendiente = crearTicket(100L, "TKT-001", EstadoTicket.PENDIENTE, creador, solicitante, null, null, area);
        ticketAsignado = crearTicket(101L, "TKT-002", EstadoTicket.ASIGNADO, creador, solicitante, asignadoA, asignadoPor, area);
        ticketEnProgreso = crearTicket(102L, "TKT-003", EstadoTicket.EN_PROGRESO, creador, solicitante, asignadoA, asignadoPor, area);
        ticketResuelto = crearTicket(103L, "TKT-004", EstadoTicket.RESUELTO, creador, solicitante, asignadoA, asignadoPor, area);
        ticketCerrado = crearTicket(104L, "TKT-005", EstadoTicket.CERRADO, creador, solicitante, asignadoA, asignadoPor, area);

        // Mock común para mapper
        when(ticketMapper.toResponse(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            return new TicketResponse(
                    t.getId(), t.getCodigo(), null, null, null, null, null,
                    t.getTitulo(), t.getDescripcion(), t.getPrioridad(), t.getEstado(),
                    null, null, null, null, null, null, null, null, null, null
            );
        });

        // Mock para auditoría
        when(registroRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Mock para notificaciones
        when(notificacionRepo.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(notificacionRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Mock usuarioRepo.findById para los IDs usados en tests (1-4)
        when(usuarioRepo.findById(1L)).thenReturn(Optional.of(creador));
        when(usuarioRepo.findById(2L)).thenReturn(Optional.of(solicitante));
        when(usuarioRepo.findById(3L)).thenReturn(Optional.of(asignadoA));
        when(usuarioRepo.findById(4L)).thenReturn(Optional.of(asignadoPor));

        // Mock AreaMiembroRepository para tests de asignación
        // Mock findByArea_IdAndUsuario_IdAndActivoTrue
        when(areaMiembroRepo.findByArea_IdAndUsuario_IdAndActivoTrue(1L, 4L))
                .thenReturn(Optional.of(crearAreaMiembro(asignadoPor, area, RolArea.ENCARGADO)));
        when(areaMiembroRepo.findByArea_IdAndUsuario_IdAndActivoTrue(1L, 3L))
                .thenReturn(Optional.of(crearAreaMiembro(asignadoA, area, RolArea.ENCARGADO)));
        // creador (ID 1) es ENCARGADO del área para poder asignar
        when(areaMiembroRepo.findByArea_IdAndUsuario_IdAndActivoTrue(1L, 1L))
                .thenReturn(Optional.of(crearAreaMiembro(creador, area, RolArea.ENCARGADO)));

        // Mock findByArea_IdAndRolAreaAndActivoTrue
        when(areaMiembroRepo.findByArea_IdAndRolAreaAndActivoTrue(1L, RolArea.ENCARGADO))
                .thenReturn(List.of(crearAreaMiembro(asignadoPor, area, RolArea.ENCARGADO), crearAreaMiembro(creador, area, RolArea.ENCARGADO)));

        // Setup security context para @PreAuthorize
        setupSecurityContext(creador);
    }

    private Usuario crearUsuario(Long id, String email, String nombre, RolSistema rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setEmail(email);
        u.setNombre(nombre);
        u.setRolSistema(rol);
        u.setActivo(true);
        u.setPasswordHash("hash");
        return u;
    }

    private Ticket crearTicket(Long id, String codigo, EstadoTicket estado, Usuario creadoPor,
                               Usuario solicitante, Usuario asignadoA, Usuario asignadoPor, Area area) {
        Ticket t = new Ticket();
        t.setId(id);
        t.setCodigo(codigo);
        t.setEstado(estado);
        t.setCreadoPor(creadoPor);
        t.setSolicitante(solicitante);
        t.setAsignadoA(asignadoA);
        t.setAsignadoPor(asignadoPor);
        t.setArea(area);
        t.setTitulo("Ticket de prueba");
        t.setDescripcion("Descripción de prueba");
        t.setPrioridad(PrioridadTicket.MEDIA);
        t.setCreatedAt(LocalDateTime.now());
        t.setUpdatedAt(LocalDateTime.now());
        t.setIniciadoEn(LocalDateTime.now());
        return t;
    }

    private void setupSecurityContext(Usuario usuario) {
        Authentication auth = new UsernamePasswordAuthenticationToken(
                new org.springframework.security.core.userdetails.User(
                        usuario.getEmail(), "password", Collections.emptyList()
                ), null, Collections.emptyList()
        );
        SecurityContext context = mock(SecurityContext.class);
        when(context.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(context);
    }

    private AreaMiembro crearAreaMiembro(Usuario usuario, Area area, RolArea rol) {
        AreaMiembro am = new AreaMiembro();
        am.setUsuario(usuario);
        am.setArea(area);
        am.setRolArea(rol);
        am.setActivo(true);
        am.setCreatedAt(java.time.LocalDateTime.now());
        return am;
    }

    // ============================================================
    // TESTS: TRANSICIONES DE ESTADO VÁLIDAS
    // ============================================================

    @Nested
    @DisplayName("Transiciones de estado VÁLIDAS")
    class TransicionesValidas {

        @ParameterizedTest(name = "{0}: {1} -> {2}")
        @MethodSource("transicionesValidas")
        void debePermitirTransicionValida(String nombre, EstadoTicket desde, EstadoTicket hacia) {
            // Given
            Ticket ticket = crearTicketSegunEstado(desde);
            when(ticketRepo.findById(ticket.getId())).thenReturn(Optional.of(ticket));
            when(ticketRepo.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

            CambiarEstadoTicketRequest request = new CambiarEstadoTicketRequest(hacia, "Comentario de prueba");

            // When
            TicketResponse response = ticketService.cambiarEstado(ticket.getId(), creador.getId(), request);

            // Then
            assertThat(response.estado()).isEqualTo(hacia);
            verify(ticketRepo).save(argThat(t -> t.getEstado() == hacia));
        }

        static Stream<Arguments> transicionesValidas() {
            return Stream.of(
                    Arguments.of("PENDIENTE -> ASIGNADO", EstadoTicket.PENDIENTE, EstadoTicket.ASIGNADO),
                    Arguments.of("PENDIENTE -> CANCELADO", EstadoTicket.PENDIENTE, EstadoTicket.CANCELADO),
                    Arguments.of("ASIGNADO -> EN_PROGRESO", EstadoTicket.ASIGNADO, EstadoTicket.EN_PROGRESO),
                    Arguments.of("ASIGNADO -> CANCELADO", EstadoTicket.ASIGNADO, EstadoTicket.CANCELADO),
                    Arguments.of("EN_PROGRESO -> RESUELTO", EstadoTicket.EN_PROGRESO, EstadoTicket.RESUELTO),
                    Arguments.of("EN_PROGRESO -> ASIGNADO", EstadoTicket.EN_PROGRESO, EstadoTicket.ASIGNADO),
                    Arguments.of("EN_PROGRESO -> CANCELADO", EstadoTicket.EN_PROGRESO, EstadoTicket.CANCELADO),
                    Arguments.of("RESUELTO -> CERRADO", EstadoTicket.RESUELTO, EstadoTicket.CERRADO),
                    Arguments.of("RESUELTO -> EN_PROGRESO", EstadoTicket.RESUELTO, EstadoTicket.EN_PROGRESO)
            );
        }

        private Ticket crearTicketSegunEstado(EstadoTicket estado) {
            return switch (estado) {
                case PENDIENTE -> ticketPendiente;
                case ASIGNADO -> ticketAsignado;
                case EN_PROGRESO -> ticketEnProgreso;
                case RESUELTO -> ticketResuelto;
                case CERRADO -> ticketCerrado;
                case CANCELADO -> {
                    Ticket t = crearTicket(105L, "TKT-006", EstadoTicket.CANCELADO, creador, solicitante, asignadoA, asignadoPor, area);
                    yield t;
                }
            };
        }
    }

    // ============================================================
    // TESTS: TRANSICIONES DE ESTADO INVÁLIDAS (deben lanzar excepción)
    // ============================================================

    @Nested
    @DisplayName("Transiciones de estado INVÁLIDAS")
    class TransicionesInvalidas {

        @ParameterizedTest(name = "{0}: {1} -> {2} debe lanzar SolicitudInvalidaException")
        @MethodSource("transicionesInvalidas")
        void debeRechazarTransicionInvalida(String nombre, EstadoTicket desde, EstadoTicket hacia, String expectedMessage) {
            // Given
            Ticket ticket = crearTicketSegunEstado(desde);
            when(ticketRepo.findById(ticket.getId())).thenReturn(Optional.of(ticket));

            CambiarEstadoTicketRequest request = new CambiarEstadoTicketRequest(hacia, "Intento inválido");

            // When & Then
            String expected = (expectedMessage != null) ? expectedMessage : "Transición de estado no permitida: " + desde + " -> " + hacia;
            assertThatThrownBy(() -> ticketService.cambiarEstado(ticket.getId(), creador.getId(), request))
                    .isInstanceOf(SolicitudInvalidaException.class)
                    .hasMessageContaining(expected);

            verify(ticketRepo, never()).save(any());
        }

        static Stream<Arguments> transicionesInvalidas() {
            return Stream.of(
                    // Desde PENDIENTE - solo puede ir a ASIGNADO o CANCELADO
                    Arguments.of("PENDIENTE -> EN_PROGRESO", EstadoTicket.PENDIENTE, EstadoTicket.EN_PROGRESO, (String) null),
                    Arguments.of("PENDIENTE -> RESUELTO", EstadoTicket.PENDIENTE, EstadoTicket.RESUELTO, (String) null),
                    Arguments.of("PENDIENTE -> CERRADO", EstadoTicket.PENDIENTE, EstadoTicket.CERRADO, (String) null),

                    // Desde ASIGNADO - solo puede ir a EN_PROGRESO o CANCELADO
                    Arguments.of("ASIGNADO -> PENDIENTE", EstadoTicket.ASIGNADO, EstadoTicket.PENDIENTE, (String) null),
                    Arguments.of("ASIGNADO -> RESUELTO", EstadoTicket.ASIGNADO, EstadoTicket.RESUELTO, (String) null),
                    Arguments.of("ASIGNADO -> CERRADO", EstadoTicket.ASIGNADO, EstadoTicket.CERRADO, (String) null),

                    // Desde EN_PROGRESO - solo puede ir a RESUELTO, ASIGNADO o CANCELADO
                    Arguments.of("EN_PROGRESO -> PENDIENTE", EstadoTicket.EN_PROGRESO, EstadoTicket.PENDIENTE, (String) null),
                    Arguments.of("EN_PROGRESO -> CERRADO", EstadoTicket.EN_PROGRESO, EstadoTicket.CERRADO, (String) null),

                    // Desde RESUELTO - solo puede ir a CERRADO o EN_PROGRESO
                    Arguments.of("RESUELTO -> PENDIENTE", EstadoTicket.RESUELTO, EstadoTicket.PENDIENTE, (String) null),
                    Arguments.of("RESUELTO -> ASIGNADO", EstadoTicket.RESUELTO, EstadoTicket.ASIGNADO, (String) null),
                    Arguments.of("RESUELTO -> CANCELADO", EstadoTicket.RESUELTO, EstadoTicket.CANCELADO, (String) null),

                    // Desde CERRADO - ninguna transición permitida
                    Arguments.of("CERRADO -> PENDIENTE", EstadoTicket.CERRADO, EstadoTicket.PENDIENTE, (String) null),
                    Arguments.of("CERRADO -> ASIGNADO", EstadoTicket.CERRADO, EstadoTicket.ASIGNADO, (String) null),
                    Arguments.of("CERRADO -> EN_PROGRESO", EstadoTicket.CERRADO, EstadoTicket.EN_PROGRESO, (String) null),
                    Arguments.of("CERRADO -> RESUELTO", EstadoTicket.CERRADO, EstadoTicket.RESUELTO, (String) null),
                    Arguments.of("CERRADO -> CANCELADO", EstadoTicket.CERRADO, EstadoTicket.CANCELADO, (String) null),

                    // Desde CANCELADO - ninguna transición permitida
                    Arguments.of("CANCELADO -> PENDIENTE", EstadoTicket.CANCELADO, EstadoTicket.PENDIENTE, (String) null),
                    Arguments.of("CANCELADO -> ASIGNADO", EstadoTicket.CANCELADO, EstadoTicket.ASIGNADO, (String) null),
                    Arguments.of("CANCELADO -> EN_PROGRESO", EstadoTicket.CANCELADO, EstadoTicket.EN_PROGRESO, (String) null),
                    Arguments.of("CANCELADO -> RESUELTO", EstadoTicket.CANCELADO, EstadoTicket.RESUELTO, (String) null),
                    Arguments.of("CANCELADO -> CERRADO", EstadoTicket.CANCELADO, EstadoTicket.CERRADO, (String) null),

                    // Mismo estado (no es transición) - la implementación lanza "El ticket ya se encuentra en estado: X"
                    Arguments.of("PENDIENTE -> PENDIENTE", EstadoTicket.PENDIENTE, EstadoTicket.PENDIENTE, "El ticket ya se encuentra en estado: PENDIENTE"),
                    Arguments.of("ASIGNADO -> ASIGNADO", EstadoTicket.ASIGNADO, EstadoTicket.ASIGNADO, "El ticket ya se encuentra en estado: ASIGNADO"),
                    Arguments.of("EN_PROGRESO -> EN_PROGRESO", EstadoTicket.EN_PROGRESO, EstadoTicket.EN_PROGRESO, "El ticket ya se encuentra en estado: EN_PROGRESO"),
                    Arguments.of("RESUELTO -> RESUELTO", EstadoTicket.RESUELTO, EstadoTicket.RESUELTO, "El ticket ya se encuentra en estado: RESUELTO"),
                    Arguments.of("CERRADO -> CERRADO", EstadoTicket.CERRADO, EstadoTicket.CERRADO, "El ticket ya se encuentra en estado: CERRADO"),
                    Arguments.of("CANCELADO -> CANCELADO", EstadoTicket.CANCELADO, EstadoTicket.CANCELADO, "El ticket ya se encuentra en estado: CANCELADO")
            );
        }

        private Ticket crearTicketSegunEstado(EstadoTicket estado) {
            return switch (estado) {
                case PENDIENTE -> ticketPendiente;
                case ASIGNADO -> ticketAsignado;
                case EN_PROGRESO -> ticketEnProgreso;
                case RESUELTO -> ticketResuelto;
                case CERRADO -> ticketCerrado;
                case CANCELADO -> {
                    Ticket t = crearTicket(105L, "TKT-006", EstadoTicket.CANCELADO, creador, solicitante, asignadoA, asignadoPor, area);
                    yield t;
                }
            };
        }
    }

    // ============================================================
    // TESTS: ASIGNACIÓN Y REASIGNACIÓN
    // ============================================================

    @Nested
    @DisplayName("Asignación de tickets")
    class AsignacionTests {

        @Test
        @DisplayName("Debe asignar ticket PENDIENTE a miembro válido")
        void debeAsignarTicketPendiente() {
            // Given
            when(ticketRepo.findById(ticketPendiente.getId())).thenReturn(Optional.of(ticketPendiente));
            // Mock para el delegado (asignadoA) - debe ser miembro activo del área
            when(areaMiembroRepo.findByArea_IdAndUsuario_IdAndActivoTrue(eq(area.getId()), eq(asignadoA.getId())))
                    .thenReturn(Optional.of(crearAreaMiembro(asignadoA, area, RolArea.MIEMBRO)));
            // Mock para el actor (creador) - debe ser ENCARGADO activo del área
            when(areaMiembroRepo.findByArea_IdAndUsuario_IdAndActivoTrue(eq(area.getId()), eq(creador.getId())))
                    .thenReturn(Optional.of(crearAreaMiembro(creador, area, RolArea.ENCARGADO)));
            when(usuarioRepo.findById(asignadoA.getId())).thenReturn(Optional.of(asignadoA));
            when(ticketRepo.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

            AsignarTicketRequest request = new AsignarTicketRequest(
                    asignadoA.getId(),
                    LocalDate.now().plusDays(1),
                    LocalTime.of(10, 0),
                    60,
                    "Instrucciones de prueba"
            );

            // When
            TicketResponse response = ticketService.asignar(ticketPendiente.getId(), creador.getId(), request);

            // Then
            assertThat(response.estado()).isEqualTo(EstadoTicket.ASIGNADO);
            verify(ticketRepo).save(argThat(t ->
                    t.getEstado() == EstadoTicket.ASIGNADO &&
                    t.getAsignadoA().getId().equals(asignadoA.getId()) &&
                    t.getAsignadoPor().getId().equals(creador.getId())
            ));
        }

        @Test
        @DisplayName("Debe lanzar excepción al asignar ticket CERRADO")
        void debeRechazarAsignacionTicketCerrado() {
            // Given
            when(ticketRepo.findById(ticketCerrado.getId())).thenReturn(Optional.of(ticketCerrado));
            when(areaMiembroRepo.findByArea_IdAndUsuario_IdAndActivoTrue(1L, 1L))
                    .thenReturn(Optional.of(crearAreaMiembro(creador, area, RolArea.ENCARGADO)));

            AsignarTicketRequest request = new AsignarTicketRequest(
                    asignadoA.getId(),
                    LocalDate.now().plusDays(1),
                    LocalTime.of(10, 0),
                    60,
                    "Instrucciones"
            );

            // When & Then
            assertThatThrownBy(() -> ticketService.asignar(ticketCerrado.getId(), creador.getId(), request))
                    .isInstanceOf(SolicitudInvalidaException.class)
                    .hasMessageContaining("No se puede asignar un ticket cerrado o cancelado");
        }

        @Test
        @DisplayName("Debe lanzar excepción si miembro no pertenece al área")
        void debeRechazarMiembroNoPerteneceArea() {
            // Given
            when(ticketRepo.findById(ticketPendiente.getId())).thenReturn(Optional.of(ticketPendiente));
            // Override: delegado (asignadoA) no es miembro del área
            when(areaMiembroRepo.findByArea_IdAndUsuario_IdAndActivoTrue(eq(area.getId()), eq(asignadoA.getId())))
                    .thenReturn(Optional.empty());

            AsignarTicketRequest request = new AsignarTicketRequest(
                    asignadoA.getId(),
                    LocalDate.now().plusDays(1),
                    LocalTime.of(10, 0),
                    60,
                    "Instrucciones"
            );

            // When & Then
            assertThatThrownBy(() -> ticketService.asignar(ticketPendiente.getId(), creador.getId(), request))
                    .isInstanceOf(SolicitudInvalidaException.class)
                    .hasMessageContaining("El usuario asignado no pertenece o no está activo en el área");
        }

        @Test
        @DisplayName("Debe lanzar excepción si miembro está inactivo")
        void debeRechazarMiembroInactivo() {
            // Given
            Usuario usuarioInactivo = crearUsuario(5L, "inactivo@test.com", "Inactivo", RolSistema.USUARIO);
            usuarioInactivo.setActivo(false);

            when(ticketRepo.findById(ticketPendiente.getId())).thenReturn(Optional.of(ticketPendiente));
            // Mock para el actor (creador) - debe ser ENCARGADO activo del área
            when(areaMiembroRepo.findByArea_IdAndUsuario_IdAndActivoTrue(eq(area.getId()), eq(creador.getId())))
                    .thenReturn(Optional.of(crearAreaMiembro(creador, area, RolArea.ENCARGADO)));
            // La query findByArea_IdAndUsuario_IdAndActivoTrue no encuentra miembros inactivos
            when(areaMiembroRepo.findByArea_IdAndUsuario_IdAndActivoTrue(eq(area.getId()), eq(usuarioInactivo.getId())))
                    .thenReturn(Optional.empty());
            when(usuarioRepo.findById(usuarioInactivo.getId())).thenReturn(Optional.of(usuarioInactivo));

            AsignarTicketRequest request = new AsignarTicketRequest(
                    usuarioInactivo.getId(),
                    LocalDate.now().plusDays(1),
                    LocalTime.of(10, 0),
                    60,
                    "Instrucciones"
            );

            // When & Then
            assertThatThrownBy(() -> ticketService.asignar(ticketPendiente.getId(), creador.getId(), request))
                    .isInstanceOf(SolicitudInvalidaException.class)
                    .hasMessageContaining("El usuario asignado no pertenece o no está activo en el área");
        }
    }

    @Nested
    @DisplayName("Reasignación de tickets")
    class ReasignacionTests {

        @Test
        @DisplayName("Debe reasignar ticket a nuevo encargado válido")
        void debeReasignarTicket() {
            // Given
            Usuario nuevoEncargado = crearUsuario(6L, "nuevo@test.com", "Nuevo Encargado", RolSistema.USUARIO);
            when(ticketRepo.findById(ticketAsignado.getId())).thenReturn(Optional.of(ticketAsignado));
            when(areaMiembroRepo.findByArea_IdAndUsuario_IdAndRolAreaInAndActivoTrue(
                    eq(area.getId()), eq(nuevoEncargado.getId()), any()))
                    .thenReturn(Optional.of(crearAreaMiembro(nuevoEncargado, area, RolArea.ENCARGADO)));
            when(usuarioRepo.findById(nuevoEncargado.getId())).thenReturn(Optional.of(nuevoEncargado));
            when(ticketRepo.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

            ReasignarTicketRequest request = new ReasignarTicketRequest(nuevoEncargado.getId(), "Motivo de reasignación");

            // When
            TicketResponse response = ticketService.reasignar(ticketAsignado.getId(), creador.getId(), request);

            // Then
            assertThat(response.estado()).isEqualTo(EstadoTicket.ASIGNADO);
            verify(ticketRepo).save(argThat(t ->
                    t.getAsignadoA().getId().equals(nuevoEncargado.getId())
            ));
        }

        @Test
        @DisplayName("Debe lanzar excepción al reasignar ticket CERRADO")
        void debeRechazarReasignacionTicketCerrado() {
            // Given
            when(ticketRepo.findById(ticketCerrado.getId())).thenReturn(Optional.of(ticketCerrado));

            ReasignarTicketRequest request = new ReasignarTicketRequest(asignadoA.getId(), "Motivo");

            // When & Then
            assertThatThrownBy(() -> ticketService.reasignar(ticketCerrado.getId(), creador.getId(), request))
                    .isInstanceOf(SolicitudInvalidaException.class)
                    .hasMessageContaining("No se puede reasignar un ticket cerrado o cancelado");
        }

        @Test
        @DisplayName("Debe lanzar excepción al reasignar al mismo encargado")
        void debeRechazarReasignacionMismoEncargado() {
            // Given
            when(ticketRepo.findById(ticketAsignado.getId())).thenReturn(Optional.of(ticketAsignado));
            when(areaMiembroRepo.findByArea_IdAndUsuario_IdAndRolAreaInAndActivoTrue(
                    eq(area.getId()), eq(asignadoA.getId()), any()))
                    .thenReturn(Optional.of(crearAreaMiembro(asignadoA, area, RolArea.ENCARGADO)));
            when(usuarioRepo.findById(asignadoA.getId())).thenReturn(Optional.of(asignadoA));

            ReasignarTicketRequest request = new ReasignarTicketRequest(asignadoA.getId(), "Motivo");

            // When & Then
            assertThatThrownBy(() -> ticketService.reasignar(ticketAsignado.getId(), creador.getId(), request))
                    .isInstanceOf(SolicitudInvalidaException.class)
                    .hasMessageContaining("ya está asignado a este encargado");
        }
    }

    // ============================================================
    // TESTS: CREACIÓN DE TICKETS
    // ============================================================

    @Nested
    @DisplayName("Creación de tickets")
    class CreacionTests {

        @Test
        @DisplayName("Debe crear ticket con código único")
        void debeCrearTicketConCodigoUnico() {
            // Given
            when(usuarioRepo.findById(creador.getId())).thenReturn(Optional.of(creador));
            when(areaRepo.findById(area.getId())).thenReturn(Optional.of(area));
            when(ticketRepo.existsByCodigo(anyString())).thenReturn(false); // Código único en primer intento
            when(ticketRepo.save(any(Ticket.class))).thenAnswer(inv -> {
                Ticket t = inv.getArgument(0);
                t.setId(200L);
                return t;
            });
            when(notificacionRepo.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

            CrearTicketRequest request = new CrearTicketRequest(
                    area.getId(),
                    solicitante.getId(),
                    "Título de prueba",
                    "Descripción de prueba",
                    PrioridadTicket.ALTA
            );

            // When
            TicketResponse response = ticketService.crear(creador.getId(), request, null);

            // Then
            assertThat(response.titulo()).isEqualTo("Título de prueba");
            assertThat(response.prioridad()).isEqualTo(PrioridadTicket.ALTA);
            assertThat(response.estado()).isEqualTo(EstadoTicket.PENDIENTE);
            verify(ticketRepo).save(argThat(t ->
                    t.getCreadoPor().getId().equals(creador.getId()) &&
                    t.getArea().getId().equals(area.getId())
            ));
        }

        @Test
        @DisplayName("Debe reintentar generación de código si hay colisión")
        void debeReintentarCodigoSiColision() {
            // Given
            when(usuarioRepo.findById(creador.getId())).thenReturn(Optional.of(creador));
            when(areaRepo.findById(area.getId())).thenReturn(Optional.of(area));
            // Primera llamada: código existe, segunda: no existe
            when(ticketRepo.existsByCodigo(anyString()))
                    .thenReturn(true)  // Primera colisión
                    .thenReturn(false); // Segundo intento único
            when(ticketRepo.save(any(Ticket.class))).thenAnswer(inv -> {
                Ticket t = inv.getArgument(0);
                t.setId(201L);
                return t;
            });
            when(notificacionRepo.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

            CrearTicketRequest request = new CrearTicketRequest(
                    area.getId(),
                    null,
                    "Título",
                    "Descripción",
                    PrioridadTicket.MEDIA
            );

            // When
            TicketResponse response = ticketService.crear(creador.getId(), request, null);

            // Then
            assertThat(response).isNotNull();
            // Verifica que existsByCodigo se llamó al menos 2 veces
            verify(ticketRepo, atLeast(2)).existsByCodigo(anyString());
        }

        @Test
        @DisplayName("Debe lanzar excepción si código generado ya existe (validación explícita)")
        void debeRechazarCodigoDuplicadoValidacionExplicita() {
            // Given
            when(usuarioRepo.findById(creador.getId())).thenReturn(Optional.of(creador));
            when(areaRepo.findById(area.getId())).thenReturn(Optional.of(area));

            // Simular que el primer código generado ya existe, pero el segundo no
            // Esto requiere que generemos un código conocido para el test
            // Usamos un spy para controlar la generación de código
            TicketServiceImpl spyService = spy(ticketService);
            String codigoExistente = "TKT-TEST123";

            // Mock existsByCodigo usando thenAnswer para manejar ambos casos
            when(ticketRepo.existsByCodigo(anyString())).thenAnswer(inv -> {
                String codigo = inv.getArgument(0);
                return codigoExistente.equals(codigo);
            });

            // Hacer que generarCodigoUnico devuelva el código que sabemos que existe
            doReturn(codigoExistente).when(spyService).generarCodigoUnico();

            when(notificacionRepo.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

            CrearTicketRequest request = new CrearTicketRequest(
                    area.getId(),
                    null,
                    "Título",
                    "Descripción",
                    PrioridadTicket.MEDIA
            );

            // When & Then
            assertThatThrownBy(() -> spyService.crear(creador.getId(), request, null))
                    .isInstanceOf(SolicitudInvalidaException.class)
                    .hasMessageContaining("El código de ticket generado ya existe");
            // Verifica que no se intentó guardar
            verify(ticketRepo, never()).save(any());
        }

        @Test
        @DisplayName("Debe lanzar excepción si área no existe o está inactiva")
        void debeRechazarAreaInvalida() {
            // Given
            when(usuarioRepo.findById(creador.getId())).thenReturn(Optional.of(creador));
            when(areaRepo.findById(999L)).thenReturn(Optional.empty());

            CrearTicketRequest request = new CrearTicketRequest(
                    999L, null, "Título", "Descripción", PrioridadTicket.MEDIA
            );

            // When & Then
            assertThatThrownBy(() -> ticketService.crear(creador.getId(), request, null))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessageContaining("Area no válida o inactiva");
        }

        @Test
        @DisplayName("Debe lanzar excepción si solicitante no existe o está inactivo")
        void debeRechazarSolicitanteInvalido() {
            // Given
            when(usuarioRepo.findById(creador.getId())).thenReturn(Optional.of(creador));
            when(areaRepo.findById(area.getId())).thenReturn(Optional.of(area));
            when(usuarioRepo.findById(999L)).thenReturn(Optional.empty());

            CrearTicketRequest request = new CrearTicketRequest(
                    area.getId(), 999L, "Título", "Descripción", PrioridadTicket.MEDIA
            );

            // When & Then
            assertThatThrownBy(() -> ticketService.crear(creador.getId(), request, null))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessageContaining("Usuario solicitante no válido o inactivo");
        }
    }

    // ============================================================
    // TESTS: LISTADO CON PAGINACIÓN
    // ============================================================

    @Nested
    @DisplayName("Listado paginado de tickets")
    class ListadoTests {

        @Test
        @DisplayName("Debo retornar página de tickets con relaciones")
        void debeRetornarPaginaTickets() {
            // Given
            Pageable pageable = PageRequest.of(0, 10);
            Page<Ticket> page = new PageImpl<>(List.of(ticketPendiente, ticketAsignado), pageable, 2);
            when(ticketRepo.findAllConRelaciones(pageable)).thenReturn(page);

            // When
            Page<TicketResponse> response = ticketService.listar(pageable);

            // Then
            assertThat(response.getContent()).hasSize(2);
            assertThat(response.getTotalElements()).isEqualTo(2);
            verify(ticketRepo).findAllConRelaciones(pageable);
        }

        @Test
        @DisplayName("Debe retornar página vacía si no hay tickets")
        void debeRetornarPaginaVacia() {
            // Given
            Pageable pageable = PageRequest.of(0, 10);
            Page<Ticket> page = new PageImpl<>(Collections.emptyList(), pageable, 0);
            when(ticketRepo.findAllConRelaciones(pageable)).thenReturn(page);

            // When
            Page<TicketResponse> response = ticketService.listar(pageable);

            // Then
            assertThat(response.getContent()).isEmpty();
            assertThat(response.getTotalElements()).isZero();
        }
    }

    // ============================================================
    // TESTS: VALIDACIONES DE ENTRADA (DTOs)
    // ============================================================

    @Nested
    @DisplayName("Validaciones de DTOs de request")
    class ValidacionDtoTests {

        @Test
        @DisplayName("CrearTicketRequest debe rechazar título vacío")
        void crearTicketDebeRechazarTituloVacio() {
            CrearTicketRequest request = new CrearTicketRequest(
                    area.getId(), null, "", "Descripción válida", PrioridadTicket.MEDIA
            );

            // Validación manual simulando @Valid
            var violations = validateRequest(request);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("titulo")
                    && v.getMessage().contains("obligatorio"));
        }

        @Test
        @DisplayName("CrearTicketRequest debe rechazar descripción vacía")
        void crearTicketDebeRechazarDescripcionVacia() {
            CrearTicketRequest request = new CrearTicketRequest(
                    area.getId(), null, "Título válido", "", PrioridadTicket.MEDIA
            );

            var violations = validateRequest(request);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("descripcion")
                    && v.getMessage().contains("vacia"));
        }

        @Test
        @DisplayName("CrearTicketRequest debe rechazar título > 180 caracteres")
        void crearTicketDebeRechazarTituloMuyLargo() {
            String tituloLargo = "a".repeat(181);
            CrearTicketRequest request = new CrearTicketRequest(
                    area.getId(), null, tituloLargo, "Descripción", PrioridadTicket.MEDIA
            );

            var violations = validateRequest(request);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("titulo")
                    && v.getMessage().contains("180"));
        }

        @Test
        @DisplayName("AsignarTicketRequest debe rechazar fecha en el pasado")
        void asignarTicketDebeRechazarFechaPasado() {
            AsignarTicketRequest request = new AsignarTicketRequest(
                    asignadoA.getId(),
                    LocalDate.now().minusDays(1), // Fecha en el pasado
                    LocalTime.of(10, 0),
                    60,
                    "Instrucciones"
            );

            var violations = validateRequest(request);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("fechaProgramada")
                    && v.getMessage().contains("pasado"));
        }

        @Test
        @DisplayName("CambiarEstadoTicketRequest debe rechazar estado nulo")
        void cambiarEstadoDebeRechazarEstadoNulo() {
            CambiarEstadoTicketRequest request = new CambiarEstadoTicketRequest(
                    null, "Comentario"
            );

            var violations = validateRequest(request);
            assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("estado")
                    && v.getMessage().contains("obligatorio"));
        }

        // Helper para validación manual de Bean Validation
        @SuppressWarnings("unchecked")
        private <T> java.util.Set<jakarta.validation.ConstraintViolation<T>> validateRequest(T request) {
            jakarta.validation.ValidatorFactory factory = jakarta.validation.Validation.buildDefaultValidatorFactory();
            jakarta.validation.Validator validator = factory.getValidator();
            return (java.util.Set<jakarta.validation.ConstraintViolation<T>>) validator.validate(request);
        }
    }
}