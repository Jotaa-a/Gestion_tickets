package com.ES.tickets.mapper;

import com.ES.tickets.dto.response.AreaDetalleResponse;
import com.ES.tickets.dto.response.AreaResumenResponse;
import com.ES.tickets.entity.Area;

public final class AreaMapper {

    private AreaMapper(){
    }

    public static AreaResumenResponse areaResumenMapper(Area a){

        if (a == null){
            return null;
        }

        return new AreaResumenResponse(
                a.getId(),
                a.getNombre(),
                a.getCodigo(),
                a.isActiva()
        );
    }

    public static AreaDetalleResponse areaDetalleMapper(Area a) {

        if (a == null) {
            return null;
        }

        return new AreaDetalleResponse(
                a.getId(),
                a.getNombre(),
                a.getCodigo(),
                a.getDescripcion(),
                a.isActiva()
        );
    }
}
