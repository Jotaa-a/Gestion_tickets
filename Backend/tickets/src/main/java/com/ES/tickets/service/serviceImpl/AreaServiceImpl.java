package com.ES.tickets.service.serviceImpl;

import com.ES.tickets.dto.request.AreaActualizarRequest;
import com.ES.tickets.dto.request.AreaCrearRequest;
import com.ES.tickets.dto.response.AreaDetalleResponse;
import com.ES.tickets.dto.response.AreaResumenResponse;
import com.ES.tickets.entity.Area;
import com.ES.tickets.entity.RegistroAuditoria;
import com.ES.tickets.entity.Usuario;
import com.ES.tickets.exception.ConflictoException;
import com.ES.tickets.exception.RecursoNoEncontradoException;
import com.ES.tickets.exception.SolicitudInvalidaException;
import com.ES.tickets.mapper.AreaMapper;
import com.ES.tickets.repository.AreaRepository;
import com.ES.tickets.repository.RegistroAuditoriaRepository;
import com.ES.tickets.service.AreaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AreaServiceImpl implements AreaService {

    private final AreaRepository areaRepo;
    private final RegistroAuditoriaRepository registroRepo;

    @Override
    @Transactional(readOnly = true)
    public List<AreaResumenResponse> listar() {
        return areaRepo.findAll()
                .stream()
                .map(AreaMapper::areaResumenMapper)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AreaDetalleResponse obtener(Long id) {
        Area area = areaRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Area no encontrada"));

        return AreaMapper.areaDetalleMapper(area);
    }

    @Override
    @Transactional
    public AreaResumenResponse crear(AreaCrearRequest req) {
        if (req == null) {
            return  null;
        }

        if (areaRepo.existsByCodigo(req.codigo()) ) {
            throw new ConflictoException("Ya existe un area con codigo: " + req.codigo());
        }

        if (areaRepo.existsByNombre(req.nombre())) {
            throw new ConflictoException("Ya existe un area con nombre: " + req.nombre());
        }

        String codiogoNormalizado = req.codigo().trim().toLowerCase();
        String nombreNormalizado = req.nombre().trim();

        Area area = new Area();
        area.setNombre(nombreNormalizado);
        area.setCodigo(codiogoNormalizado);
        area.setDescripcion(req.descripcion());

        Area guardada = areaRepo.save(area);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("Area", guardada.getNombre());
        datosAuditoria.put("codigo", guardada.getCodigo());
        if (guardada.getDescripcion() != null && !guardada.getDescripcion().isBlank()){datosAuditoria.put("Descripción", guardada.getDescripcion());}
        datosAuditoria.put("activo", guardada.isActiva());

        registrarAuditoria(null, "CREAR_AREA", "AREA", String.valueOf(guardada.getId()), datosAuditoria);

        return AreaMapper.areaResumenMapper(guardada);
    }

    @Override
    @Transactional
    public AreaResumenResponse actualizar(Long id, AreaActualizarRequest req) {
        if (req == null){
            throw new SolicitudInvalidaException("no se pudo procesar la solicitud.");
        }

        Area area = areaRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El área no está registrada"));

        if (!area.isActiva()){
            throw new SolicitudInvalidaException("El área está inactiva");
        }

        String codigoNormalizado = req.codigo().trim().toUpperCase();
        String nombreNormalizado = req.nombre().trim();

        areaRepo.findByCodigo(codigoNormalizado)
                .filter(existente -> !existente.getId().equals(id))
                .ifPresent(existente -> {
                    throw new ConflictoException("Ya existe un area con codigo: " + req.codigo());
                });

        areaRepo.findByNombre(nombreNormalizado)
                .filter(existente -> !existente.getId().equals(id))
                .ifPresent(existente -> {
                    throw new ConflictoException("Ya existe un area con nombre: " + req.nombre());
                });

        area.setNombre(nombreNormalizado);
        area.setCodigo(codigoNormalizado);
        area.setDescripcion(req.descripcion());
        area.setActiva(req.activa());

        Area actualizada = areaRepo.save(area);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("Area", actualizada.getNombre());
        datosAuditoria.put("codigo", actualizada.getCodigo());
        if (actualizada.getDescripcion() != null && !actualizada.getDescripcion().isBlank()){datosAuditoria.put("Descripción", actualizada.getDescripcion());}
        datosAuditoria.put("activo", actualizada.isActiva());

        registrarAuditoria(null, "ACTUALIZAR_AREA", "AREA", String.valueOf(actualizada.getId()), datosAuditoria);

        return AreaMapper.areaResumenMapper(actualizada);
    }

    @Override
    @Transactional
    public void desactivar(Long id) {
        Area area = areaRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Area no encontrada"));

        if (!area.isActiva()){throw new ConflictoException("El área ya está desactivada");}

        area.setActiva(false);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("Area", area.getNombre());
        datosAuditoria.put("codigo", area.getCodigo());
        if (area.getDescripcion() != null && !area.getDescripcion().isBlank()){datosAuditoria.put("Descripción", area.getDescripcion());}
        datosAuditoria.put("activo", area.isActiva());

        registrarAuditoria(null, "DESACTIVAR_AREA", "AREA", String.valueOf(area.getId()), datosAuditoria);

        areaRepo.save(area);
    }

    @Override
    @Transactional
    public void activar(Long id) {
        Area area = areaRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Área no encontrada"));

        if (area.isActiva()){throw new ConflictoException("El área ya está activa");}

        area.setActiva(true);

        Map<String, Object> datosAuditoria = new LinkedHashMap<>();
        datosAuditoria.put("Area", area.getNombre());
        datosAuditoria.put("codigo", area.getCodigo());
        if (area.getDescripcion() != null && !area.getDescripcion().isBlank()){datosAuditoria.put("Descripción", area.getDescripcion());}
        datosAuditoria.put("activo", area.isActiva());

        registrarAuditoria(null, "ACTIVAR_AREA", "AREA", String.valueOf(area.getId()), datosAuditoria);

        areaRepo.save(area);

    }

    private void registrarAuditoria (Usuario usuario, String accion, String entidad, String entidadId, Map<String, Object> datos) {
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
