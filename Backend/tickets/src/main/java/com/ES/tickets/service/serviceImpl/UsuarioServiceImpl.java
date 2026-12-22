package com.ES.tickets.service.serviceImpl;

import com.ES.tickets.dto.request.UsuarioActualizarRequest;
import com.ES.tickets.dto.request.UsuarioCrearRequest;
import com.ES.tickets.dto.response.UsuarioResumenResponse;
import com.ES.tickets.entity.AreaMiembro;
import com.ES.tickets.entity.RegistroAuditoria;
import com.ES.tickets.entity.Usuario;
import com.ES.tickets.entity.enums.EstadoTicket;
import com.ES.tickets.entity.enums.RolArea;
import com.ES.tickets.exception.ConflictoException;
import com.ES.tickets.exception.RecursoNoEncontradoException;
import com.ES.tickets.exception.SolicitudInvalidaException;
import com.ES.tickets.mapper.UsuarioMapper;
import com.ES.tickets.repository.AreaMiembroRepository;
import com.ES.tickets.repository.RegistroAuditoriaRepository;
import com.ES.tickets.repository.TicketRepository;
import com.ES.tickets.repository.UsuarioRepository;
import com.ES.tickets.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepo;
    private final RegistroAuditoriaRepository registroRepo;
    private final PasswordEncoder encoder;
    private final TicketRepository ticketRepo;
    private final AreaMiembroRepository areaMiembroRepo;

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("@adminSecurity.isAdmin(authentication)")
    public List<UsuarioResumenResponse> listar() {
        return usuarioRepo.findAll()
                .stream()
                .map(UsuarioMapper::usuarioMapper)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("@adminSecurity.isAdmin(authentication)")
    public UsuarioResumenResponse obtener(Long id) {
        Usuario usuario = usuarioRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        return UsuarioMapper.usuarioMapper(usuario);
    }

    @Override
    @Transactional
    @PreAuthorize("@adminSecurity.isAdmin(authentication)")
    public UsuarioResumenResponse crear(UsuarioCrearRequest req) {
        if (req == null) {
            throw new SolicitudInvalidaException("No se pudo procesar la solicitud");
        }

        String emailNormalizado = req.email().trim().toLowerCase();
        if (usuarioRepo.existsByEmail(emailNormalizado)) {
            throw new ConflictoException("Ya existe un usuario registrado con el correo ingresado");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(req.nombre().trim());
        usuario.setEmail(emailNormalizado);
        usuario.setPasswordHash(encoder.encode(req.password()));
        usuario.setRolSistema(req.rolSistema());
        usuario.setActivo(true);

        Usuario guardado = usuarioRepo.save(usuario);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("nombre", guardado.getNombre());
        datosAuditoria.put("email", guardado.getEmail());
        datosAuditoria.put("rolSistema", guardado.getRolSistema().name());
        datosAuditoria.put("activo", guardado.isActivo());

        registrarAuditoria(null, "CREAR_USUARIO", "USUARIO", String.valueOf(guardado.getId()), datosAuditoria);

        return UsuarioMapper.usuarioMapper(guardado);
    }

    @Override
    @Transactional
    @PreAuthorize("@adminSecurity.isAdmin(authentication)")
    public UsuarioResumenResponse actualizar(Long id, UsuarioActualizarRequest req) {
        if (req == null) {
            throw new SolicitudInvalidaException("No se pudo procesar la solicitud");
        }

        Usuario usuario = usuarioRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        if (!usuario.isActivo()) {
            throw new SolicitudInvalidaException("El usuario está inactivo");
        }

        String emailNormalizado = req.email().trim().toLowerCase();
        usuarioRepo.findByEmail(emailNormalizado)
                .filter(existente -> !existente.getId().equals(id))
                .ifPresent(existente -> {
                    throw new ConflictoException("Ya existe un usuario registrado con el correo");
                });

        usuario.setNombre(req.nombre().trim());
        usuario.setEmail(emailNormalizado);
        usuario.setRolSistema(req.rolSistema());
        usuario.setActivo(req.activo());

        Usuario actualizado = usuarioRepo.save(usuario);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("nombre", actualizado.getNombre());
        datosAuditoria.put("email", actualizado.getEmail());
        datosAuditoria.put("rolSistema", actualizado.getRolSistema().name());
        datosAuditoria.put("activo", actualizado.isActivo());

        registrarAuditoria(null, "ACTUALIZAR_USUARIO", "USUARIO", String.valueOf(actualizado.getId()), datosAuditoria);

        return UsuarioMapper.usuarioMapper(actualizado);
    }

    @Override
    @Transactional
    @PreAuthorize("@adminSecurity.isAdmin(authentication)")
    public void desactivar(Long id) {
        Usuario usuario = usuarioRepo.findById(id)
                .orElseThrow(() -> new ConflictoException("Usuario no encontrado"));

        if (!usuario.isActivo()) throw new ConflictoException("El usuario ya se encuentra inactivo");

        boolean tieneTicketsAsignados = ticketRepo.existsByAsignadoA_IdAndEstadoIn(
                usuario.getId(),
                List.of(EstadoTicket.ASIGNADO, EstadoTicket.EN_PROGRESO)
        );

        if (tieneTicketsAsignados) {
            throw new ConflictoException("El usuario no puede desactivarse si tiene tickets asignados");
        }

        List<AreaMiembro> membresiasEncargado = areaMiembroRepo.findByUsuario_IdAndActivoTrue(usuario.getId())
                .stream()
                .filter(m -> m.getRolArea() == RolArea.ENCARGADO)
                .toList();

        for (AreaMiembro membresia : membresiasEncargado) {
            Long areaId = membresia.getArea().getId();
            long cantidadEncargadosActivos = areaMiembroRepo
                    .countByArea_IdAndRolAreaAndActivoTrue(areaId, RolArea.ENCARGADO);

            if (cantidadEncargadosActivos <= 1){
                throw new ConflictoException(
                        "No se puede desactivar al usaurio porque es el unico encargado del área "
                        + membresia.getArea().getNombre()
                );
            }
        }

        usuario.setActivo(false);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("nombre", usuario.getNombre());
        datosAuditoria.put("email", usuario.getEmail());
        datosAuditoria.put("rolSistema", usuario.getRolSistema().name());
        datosAuditoria.put("activo", usuario.isActivo());

        registrarAuditoria(null, "DESACTIVAR_USUARIO", "USUARIO", String.valueOf(usuario.getId()), datosAuditoria);

        usuarioRepo.save(usuario);
    }

    @Override
    @Transactional
    @PreAuthorize("@adminSecurity.isAdmin(authentication)")
    public void activar(Long id){
        Usuario usuario = usuarioRepo.findById(id)
                .orElseThrow(() -> new ConflictoException("Usuario no encontrado"));

        usuario.setActivo(true);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("nombre", usuario.getNombre());
        datosAuditoria.put("email", usuario.getEmail());
        datosAuditoria.put("rolSistema", usuario.getRolSistema().name());
        datosAuditoria.put("activo", usuario.isActivo());

        registrarAuditoria(null, "ACTIVAR_USUARIO", "USUARIO", String.valueOf(usuario.getId()), datosAuditoria);
        usuarioRepo.save(usuario);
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
}
