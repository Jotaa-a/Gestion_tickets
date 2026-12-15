package com.ES.tickets.repository;

import com.ES.tickets.entity.AreaMiembro;
import com.ES.tickets.entity.enums.RolArea;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AreaMiembroRepository extends JpaRepository<AreaMiembro, Long> {
    boolean existsByArea_IdAndUsuario_IdAndActivoTrue(Long areaId, Long usuarioId);
    Optional<AreaMiembro> findByArea_IdAndUsuario_IdAndActivoTrue(Long area, Long usuario );
    Optional<AreaMiembro> findByArea_IdAndUsuario_IdAndRolAreaAndActivoTrue(Long areaId, Long usuarioId, RolArea rol);
    List<AreaMiembro> findByArea_IdAndRolAreaAndActivoTrue(Long areaId, RolArea rolArea);
    boolean existsByUsuario_IdAndArea_IdAndRolAreaAndActivoTrue(Long usuarioId, Long areaId, RolArea rolArea);
}
