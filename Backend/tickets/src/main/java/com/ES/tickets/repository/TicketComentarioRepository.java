package com.ES.tickets.repository;

import com.ES.tickets.entity.TicketComentario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketComentarioRepository extends JpaRepository<TicketComentario, Long> {
    @EntityGraph(attributePaths = {"ticket"})
    List<TicketComentario> findByTicket_IdOrderByCreatedAtAsc(Long ticketId);
}
