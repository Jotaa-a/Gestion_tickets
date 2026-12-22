package com.ES.tickets.repository;

import com.ES.tickets.entity.Area;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AreaRepository extends JpaRepository <Area, Long> {
    Optional<Area> findByCodigo (String codigo);

    @EntityGraph(attributePaths = {"area"})
    Optional<Area> findByNombre (String nombre);

    @EntityGraph(attributePaths = {"area"})
    List<Area> findByActivaTrue ();

    boolean existsByCodigo (String codigo);
    boolean existsByNombre (String nombre);
}
