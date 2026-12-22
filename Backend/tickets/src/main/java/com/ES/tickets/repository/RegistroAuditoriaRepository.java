package com.ES.tickets.repository;


import com.ES.tickets.dto.response.RegistroAuditoriaResponse;
import com.ES.tickets.entity.RegistroAuditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface RegistroAuditoriaRepository extends JpaRepository<RegistroAuditoria, Long> {
    @Query(
        value = """
            select r from RegistroAuditoria r
            left join FETCH r.usuario
            where (:entidad is null or upper(r.entidad) = upper(:entidad))
                and (:entidadId is null or r.entidadId = :entidadId)
                and (:usuarioId is null or r.usuario.id = :usuarioId)
                and (:accion is null or upper(r.accion) = upper(:accion))
                and (:desde is null or r.createdAt >= :desde)
                and (:hasta is null or r.createdAt <= :hasta)
            order by r.createdAt desc
        """,
        countQuery = """
            select count(r) from RegistroAuditoria r
            left join r.usuario
            where (:entidad is null or upper(r.entidad) = upper(:entidad))
                    and (:entidadId is null or r.entidadId = :entidadId)
                    and (:usuarioId is null or r.usuario.id = :usuarioId)
                    and (:accion is null or upper(r.accion) = upper(:accion))
                    and (:desde is null or r.createdAt >= :desde)
                    and (:hasta is null or r.createdAt <= :hasta)
        """
    )
    Page<RegistroAuditoria> buscarConFiltros(
            @Param("entidad") String entidad,
            @Param("entidadId") String entidadId,
            @Param("usuarioId") Long usuarioId,
            @Param("accion") String accion,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            Pageable pageable
    );

}