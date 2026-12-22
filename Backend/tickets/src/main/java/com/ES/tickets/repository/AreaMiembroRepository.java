package com.ES.tickets.repository;

import com.ES.tickets.entity.AreaMiembro;
import com.ES.tickets.entity.enums.RolArea;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AreaMiembroRepository extends JpaRepository<AreaMiembro, Long> {
    boolean existsByArea_IdAndUsuario_IdAndActivoTrue(Long areaId, Long usuarioId);

    @EntityGraph(attributePaths = {"area", "usuario"})
    Optional<AreaMiembro> findByArea_IdAndUsuario_IdAndActivoTrue(Long area, Long usuarioId);

    @EntityGraph(attributePaths = {"area", "usuario"})
    Optional<AreaMiembro> findByArea_IdAndUsuario_IdAndRolAreaInAndActivoTrue(Long areaId, Long usuarioId, Collection<RolArea> roles);

    @EntityGraph(attributePaths = {"area", "usuario"})
    List<AreaMiembro> findByUsuario_IdAndActivoTrue(Long usuarioId);

    @EntityGraph(attributePaths = {"area", "usuario"})
    List<AreaMiembro> findByArea_IdAndRolAreaAndActivoTrue(Long areaId, RolArea rolArea);

    boolean existsByUsuario_IdAndArea_IdAndRolAreaAndActivoTrue(Long usuarioId, Long areaId, RolArea rolArea);

    Long countByArea_IdAndRolAreaAndActivoTrue(Long areaId, RolArea rolArea);

    List<AreaMiembro> id(Long id);
}
