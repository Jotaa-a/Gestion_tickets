package com.ES.tickets.service.serviceImpl;

import com.ES.tickets.dto.request.UsuarioActualizarRequest;
import com.ES.tickets.dto.request.UsuarioCrearRequest;
import com.ES.tickets.dto.response.UsuarioResumenResponse;
import com.ES.tickets.entity.Usuario;
import com.ES.tickets.exception.ConflictoException;
import com.ES.tickets.exception.RecursoNoEncontradoException;
import com.ES.tickets.exception.SolicitudInvalidaException;
import com.ES.tickets.mapper.UsuarioMapper;
import com.ES.tickets.repository.UsuarioRepository;
import com.ES.tickets.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepo;
    private final PasswordEncoder encoder;

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResumenResponse> listar() {
        return usuarioRepo.findAll()
                .stream()
                .map(UsuarioMapper::usuarioMapper)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioResumenResponse obtener(Long id) {
        Usuario usuario = usuarioRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        return UsuarioMapper.usuarioMapper(usuario);
    }

    @Override
    @Transactional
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
        return UsuarioMapper.usuarioMapper(guardado);
    }

    @Override
    @Transactional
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
        return UsuarioMapper.usuarioMapper(actualizado);
    }

    @Override
    @Transactional
    public void desactivar(Long id) {
        Usuario usuario = usuarioRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        usuario.setActivo(false);
        usuarioRepo.save(usuario);
    }
}
