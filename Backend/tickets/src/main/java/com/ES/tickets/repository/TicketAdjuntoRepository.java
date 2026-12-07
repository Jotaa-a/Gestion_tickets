package com.ES.tickets.repository;

import com.ES.tickets.entity.TicketAdjunto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TicketAdjuntoRepository extends JpaRepository<TicketAdjunto, Long> {
    List<TicketAdjunto> findByTicket_IdOrderByIdAsc (Long ticketId);
    Optional<TicketAdjunto> findByIdAndTicket_Id (Long id, Long ticketId);

    List<TicketAdjunto> id(Long id);
}
