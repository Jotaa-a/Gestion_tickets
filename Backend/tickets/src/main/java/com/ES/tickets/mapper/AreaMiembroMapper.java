package com.ES.tickets.mapper;

import com.ES.tickets.dto.response.AreaMiembroResponse;
import com.ES.tickets.entity.AreaMiembro;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {AreaMapper.class, UsuarioMapper.class})
public interface AreaMiembroMapper {

    @Mapping(source = "area", target = "area")
    @Mapping(source = "usuario", target = "usuario")
    AreaMiembroResponse toResponse(AreaMiembro miembro);
}
