package com.ES.tickets.service.serviceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.ES.tickets.dto.response.NotificacionResponse;
import com.ES.tickets.entity.Notificacion;
import com.ES.tickets.entity.Ticket;
import com.ES.tickets.entity.Usuario;
import com.ES.tickets.entity.enums.EstadoTicket;
import com.ES.tickets.entity.enums.PrioridadTicket;
import com.ES.tickets.entity.enums.RolSistema;
import com.ES.tickets.entity.enums.TipoNotificacion;
import com.ES.tickets.exception.RecursoNoEncontradoException;
import com.ES.tickets.mapper.NotificacionMapper;
import com.ES.tickets.repository.NotificacionRepository;
import com.ES.tickets.repository.UsuarioRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificacionServiceImpl Tests")
class NotificacionServiceImplTest {

    @Mock
    private NotificacionRepository notificacionRepo;
    @Mock
    private UsuarioRepository usuarioRepo;
    @Mock
    private NotificacionMapper notificacionMapper;

    @InjectMocks
    private NotificacionServiceImpl notificacionService;

    private Usuario usuario;
    private Notificacion notificacion;
    private NotificacionResponse notificacionResponse;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail("test@example.com");
        usuario.setNombre("Test User");
        usuario.setPasswordHash("hashedPassword");
        usuario.setRolSistema(RolSistema.USUARIO);
        usuario.setActivo(true);

        ticket = new Ticket();
        ticket.setId(1L);
        ticket.setCodigo("TKT-2024-0001");
        ticket.setTitulo("Test Ticket");
        ticket.setEstado(EstadoTicket.PENDIENTE);
        ticket.setPrioridad(PrioridadTicket.MEDIA);

        notificacion = new Notificacion();
        notificacion.setId(1L);
        notificacion.setUsuario(usuario);
        notificacion.setTicket(ticket);
        notificacion.setTipo(TipoNotificacion.TICKET_ASIGNADO);
        notificacion.setMensaje("Se te ha asignado el ticket: TKT-2024-0001");
        notificacion.setLeida(false);
        notificacion.setCreatedAt(LocalDateTime.now());

