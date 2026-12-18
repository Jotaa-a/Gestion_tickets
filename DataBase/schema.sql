DROP TABLE usuarios;
CREATE TABLE usuario (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(120) NOT NULL,
  email VARCHAR(160) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  rol_sistema ENUM('ADMIN', 'USUARIO') NOT NULL DEFAULT 'USUARIO',
  activo TINYINT(1) NOT NULL DEFAULT 1,
  version INT UNSIGNED NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_usuarios_email (email),
  KEY idx_usuarios_activo (activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE areas;
CREATE TABLE area (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(120) NOT NULL,
  codigo VARCHAR(32) NOT NULL,
  descripcion VARCHAR(255) NULL,
  activa TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_areas_nombre (nombre),
  UNIQUE KEY uk_areas_codigo (codigo),
  KEY idx_areas_activa (activa)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE area_miembro;
CREATE TABLE area_miembro (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  area_id BIGINT UNSIGNED NOT NULL,
  usuario_id BIGINT UNSIGNED NOT NULL,
  rol_area ENUM('ENCARGADO', 'MIEMBRO') NOT NULL DEFAULT 'MIEMBRO',
  activo TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_area_usuario (area_id, usuario_id),
  KEY idx_area_miembros_encargado (area_id, rol_area, activo),
  KEY idx_area_miembros_usuario (usuario_id, activo),
  CONSTRAINT fk_am_area FOREIGN KEY (area_id) REFERENCES area (id),
  CONSTRAINT fk_am_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE ticket;
CREATE TABLE ticket (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    codigo VARCHAR(32) NOT NULL,
    area_id BIGINT UNSIGNED NOT NULL,
    creado_por_id BIGINT UNSIGNED NOT NULL,
    solicitante_id BIGINT UNSIGNED NULL,
    asignado_a_id BIGINT UNSIGNED NULL,
    asignado_por_id BIGINT UNSIGNED NULL,

    titulo VARCHAR(180) NOT NULL,
    descripcion TEXT NOT NULL,
    prioridad ENUM('BAJA', 'MEDIA', 'ALTA', 'CRITICA') NOT NULL DEFAULT 'MEDIA',
    estado ENUM('PENDIENTE', 'ASIGNADO', 'EN_PROGRESO', 'RESUELTO', 'CERRADO', 'CANCELADO') NOT NULL DEFAULT 'PENDIENTE',

    fecha_programadA DATE NULL,
    hora_programada TIME NULL,
    duracion_minutos INT UNSIGNED NULL,
    instrucciones TEXT NULL,
    asignado_en DATETIME(3) NULL,
    iniciado_en DATETIME(3) null,
    resuelto_en DATETIME(3) NULL,

    version INT UNSIGNED NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT(3) ON UPDATE CURRENT_TIMESTAMP(3),

    UNIQUE KEY uk_tickets_codigo (codigo),
  -- Bandeja del encargado: tickets por área y estado
    KEY idx_tickets_area_estado_created (area_id, estado, created_at),
    -- Perfil del delegado: tareas asignadas a un miembro por estado y fecha
    KEY idx_tickets_asignado_estado_fecha (asignado_a_id, estado, fecha_programada),
    -- Consultas de quien creó o solicitó
    KEY idx_tickets_creador_created (creado_por_id, created_at),
    KEY idx_tickets_solicitante_created (solicitante_id, created_at),
    KEY idx_tickets_prioridad_estado (prioridad, estado),

    CONSTRAINT fk_tickets_area FOREIGN KEY (area_id) REFERENCES area (id),
    CONSTRAINT fk_tickets_creador FOREIGN KEY (creado_por_id) REFERENCES usuario (id),
    CONSTRAINT fk_tickets_solicitante FOREIGN KEY (solicitante_id) REFERENCES usuario (id),
    CONSTRAINT fk_tickets_asignado_a FOREIGN KEY (asignado_a_id) REFERENCES usuario (id),
    CONSTRAINT fk_tickets_asignado_por FOREIGN KEY (asignado_por_id) REFERENCES usuario (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ticket_adjunto (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  ticket_id BIGINT UNSIGNED NOT NULL,
  subido_por_id BIGINT UNSIGNED NOT NULL,
  nombre_original VARCHAR(255) NOT NULL,
  storage_key VARCHAR(512) NOT NULL,
  mime_type VARCHAR(120) NOT NULL,
  tamano_bytes BIGINT UNSIGNED NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY idx_adjuntos_ticket (ticket_id),
  CONSTRAINT fk_adjuntos_ticket FOREIGN KEY (ticket_id) REFERENCES ticket (id) ON DELETE CASCADE,
  CONSTRAINT fk_adjuntos_usuario FOREIGN KEY (subido_por_id) REFERENCES usuario (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ticket_comentario (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  ticket_id BIGINT UNSIGNED NOT NULL,
  autor_id BIGINT UNSIGNED NOT NULL,
  comentario TEXT NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY idx_comentarios_ticket_created (ticket_id, created_at),
  CONSTRAINT fk_comentarios_ticket FOREIGN KEY (ticket_id) REFERENCES ticket (id) ON DELETE CASCADE,
  CONSTRAINT fk_comentarios_autor FOREIGN KEY (autor_id) REFERENCES usuario (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notificacion (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  usuario_id BIGINT UNSIGNED NOT NULL,
  ticket_id BIGINT UNSIGNED NOT NULL,
  tipo ENUM('NUEVO_TICKET_AREA', 'TICKET_ASIGNADO', 'TICKET_REPROGRAMADO', 'CAMBIO_ESTADO') NOT NULL,
  mensaje VARCHAR(255) NOT NULL,
  leida TINYINT(1) NOT NULL DEFAULT 0,
  leida_en DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  -- Contador y bandeja de no leídas por usuario
  KEY idx_notif_usuario_leida_created (usuario_id, leida, created_at),
  CONSTRAINT fk_notif_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
  CONSTRAINT fk_notif_ticket FOREIGN KEY (ticket_id) REFERENCES ticket (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE registro_auditoria (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  usuario_id BIGINT UNSIGNED NULL,
  accion VARCHAR(64) NOT NULL,
  entidad VARCHAR(64) NOT NULL,
  entidad_id VARCHAR(64) NOT NULL,
  detalles JSON NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY idx_auditoria_entidad_created (entidad, entidad_id, created_at),
  KEY idx_auditoria_usuario_created (usuario_id, created_at),
  KEY idx_auditoria_created (created_at),
  CONSTRAINT fk_auditoria_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;