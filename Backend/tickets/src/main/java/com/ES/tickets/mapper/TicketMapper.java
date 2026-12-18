package com.ES.tickets.mapper;

import com.ES.tickets.dto.response.AreaResumenResponse;
import com.ES.tickets.dto.response.ComentarioResponse;
import com.ES.tickets.dto.response.TicketResponse;
import com.ES.tickets.dto.response.UsuarioResumenResponse;
import com.ES.tickets.entity.Area;
import com.ES.tickets.entity.Ticket;
import com.ES.tickets.entity.Usuario;

import java.util.List;


public final class TicketMapper {

    private TicketMapper () {
    }

    public static TicketResponse crearTicketMapper(Ticket t){
        return crearTicketMapper(t, List.of());
    }

    public static TicketResponse crearTicketMapper(Ticket t, List<ComentarioResponse> comentarios){
        if (t == null) {
            return null;
        }

        List<ComentarioResponse> comentariosDto = comentarios == null
                ? List.of()
                : comentarios;
        return new TicketResponse(t.getId(),
            t.getCodigo(), toAreaResumen(t.getArea()), toUsuarioResumen(t.getCreadoPor()),
            toUsuarioResumen(t.getSolicitante()), toUsuarioResumen(t.getAsignadoA()),
            toUsuarioResumen(t.getAsignadoPor()), t.getTitulo(), t.getDescripcion(),
            t.getPrioridad(), t.getEstado(), t.getFechaProgramada(), t.getHoraProgramada(),
            t.getDuracionMinutos(), t.getInstrucciones(), t.getAsignadoEn(), t.getIniciadoEn(), t.getResueltoEn(),
            t.getCreatedAt(), t.getUpdatedAt(), comentariosDto
        );
    }



    public static AreaResumenResponse toAreaResumen(Area area) {
        if (area == null) return null;

        return new AreaResumenResponse(
                area.getId(),
                area.getNombre(),
                area.getCodigo(),
                area.isActiva()
        );
    }

    public static UsuarioResumenResponse toUsuarioResumen(Usuario usuario) {
        if (usuario == null) return null;

        return new UsuarioResumenResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getEmail(),
                usuario.isActivo()
        );
    }


}