        notificacionResponse = new NotificacionResponse(
                1L,
                1L,
                1L,
                "TKT-2024-0001",
                TipoNotificacion.TICKET_ASIGNADO,
                "Se te ha asignado el ticket: TKT-2024-0001",
                false,
                LocalDateTime.now()
        );
    }

    @Nested
    @DisplayName("Listar Por Usuario")
    class ListarPorUsuarioTests {

        @Test
        @DisplayName("Debe listar notificaciones del usuario paginadas")
        void debeListarNotificacionesPaginadas() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Notificacion> page = new PageImpl<>(List.of(notificacion), pageable, 1);

            when(usuarioRepo.existsById(1L)).thenReturn(true);
            when(notificacionRepo.findByUsuario_IdOrderByCreatedAtDesc(1L, pageable)).thenReturn(page);
            when(notificacionMapper.toResponse(notificacion)).thenReturn(notificacionResponse);

            List<NotificacionResponse> result = notificacionService.listarPorUsuario(1L, false, 0, 10);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).id()).isEqualTo(1L);
            verify(notificacionRepo).findByUsuario_IdOrderByCreatedAtDesc(1L, pageable);
        }

        @Test
        @DisplayName("Debe listar solo no leídas cuando soloNoLeidas es true")
        void debeListarSoloNoLeidas() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Notificacion> page = new PageImpl<>(List.of(notificacion), pageable, 1);

            when(usuarioRepo.existsById(1L)).thenReturn(true);
            when(notificacionRepo.findByUsuario_IdAndLeidaFalseOrderByCreatedAtDesc(1L, pageable)).thenReturn(page);
            when(notificacionMapper.toResponse(notificacion)).thenReturn(notificacionResponse);

            List<NotificacionResponse> result = notificacionService.listarPorUsuario(1L, true, 0, 10);

            assertThat(result).hasSize(1);
            verify(notificacionRepo).findByUsuario_IdAndLeidaFalseOrderByCreatedAtDesc(1L, pageable);
        }

        @Test
        @DisplayName("Debe lanzar excepción si usuario no existe")
        void debeLanzarExcepcionSiUsuarioNoExiste() {
            when(usuarioRepo.existsById(999L)).thenReturn(false);

            assertThatThrownBy(() -> notificacionService.listarPorUsuario(999L, false, 0, 10))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessageContaining("Usuario no encontrado");

            verify(notificacionRepo, never()).findByUsuario_IdOrderByCreatedAtDesc(anyLong(), any(Pageable.class));
        }

        @Test
        @DisplayName("Debe retornar lista vacía si usuario no tiene notificaciones")
        void debeRetornarListaVaciaSiSinNotificaciones() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Notificacion> page = new PageImpl<>(List.of(), pageable, 0);

            when(usuarioRepo.existsById(1L)).thenReturn(true);
            when(notificacionRepo.findByUsuario_IdOrderByCreatedAtDesc(1L, pageable)).thenReturn(page);

            List<NotificacionResponse> result = notificacionService.listarPorUsuario(1L, false, 0, 10);

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("Contar No Leídas")
    class ContarNoLeidasTests {

        @Test
        @DisplayName("Debe contar notificaciones no leídas")
        void debeContarNoLeidas() {
            when(usuarioRepo.existsById(1L)).thenReturn(true);
            when(notificacionRepo.countByUsuario_IdAndLeidaFalse(1L)).thenReturn(5L);

            long count = notificacionService.contarNoLeidas(1L);

            assertThat(count).isEqualTo(5L);
        }

        @Test
        @DisplayName("Debe lanzar excepción si usuario no existe")
        void debeLanzarExcepcionSiUsuarioNoExiste() {
            when(usuarioRepo.existsById(999L)).thenReturn(false);

            assertThatThrownBy(() -> notificacionService.contarNoLeidas(999L))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessageContaining("Usuario no encontrado");
        }

        @Test
        @DisplayName("Debe retornar 0 si no hay notificaciones no leídas")
        void debeRetornarCeroSiSinNoLeidas() {
            when(usuarioRepo.existsById(1L)).thenReturn(true);
            when(notificacionRepo.countByUsuario_IdAndLeidaFalse(1L)).thenReturn(0L);

            long count = notificacionService.contarNoLeidas(1L);

            assertThat(count).isEqualTo(0L);
        }
    }

    @Nested
    @DisplayName("Marcar Como Leída")
    class MarcarComoLeidaTests {

        @Test
        @DisplayName("Debe marcar notificación como leída")
        void debeMarcarComoLeida() {
            when(notificacionRepo.findById(1L)).thenReturn(Optional.of(notificacion));
            when(notificacionRepo.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));
            when(notificacionMapper.toResponse(any(Notificacion.class))).thenReturn(notificacionResponse);

            NotificacionResponse result = notificacionService.marcarComoLeida(1L);

            assertThat(result).isNotNull();
            verify(notificacionRepo).save(argThat(n -> n.isLeida()));
        }

        @Test
        @DisplayName("No debe guardar si ya estaba leída")
        void noDebeGuardarSiYaEstabaLeida() {
            notificacion.setLeida(true);
            when(notificacionRepo.findById(1L)).thenReturn(Optional.of(notificacion));
            when(notificacionMapper.toResponse(notificacion)).thenReturn(notificacionResponse);

            NotificacionResponse result = notificacionService.marcarComoLeida(1L);

            assertThat(result).isNotNull();
            verify(notificacionRepo, never()).save(any(Notificacion.class));
        }

        @Test
        @DisplayName("Debe lanzar excepción si notificación no existe")
        void debeLanzarExcepcionSiNotificacionNoExiste() {
            when(notificacionRepo.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> notificacionService.marcarComoLeida(999L))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessageContaining("Notificación no encontrada");
        }
    }

    @Nested
    @DisplayName("Marcar Todas Como Leídas")
    class MarcarTodasComoLeidasTests {

        @Test
        @DisplayName("Debe marcar todas las no leídas como leídas")
        void debeMarcarTodasComoLeidas() {
            Notificacion n1 = new Notificacion();
            n1.setId(1L);
            n1.setLeida(false);

            Notificacion n2 = new Notificacion();
            n2.setId(2L);
            n2.setLeida(false);

            Pageable pageable = PageRequest.of(0, 10);
            Page<Notificacion> page = new PageImpl<>(List.of(n1, n2), pageable, 2);

            when(usuarioRepo.existsById(1L)).thenReturn(true);
            when(notificacionRepo.findByUsuario_IdAndLeidaFalseOrderByCreatedAtDesc(1L, pageable)).thenReturn(page);
            when(notificacionRepo.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

            int count = notificacionService.marcarTodasComoLeidas(1L, 0, 10);

            assertThat(count).isEqualTo(2);
            verify(notificacionRepo).saveAll(argThat(list ->
                ((List<Notificacion>) list).stream().allMatch(Notificacion::isLeida)
            ));
        }

        @Test
        @DisplayName("Debe retornar 0 si no hay notificaciones no leídas")
        void debeRetornarCeroSiSinNoLeidas() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Notificacion> page = new PageImpl<>(List.of(), pageable, 0);

            when(usuarioRepo.existsById(1L)).thenReturn(true);
            when(notificacionRepo.findByUsuario_IdAndLeidaFalseOrderByCreatedAtDesc(1L, pageable)).thenReturn(page);
            when(notificacionRepo.saveAll(anyList())).thenReturn(List.of());

            int count = notificacionService.marcarTodasComoLeidas(1L, 0, 10);

            assertThat(count).isEqualTo(0);
            verify(notificacionRepo).saveAll(argThat(list -> !list.iterator().hasNext()));
        }

        @Test
        @DisplayName("Debe lanzar excepción si usuario no existe")
        void debeLanzarExcepcionSiUsuarioNoExiste() {
            when(usuarioRepo.existsById(999L)).thenReturn(false);

            assertThatThrownBy(() -> notificacionService.marcarTodasComoLeidas(999L, 0, 10))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessageContaining("Usuario no encontrado");
        }
    }
}