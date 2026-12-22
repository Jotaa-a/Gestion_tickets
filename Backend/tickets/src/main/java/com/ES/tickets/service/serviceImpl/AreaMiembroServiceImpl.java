package com.ES.tickets.service.serviceImpl;

import com.ES.tickets.dto.request.AreaMiembroActualizarRequest;
import com.ES.tickets.dto.request.AreaMiembroAgregarRequest;
import com.ES.tickets.dto.response.AreaMiembroResponse;
import com.ES.tickets.entity.Area;
import com.ES.tickets.entity.AreaMiembro;
import com.ES.tickets.entity.RegistroAuditoria;
import com.ES.tickets.entity.Usuario;
import com.ES.tickets.exception.ConflictoException;
import com.ES.tickets.exception.RecursoNoEncontradoException;
import com.ES.tickets.exception.SolicitudInvalidaException;
import com.ES.tickets.mapper.AreaMiembroMapper;
import com.ES.tickets.repository.AreaMiembroRepository;
import com.ES.tickets.repository.AreaRepository;
import com.ES.tickets.repository.RegistroAuditoriaRepository;
import com.ES.tickets.repository.UsuarioRepository;
import com.ES.tickets.service.AreaMiembroService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AreaMiembroServiceImpl implements AreaMiembroService {

    private final AreaMiembroRepository areaMRepo;
    private final RegistroAuditoriaRepository registroRepo;
    private final AreaRepository areaRepo;
    private final UsuarioRepository usuarioRepo;
    private final AreaMiembroMapper areaMiembroMapper;

    @Override
    @Transactional(readOnly = true)
    public List<AreaMiembroResponse> listar() {
        return areaMRepo.findAll()
                .stream()
                .map(areaMiembroMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AreaMiembroResponse obtener(Long id) {
        AreaMiembro areaMiembro = areaMRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Area mmiembro no encontrada"));

        return areaMiembroMapper.toResponse(areaMiembro);
    }

    @Override
    @Transactional
    public AreaMiembroResponse crear(AreaMiembroAgregarRequest req) {
        if (req == null){
            throw new SolicitudInvalidaException("No se pudo procesar la solicitud");
        }

        Area area = areaRepo.findById(req.areaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Área no encontrada"));
        if (!area.isActiva()) {
            throw new SolicitudInvalidaException("El área está inactiva");
        }

        Usuario usuario = usuarioRepo.findById(req.usuarioId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        if (!usuario.isActivo()) {
            throw new SolicitudInvalidaException("El usuario está inactivo");
        }

        if (areaMRepo.existsByArea_IdAndUsuario_IdAndActivoTrue(area.getId(), usuario.getId())) {
            throw new ConflictoException("El usuario ya es miembro activo de esta área");
        }

        AreaMiembro areaMiembro = new AreaMiembro();
        areaMiembro.setArea(area);
        areaMiembro.setUsuario(usuario);
        areaMiembro.setRolArea(req.rolArea());
        areaMiembro.setActivo(true);
        areaMiembro.setCreatedAt(LocalDateTime.now());

        AreaMiembro guardado = areaMRepo.save(areaMiembro);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("area", guardado.getArea().getNombre());
        datosAuditoria.put("usuario", guardado.getUsuario().getNombre());
        datosAuditoria.put("rolArea", guardado.getRolArea().name());

        registrarDatos(null, "CREAR_AREA_MIEMBRO", "AREA_MIEMBRO", String.valueOf(guardado.getId()), datosAuditoria);

        return areaMiembroMapper.toResponse(guardado);
    }

    @Override
    @Transactional
    public AreaMiembroResponse actualizar (Long id, AreaMiembroActualizarRequest req) {
        if (req == null){
            throw new SolicitudInvalidaException("No se pudo procesar la solicitud");
        }

        AreaMiembro areaMiembro = areaMRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Area miembro no encontrada"));

        Area area = areaRepo.findById(req.areaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Área no encontrada"));
        if (!area.isActiva()) {
            throw new SolicitudInvalidaException("El área está inactivo");
        }

        Usuario usuario = usuarioRepo.findById(req.usuarioId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        if (!usuario.isActivo()) {
            throw new SolicitudInvalidaException("El usuario está inactivo");
        }

        areaMRepo.findByArea_IdAndUsuario_IdAndActivoTrue(area.getId(), usuario.getId())
                .filter(existente -> !existente.getId().equals(id))
                .ifPresent(existente -> {
                    throw new ConflictoException("Ya existe un miembro activo con ese usuario en el área");
                });

        areaMiembro.setArea(area);
        areaMiembro.setUsuario(usuario);
        areaMiembro.setRolArea(req.rolArea());
        areaMiembro.setActivo(req.activo());
        areaMiembro.setCreatedAt(area.getCreatedAt());

        AreaMiembro actualizada = areaMRepo.save(areaMiembro);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("area", actualizada.getArea().getNombre());
        datosAuditoria.put("usuario", actualizada.getUsuario().getNombre());
        datosAuditoria.put("rolArea", actualizada.getRolArea().name());
        datosAuditoria.put("activa", actualizada.isActivo());

        registrarDatos(null, "ACTUALIZAR_AREA_MIEMBRO", "AREA_MIEMBRO", String.valueOf(actualizada.getId()), datosAuditoria);

        return areaMiembroMapper.toResponse(actualizada);
    }

    @Override
    @Transactional
    public void desactivar(Long id) {
        AreaMiembro areaMiembro = areaMRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Area miembro no encontrada"));

        if (!areaMiembro.isActivo()) {throw new ConflictoException("El area miembro ya está inactiva");}

        areaMiembro.setActivo(false);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("area", areaMiembro.getArea().getNombre());
        datosAuditoria.put("usuario", areaMiembro.getUsuario().getNombre());
        datosAuditoria.put("rolArea", areaMiembro.getRolArea().name());
        datosAuditoria.put("activa", areaMiembro.isActivo());

        registrarDatos(null, "DESACTIVAR_AREA", "AREA_MIEMBRO", String.valueOf(areaMiembro.getId()), datosAuditoria);


        areaMRepo.save(areaMiembro);
    }

    @Override
    @Transactional
    public void activar(Long id) {
        AreaMiembro areaMiembro = areaMRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Area miembro no encontrada"));

        if (areaMiembro.isActivo()) {throw new ConflictoException("El area miembro ya está activa");}

        areaMiembro.setActivo(true);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("area", areaMiembro.getArea().getNombre());
        datosAuditoria.put("usuario", areaMiembro.getUsuario().getNombre());
        datosAuditoria.put("rolArea", areaMiembro.getRolArea().name());
        datosAuditoria.put("activa", areaMiembro.isActivo());

        registrarDatos(null, "ACTIVAR_AREA", "AREA_MIEMBRO", String.valueOf(areaMiembro.getId()), datosAuditoria);

        areaMRepo.save(areaMiembro);

    }

    public void registrarDatos (Usuario usuario, String accion, String entidad, String entidadId, Map<String, Object> datos) {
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
