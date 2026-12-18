package com.ES.tickets.repository;

import com.ES.tickets.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TicketReporteRepository extends JpaRepository<Ticket, Long> {

    @Query("""
            SELECT DISTINCT t
            FROM Ticket t
            JOIN FETCH t.area a
            JOIN FETCH t.creadoPor cp
            LEFT JOIN FETCH t.solicitante s
            LEFT JOIN FETCH t.asignadoA aa
            WHERE t.createdAt >= :desde
              AND t.createdAt < :hasta
              AND (:areaId IS NULL OR a.id = :areaId)
              AND (
                    :userId IS NULL
                    OR cp.id = :userId
                    OR (s IS NOT NULL AND s.id = :userId)
                    OR (aa IS NOT NULL AND aa.id = :userId)
                  )
            ORDER BY t.createdAt DESC
            """)
    List<Ticket> buscarParaInforme(
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            @Param("areaId") Long areaId,
            @Param("userId") Long userId
    );
}
