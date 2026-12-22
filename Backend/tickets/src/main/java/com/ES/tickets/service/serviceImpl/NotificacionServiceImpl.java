package com.ES.tickets.service.serviceImpl;

import com.ES.tickets.dto.response.NotificacionResponse;
import com.ES.tickets.entity.Notificacion;
import com.ES.tickets.exception.RecursoNoEncontradoException;
import com.ES.tickets.mapper.NotificacionMapper;
import com.ES.tickets.repository.NotificacionRepository;
import com.ES.tickets.repository.UsuarioRepository;
import com.ES.tickets.service.NotificacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificacionServiceImpl implements NotificacionService {

    private final NotificacionRepository notificacionRepo;
    private final UsuarioRepository usuarioRepo;
    private final NotificacionMapper notificacionMapper;

    @Override
    @Transactional(readOnly = true)
    public List<NotificacionResponse> listarPorUsuario(Long usuarioId, boolean soloNoLeidas, int page, int size) {
        if (!usuarioRepo.existsById(usuarioId)) {
            throw new RecursoNoEncontradoException("Usuario no encontrado");
        }

        Pageable pageable = PageRequest.of(page, size);

        Page<Notificacion> pagina = soloNoLeidas
                ? notificacionRepo.findByUsuario_IdAndLeidaFalseOrderByCreatedAtDesc(usuarioId, pageable)
                : notificacionRepo.findByUsuario_IdOrderByCreatedAtDesc(usuarioId, pageable);

        return pagina.getContent()
                .stream()
                .map(notificacionMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long contarNoLeidas(Long usuarioId) {
        if (!usuarioRepo.existsById(usuarioId)) {
            throw new RecursoNoEncontradoException("Usuario no encontrado");
        }
        return notificacionRepo.countByUsuario_IdAndLeidaFalse(usuarioId);
    }

    @Override
    @Transactional
    public NotificacionResponse marcarComoLeida(Long id) {
        Notificacion notificacion = notificacionRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Notificación no encontrada"));

        if (!notificacion.isLeida()) {
            notificacion.setLeida(true);
            notificacion = notificacionRepo.save(notificacion);
        }

        return notificacionMapper.toResponse(notificacion);
    }

    @Override
    @Transactional
    public int marcarTodasComoLeidas(Long usuarioId, int page, int size) {
        if (!usuarioRepo.existsById(usuarioId)) {
            throw new RecursoNoEncontradoException("Usuario no encontrado");
        }

        Pageable pageable = PageRequest.of(page, size);

        List<Notificacion> noLeidas = notificacionRepo.findByUsuario_IdAndLeidaFalseOrderByCreatedAtDesc(usuarioId, pageable).getContent();
        for (Notificacion n : noLeidas) {
            n.setLeida(true);
        }
        notificacionRepo.saveAll(noLeidas);
        return noLeidas.size();
    }
}
