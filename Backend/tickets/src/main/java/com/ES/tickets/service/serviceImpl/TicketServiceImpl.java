package com.ES.tickets.service.serviceImpl;

import com.ES.tickets.dto.request.*;
import com.ES.tickets.dto.response.AdjuntoResponse;
import com.ES.tickets.dto.response.ComentarioResponse;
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
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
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
        Ticket ticket = validarTicketExistnte(id);
        return TicketMapper.crearTicketMapper(ticket);
    }

    @Override
    @Transactional
    public TicketResponse crear(Long creadorId, CrearTicketRequest req, MultipartFile archivo) {
        Usuario creador = ObtenerUsuarioActivo(creadorId);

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
        Ticket ticket = validarTicketExistnte(ticketId);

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
        Ticket ticket = validarTicketExistnte(ticketId);

        Usuario actor = ObtenerUsuarioActivo(actorId);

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

    @Override
    @Transactional
    public TicketResponse cambiarEstado (Long ticketId, Long actorId, CambiarEstadoTicketRequest req){
        Usuario actor = ObtenerUsuarioActivo(actorId);

        Ticket ticket = validarTicketExistnte(ticketId);

        EstadoTicket estadoAnterior = ticket.getEstado();
        EstadoTicket nuevoEstado = req.estado();

        if (estadoAnterior == nuevoEstado ) {
            throw new SolicitudInvalidaException("El ticket ya se encuentra en estado: " + nuevoEstado);
        }

        validarTransicionEstado(estadoAnterior, nuevoEstado);

        ticket.setEstado(nuevoEstado);
        Ticket actualizado = ticketRepo.save(ticket);

        crearNotificacionSiAplica(
                actualizado.getCreadoPor(),
                actualizado,
                TipoNotificacion.CAMBIO_ESTADO,
                "El ticket " + actualizado.getCodigo() + " cambió de " + estadoAnterior + " a " + nuevoEstado
        );

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("estadoAnterior", estadoAnterior);
        datosAuditoria.put("nuevoEstado", nuevoEstado);
        if (req.comentario() != null && !req.comentario().isBlank()) {
            datosAuditoria.put("comentario", req.comentario());
        }
        registrarAuditoria(actor, "CAMBIAR_ESTADO_TICKET", "TICKET", String.valueOf(actualizado.getId()), datosAuditoria);

        return TicketMapper.crearTicketMapper(actualizado);

    }

    @Override
    @Transactional
    public TicketResponse reasignar (Long ticketId, Long actorId, ReasignarTicketRequest req) {
        Usuario actor = ObtenerUsuarioActivo(actorId);
        Ticket ticket = validarTicketExistnte(ticketId);

        if (ticket.getEstado() == EstadoTicket.CERRADO) {
            throw new SolicitudInvalidaException("No se puede reasignar un ticket cerrado");
        }

        AreaMiembro nuevoEncargadoMiembro = areaMiembroRepo
                .findByArea_IdAndUsuario_IdAndRolAreaAndActivoTrue(
                        ticket.getArea().getId(),
                        req.nuevoEncargado(),
                        RolArea.ENCARGADO
                )
                .orElseThrow(() -> new SolicitudInvalidaException("El usuario no es un encargado activo de esta área"));

        Usuario nuevoEncargado = nuevoEncargadoMiembro.getUsuario();
        if (!nuevoEncargado.isActivo()) {
            throw new SolicitudInvalidaException("El encargado seleccionado está inactivo");
        }

        Long encargadoAnteriorId = ticket.getAsignadoA() != null ? ticket.getAsignadoA().getId() : null;
        if (Objects.equals(encargadoAnteriorId, nuevoEncargado.getId())) {
            throw new SolicitudInvalidaException("El ticket ya está asignado a este encargado");
        }

        ticket.setAsignadoA(nuevoEncargado);
        if (ticket.getEstado() == EstadoTicket.PENDIENTE) {
            ticket.setEstado(EstadoTicket.EN_PROGRESO);
        }

        Ticket actualizado = ticketRepo.save(ticket);

        crearNotificacionSiAplica(
                nuevoEncargado,
                actualizado,
                TipoNotificacion.TICKET_ASIGNADO,
                "Se re asignó el ticket " + actualizado.getCodigo()
        );

        Map<String, Object> auditoria = new LinkedHashMap<>();
        auditoria.put("encargadoAnteriorId", encargadoAnteriorId);
        auditoria.put("nuevoEncargadoId", nuevoEncargado.getId());
        auditoria.put("estadoActual", actualizado.getEstado().name());
        if (req.motivo() != null && !req.motivo().isBlank()) {
            auditoria.put("motivo", req.motivo());
        }
        registrarAuditoria(actor, "REASIGNAR_TICKET", "TICKET", String.valueOf(actualizado.getId()), auditoria);

        return TicketMapper.crearTicketMapper(actualizado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ComentarioResponse> listarComentarios(Long ticketId) {
        validarTicketExistnte(ticketId);

        return comentarioRepo.findByTicket_IdOrderByCreatedAtAsc(ticketId)
                .stream()
                .map(c -> new ComentarioResponse(
                        c.getId(),
                        c.getTicket().getId(),
                        c.getAutor().getId(),
                        c.getAutor().getNombre(),
                        c.getComentario(),
                        c.getCreatedAt()
                ))
                .toList();
    }

    @Override
    @Transactional
    public ComentarioResponse agregarComentario(Long id, Long actorId, CrearComentarioRequest req) {
        Usuario actor = ObtenerUsuarioActivo(actorId);
        Ticket ticket = validarTicketExistnte(id);

        TicketComentario comentario = new TicketComentario();
        comentario.setTicket(ticket);
        comentario.setAutor(actor);
        comentario.setComentario(req.comentario().trim());
        comentario.setCreatedAt(LocalDateTime.now());

        TicketComentario guardado = comentarioRepo.save(comentario);

        registrarAuditoria(
                actor,
                "AGREGAR_COMENTARIO_TICKET",
                "TICKET",
                String.valueOf(ticket.getId()),
                Map.of(
                        "codigo", ticket.getCodigo(),
                        "ComentarioId", guardado.getId()
                )
        );
        return new ComentarioResponse(
                guardado.getId(),
                ticket.getId(),
                actor.getId(),
                actor.getNombre(),
                guardado.getComentario(),
                guardado.getCreatedAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdjuntoResponse> listarAdjuntos(Long id) {
        Ticket ticket = validarTicketExistnte(id);

        return adjuntoRepo.findByTicket_IdOrderByIdAsc(id)
                .stream()
                .map(this::toAdjuntoResponse)
                .toList();
    }

    @Override
    @Transactional
    public AdjuntoResponse subirAdjunto(Long id, Long actorId, MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new SolicitudInvalidaException("Debes enviar un archivo adjunto válido.");
        }
        Usuario actor = ObtenerUsuarioActivo(actorId);
        Ticket ticket = validarTicketExistnte(id);

        TicketAdjunto guardado = guardarAdjunto(ticket, actor, archivo);

        registrarAuditoria(
                actor,
                "SUBIR_ADJUNTO_TICKET",
                "TIKCET",
                String.valueOf(ticket.getId()),
                Map.of(
                        "codigo", ticket.getCodigo(),
                        "adjuntoId", guardado.getId()
                )
        );

        return toAdjuntoResponse(guardado);
    }

    @Override
    public ResponseEntity<Resource> descargarAdjunto(Long ticketId, Long adjuntoId) {
        validarTicketExistnte(ticketId);

        TicketAdjunto adjunto = adjuntoRepo.findByIdAndTicket_Id(adjuntoId, ticketId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Adjunto no encontrado para este ticket"));

        java.nio.file.Path basePath = java.nio.file.Paths.get(ticketDir).toAbsolutePath().normalize();
        java.nio.file.Path archivoPath = basePath.resolve(adjunto.getStorageKey()).normalize();

        if (!archivoPath.startsWith(basePath) || !java.nio.file.Files.exists(archivoPath)) {
            throw new RecursoNoEncontradoException("El archivo físico no existe en el almacenamiento");
        }

        try {
            Resource resource = new UrlResource(archivoPath.toUri());
            String contentType = adjunto.getMimeType() != null ? adjunto.getMimeType() : "application/octet-stream";

            return ResponseEntity.ok()
                    .contentType(org.springframework.http.MediaType.parseMediaType(contentType))
                    .header(
                            org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + adjunto.getNombreOriginal() + "\""
                    )
                    .body(resource);
        } catch (java.net.MalformedURLException e) {
            throw new SolicitudInvalidaException("No se pudo leer el archivo adjunto");
        }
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

    private TicketAdjunto guardarAdjunto(Ticket ticket, Usuario usuario, MultipartFile archivo) {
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

        return adjuntoRepo.save(adjunto);
    }

    private void validarTransicionEstado(EstadoTicket actual, EstadoTicket siguiente) {
        boolean valida = switch (actual) {
            case PENDIENTE -> siguiente == EstadoTicket.ASIGNADO
                    || siguiente == EstadoTicket.EN_PROGRESO
                    || siguiente == EstadoTicket.CANCELADO;
            case ASIGNADO -> siguiente == EstadoTicket.EN_PROGRESO
                    || siguiente == EstadoTicket.CANCELADO;
            case EN_PROGRESO -> siguiente == EstadoTicket.RESUELTO
                    || siguiente == EstadoTicket.PENDIENTE
                    || siguiente == EstadoTicket.CANCELADO;
            case RESUELTO -> siguiente == EstadoTicket.CERRADO
                    || siguiente == EstadoTicket.EN_PROGRESO;
            case CERRADO, CANCELADO -> false;
        };
        if (!valida) {
            throw new SolicitudInvalidaException("Transición de estado no permitida: " + actual + " -> " + siguiente);
        }
    }

    private void crearNotificacionSiAplica (
            Usuario nuevoEncargado,
            Ticket ticket,
            TipoNotificacion tipo,
            String mensaje
    ){
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(nuevoEncargado);
        notificacion.setTicket(ticket);
        notificacion.setTipo(tipo);
        notificacion.setMensaje(mensaje);
        notificacion.setLeida(false);

        notificacionRepo.save(notificacion);
    }

    private Ticket validarTicketExistnte(Long ticketId){
        return ticketRepo.findById(ticketId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Ticket no encontrado"));
    }

    private Usuario ObtenerUsuarioActivo (Long id){
        return usuarioRepo.findById(id)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no válido o inactivo: " + id));
    }

    private AdjuntoResponse toAdjuntoResponse(TicketAdjunto adjunto) {
        return new AdjuntoResponse(
                adjunto.getId(),
                adjunto.getTicket().getId(),
                adjunto.getNombreOriginal(),
                adjunto.getMimeType(),
                adjunto.getTamanoBytes(),
                adjunto.getUsuario().getId(),
                adjunto.getUsuario().getNombre(),
                adjunto.getCreatedAt()
        );
    }
}
