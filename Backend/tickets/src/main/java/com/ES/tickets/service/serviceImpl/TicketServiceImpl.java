package com.ES.tickets.service.serviceImpl;

import com.ES.tickets.dto.request.AsignarTicketRequest;
import com.ES.tickets.dto.request.CambiarEstadoTicketRequest;
import com.ES.tickets.dto.request.CrearTicketRequest;
import com.ES.tickets.dto.response.TicketResponse;
import com.ES.tickets.entity.*;
import com.ES.tickets.entity.enums.EstadoTicket;
import com.ES.tickets.entity.enums.RolArea;
import com.ES.tickets.entity.enums.TipoNotificacion;
import com.ES.tickets.exception.RecursoNoEncontradoException;
import com.ES.tickets.exception.SolicitudInvalidaException;
import com.ES.tickets.mapper.TicketMapper;
import com.ES.tickets.repository.*;
import com.ES.tickets.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService {

    @Value("${app.storage.tickets-dir:./uploads/tickets}")
    private String ticketDir;

    private final TicketRepository ticketRepo;
    private final UsuarioRepository usuarioRepo;
    private final AreaRepository areaRepo;
    private final AreaMiembroRepository areaMiembroRepo;
    private final RegistroAuditoriaRepository registroRepo;
    private final NotificacionRepository notificacionRepo;
    private final TicketComentarioRepository comentarioRepo;
    private final TicketAdjuntoRepository adjuntoRepo;

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> listar() {
        return ticketRepo.findAll()
                .stream()
                .map(TicketMapper::crearTicketMapper)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TicketResponse obtener(Long id) {
        Ticket ticket = ticketRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Ticket no encontrado"));
        return TicketMapper.crearTicketMapper(ticket);
    }

    @Override
    @Transactional
    public TicketResponse crear(Long creadorId, CrearTicketRequest req, MultipartFile archivo) {
        Usuario creador = usuarioRepo.findById(creadorId)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario creador no válido o inactivo"));

        Area area = areaRepo.findById(req.areaId())
                .filter(Area::isActiva)
                .orElseThrow(() -> new RecursoNoEncontradoException("Area no válida o inactiva"));

        Usuario solicitante = null;
        if (req.solicitanteId() != null){
            solicitante = usuarioRepo.findById(req.solicitanteId())
                    .filter(Usuario::isActivo)
                    .orElseThrow(() -> new RecursoNoEncontradoException("Usuario solicitante no válido o inactivo"));
        }

        Ticket ticket = new Ticket();
        ticket.setCodigo(generarCodigoUnico());
        ticket.setArea(area);
        ticket.setCreadoPor(creador);
        ticket.setSolicitante(solicitante);
        ticket.setTitulo(req.titulo());
        ticket.setDescripcion(req.descripcion());
        ticket.setPrioridad(req.prioridad());
        ticket.setEstado(EstadoTicket.PENDIENTE);

        Ticket guardado = ticketRepo.save(ticket);

        if (archivo != null && !archivo.isEmpty()){
            guardarAdjunto(guardado, creador, archivo);
        }

        List<AreaMiembro> encargados = areaMiembroRepo
                .findByArea_IdAndRolAreaAndActivoTrue(area.getId(), RolArea.ENCARGADO);

        List<Notificacion> notificaciones = new ArrayList<>();
        for (AreaMiembro encargado : encargados){
            Notificacion notificacion = new Notificacion();
            notificacion.setUsuario(encargado.getUsuario());
            notificacion.setTicket(guardado);
            notificacion.setTipo(TipoNotificacion.NUEVO_TICKET_AREA);
            notificacion.setMensaje("Nuevo ticket " + guardado.getCodigo() + " en " + area.getNombre());
            notificacion.setLeida(false);
            notificaciones.add(notificacion);
        }
        if (!notificaciones.isEmpty()){
            notificacionRepo.saveAll(notificaciones);
        }

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("codigo", guardado.getCodigo());
        datosAuditoria.put("areaId", area.getId());
        datosAuditoria.put("prioridad", guardado.getPrioridad().name());
        datosAuditoria.put("estado", guardado.getEstado().name());
        if (solicitante != null) {
            datosAuditoria.put("solicitanteId", solicitante.getId());
        }
        if (archivo != null && !archivo.isEmpty()){
            datosAuditoria.put("tieneAdjunto", true);
            datosAuditoria.put("archivoNombre", archivo.getOriginalFilename());
        }
        registrarAuditoria(creador, "CREAR_TICKET", "TICKET", String.valueOf(guardado.getId()), datosAuditoria);

        return TicketMapper.crearTicketMapper(guardado);
    }

    @Override
    @Transactional
    public TicketResponse asignar(Long ticketId, Long actorId, AsignarTicketRequest req) {
        Ticket ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Ticket no encontrado o inválido"));

        if (ticket.getEstado() == EstadoTicket.CERRADO || ticket.getEstado() == EstadoTicket.CANCELADO) {
            throw new SolicitudInvalidaException("No se puede asignar un ticket cerrado o cancelado");
        }

        AreaMiembro encargado = areaMiembroRepo
                .findByArea_IdAndUsuario_IdAndActivoTrue(ticket.getArea().getId(), req.asigandoId())
                .filter(m -> m.getRolArea() == RolArea.ENCARGADO)
                .orElseThrow(() -> new SolicitudInvalidaException("El usuario no es un encargado activo de esta área"));

        AreaMiembro delegado = areaMiembroRepo
                .findByArea_IdAndUsuario_IdAndActivoTrue(ticket.getArea().getId(), req.asigandoId())
                .orElseThrow(() -> new SolicitudInvalidaException("El usuario asignado no pertenece o no está activo en el área"));

        boolean yaEstabaAsignado = ticket.getAsignadoA() != null;

        ticket.setAsignadoA(delegado.getUsuario());
        ticket.setAsignadoPor(encargado.getUsuario());
        ticket.setFechaProgramada(req.fechaProgramada());
        ticket.setHoraProgramada(req.horaProgramada());
        ticket.setDuracionMinutos(req.duracionMinutos());
        ticket.setInstrucciones(req.instrucciones());
        ticket.setAsignadoEn(LocalDateTime.now());
        ticket.setEstado(EstadoTicket.ASIGNADO);

        Ticket actualizado = ticketRepo.save(ticket);

        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(delegado.getUsuario());
        notificacion.setTicket(actualizado);
        notificacion.setTipo(yaEstabaAsignado ? TipoNotificacion.TICKET_REPROGRAMADO : TipoNotificacion.TICKET_ASIGNADO);
        notificacion.setMensaje((yaEstabaAsignado ? "Ticket reprogramado: " : "Ticket asignado: ")
                + actualizado.getCodigo() + " (" + req.fechaProgramada() + " " + req.horaProgramada() + ")");
        notificacion.setLeida(false);
        notificacionRepo.save(notificacion);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("codigo", actualizado.getCodigo());
        datosAuditoria.put("asignadoAId", delegado.getUsuario().getId());
        datosAuditoria.put("fechaProgramada", req.fechaProgramada().toString());
        datosAuditoria.put("horaProgramada", req.horaProgramada().toString());
        datosAuditoria.put("duracionMinutos", req.duracionMinutos());
        datosAuditoria.put("estado", actualizado.getEstado().name());
        registrarAuditoria(encargado.getUsuario(), "ASIGNAR_TICKET", "TICKET", String.valueOf(actualizado.getId()), datosAuditoria);
        return TicketMapper.crearTicketMapper(actualizado);
    }

    @Override
    @Transactional
    public TicketResponse actualizar(Long ticketId, Long actorId, CambiarEstadoTicketRequest req) {
        Ticket ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Ticket no encontrado: " + ticketId));
        Usuario actor = usuarioRepo.findById(actorId)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no válido o inactivo: " + actorId));

        String estadoAnterior = ticket.getEstado().name();

        if (ticket.getEstado() == EstadoTicket.CERRADO || ticket.getEstado() == EstadoTicket.CANCELADO){
            throw new SolicitudInvalidaException("No fue posible actualizar el estado del ticket");
        } else if (ticket.getEstado() == EstadoTicket.RESUELTO ) {
            throw new SolicitudInvalidaException("No es posible actualizar un ticket resuelto");
        }

        ticket.setEstado(req.estado());

        if (req.estado() == EstadoTicket.RESUELTO){
            ticket.setResueltoEn(LocalDateTime.now());
        }

        Ticket actualizado = ticketRepo.save(ticket);

        if (req.comentario() != null && !req.comentario().isBlank()) {
            TicketComentario comentario = new TicketComentario();
            comentario.setTicket(actualizado);
            comentario.setAutor(actor);
            comentario.setComentario(req.comentario().trim());
            comentario.setCreatedAt(LocalDateTime.now());
            comentarioRepo.save(comentario);
        }

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("codigo", actualizado.getCodigo());
        datosAuditoria.put("areaId", actualizado.getArea().getId());
        datosAuditoria.put("prioridad", actualizado.getPrioridad().name());
        datosAuditoria.put("estado anterior", estadoAnterior);
        datosAuditoria.put("estado Actual", actualizado.getEstado().name());
        if (actualizado.getSolicitante() != null) {
            datosAuditoria.put("solicitanteId", actualizado.getSolicitante().getId());
        }
        registrarAuditoria(actor, "CAMBIAR_ESTADO_TICKET", "TICKET", String.valueOf(actualizado.getId()), datosAuditoria);

        return TicketMapper.crearTicketMapper(actualizado);
    }

    private void registrarAuditoria(Usuario usuario, String accion, String entidad, String entidadId, Map<String, Object> datos){
        RegistroAuditoria registro = new RegistroAuditoria();
        registro.setUsuario(usuario);
        registro.setAccion(accion);
        registro.setEntidad(entidad);
        registro.setEntidadId(entidadId);
        registro.setDetalles(datos);
        registro.setCreatedAt(LocalDateTime.now());
        registroRepo.save(registro);
    }

    private String generarCodigoUnico() {
        String codigo;
        do {
            codigo = "TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (ticketRepo.existsByCodigo(codigo));
        return codigo;
    }

    private void guardarAdjunto(Ticket ticket, Usuario usuario, MultipartFile archivo) {
        String nombreOriginal = org.springframework.util.StringUtils.cleanPath(
                Objects.requireNonNullElse(archivo.getOriginalFilename(), "adjunto")
        );
        String extension = "";
        int dotIndex = nombreOriginal.lastIndexOf('.');
        if (dotIndex >= 0 && dotIndex < nombreOriginal.length() - 1) {
            extension = nombreOriginal.substring(dotIndex);
        }

        String storageKey = ticket.getCodigo() + "/" + UUID.randomUUID() + extension;
        java.nio.file.Path basePath = java.nio.file.Paths.get(ticketDir).toAbsolutePath().normalize();
        java.nio.file.Path destino = basePath.resolve(storageKey).normalize();

        if (!destino.startsWith(basePath)) {
            throw new SolicitudInvalidaException("Ruta de archivo no válida");
        }

        try {
            java.nio.file.Files.createDirectories(destino.getParent());
            java.nio.file.Files.copy(archivo.getInputStream(), destino, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (java.io.IOException e) {
            throw new SolicitudInvalidaException("No se ha podido generar el archivo adjunto");
        }

        String mimeType = archivo.getContentType() != null && !archivo.getContentType().isBlank()
                ? archivo.getContentType()
                : "application/octet-stream";

        TicketAdjunto adjunto = new TicketAdjunto();
        adjunto.setTicket(ticket);
        adjunto.setUsuario(usuario);
        adjunto.setNombreOriginal(nombreOriginal);
        adjunto.setStorageKey(storageKey);
        adjunto.setMimeType(mimeType);
        adjunto.setTamanoBytes(archivo.getSize());

        adjuntoRepo.save(adjunto);
    }
}
