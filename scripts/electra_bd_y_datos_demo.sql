-- Electra: creación de las 4 bases de datos y carga de datos de demostración.
-- Uso (MySQL de Laragon):  mysql -uroot < scripts/electra_bd_y_datos_demo.sql
-- Se puede ejecutar más de una vez: no duplica datos (INSERT IGNORE con ids fijos).
-- Los microservicios también crean las bases y tablas solos al arrancar (createDatabaseIfNotExist + ddl-auto).
--
-- Cuentas demo (una por rol):
--   tec@demo.cl   / 123456        Técnico
--   sup@demo.cl   / 123456        Supervisor
--   admin@demo.cl / Admin#2026    Administrador
--   aud@demo.cl   / Auditor#2026  Auditor / Cliente

SET NAMES utf8mb4;

-- ============ usuarios-service ============
CREATE DATABASE IF NOT EXISTS electra_usuarios CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE electra_usuarios;
CREATE TABLE IF NOT EXISTS usuarios (
  id bigint NOT NULL AUTO_INCREMENT,
  avatar_color varchar(20) DEFAULT NULL,
  avatar_fondo varchar(20) DEFAULT NULL,
  avatar_foto varchar(500) DEFAULT NULL,
  creada_en bigint NOT NULL,
  hash_contrasena varchar(255) NOT NULL,
  nombre varchar(100) NOT NULL,
  rol varchar(20) NOT NULL,
  usuario varchar(100) NOT NULL,
  hash_respuesta varchar(255) DEFAULT NULL,
  pregunta_seguridad varchar(150) DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_usuarios_usuario (usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT IGNORE INTO usuarios (usuario, nombre, rol, hash_contrasena, avatar_color, avatar_fondo, creada_en) VALUES
  ('tec@demo.cl', 'Tecnico Demo', 'TECNICO', '$2a$10$ZHJhLoVhzTASw1QT3InHv.9LhHsQkrhpWoD/HBVFJb0bl4cLPzvYa', NULL, NULL, 1795278160925),
  ('sup@demo.cl', 'Supervisor Demo', 'SUPERVISOR', '$2a$10$pcXbhXoXT1OtgCP674g24.YFnlGXf2mpgB8L9RH6K2BRRUEG3BEMC', NULL, NULL, 1795278161099),
  ('admin@demo.cl', 'Administrador Electra', 'ADMINISTRADOR', '$2a$10$S/GrTsPOY5VmPqDw6sRfj.FrDQCVX8Vb6Lw7QcI0hyuSuK3dS0weK', 'azul', 'blanco', 1796506944767),
  ('aud@demo.cl', 'Auditor Demo', 'AUDITOR', '$2a$10$7Kj0l7GyGXDwSWY34GOgm.Ye/KfgWakxvj/nmGfDqYXKW3P0psPcG', NULL, NULL, 1796572449613);

-- ============ pruebas-service ============
CREATE DATABASE IF NOT EXISTS electra_pruebas CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE electra_pruebas;
CREATE TABLE IF NOT EXISTS pruebas (
  id bigint NOT NULL AUTO_INCREMENT,
  creado_en bigint NOT NULL,
  creado_por varchar(100) NOT NULL,
  equipo varchar(20) NOT NULL,
  fecha varchar(10) NOT NULL,
  foto_url varchar(500) DEFAULT NULL,
  hora varchar(5) NOT NULL,
  latitud double DEFAULT NULL,
  longitud double DEFAULT NULL,
  medicion varchar(20) NOT NULL,
  observaciones varchar(1000) NOT NULL,
  resultado varchar(20) NOT NULL,
  tipo_prueba varchar(80) NOT NULL,
  unidad varchar(10) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_pruebas_equipo (equipo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT IGNORE INTO pruebas (id, equipo, tipo_prueba, fecha, hora, medicion, unidad, resultado, observaciones, latitud, longitud, creado_por, creado_en) VALUES
  (1,  'TR-001', 'Resistencia de aislamiento',     '03/11/2026', '09:40', '1850', 'MΩ', 'Aprobado',  'Medición inicial de la mantención anual.',                         -33.3612, -70.7381, 'tec@demo.cl',   UNIX_TIMESTAMP('2026-11-03 09:40:00') * 1000),
  (2,  'TR-001', 'Resistencia de aislamiento',     '17/11/2026', '10:15', '1620', 'MΩ', 'Aprobado',  'Leve baja respecto a la medición anterior; dentro de rango.',      -33.3612, -70.7381, 'tec@demo.cl',   UNIX_TIMESTAMP('2026-11-17 10:15:00') * 1000),
  (3,  'TR-001', 'Relación de transformación',     '17/11/2026', '10:50', '25.02', 'V', 'Aprobado',  'Relación dentro de la tolerancia del 0,5 %.',                      -33.3612, -70.7381, 'tec@demo.cl',   UNIX_TIMESTAMP('2026-11-17 10:50:00') * 1000),
  (4,  'TR-002', 'Resistencia de aislamiento',     '20/11/2026', '15:05', '320',  'MΩ', 'Rechazado', 'Valor bajo el mínimo esperado. Humedad alta en la sala; se recomienda secado y repetir la prueba.', -33.4211, -70.6034, 'tec@demo.cl', UNIX_TIMESTAMP('2026-11-20 15:05:00') * 1000),
  (5,  'RL-004', 'Prueba de continuidad',          '24/11/2026', '11:20', '0.4',  'Ω',  'Aprobado',  'Continuidad correcta en los circuitos de disparo.',                -33.3612, -70.7381, 'tec@demo.cl',   UNIX_TIMESTAMP('2026-11-24 11:20:00') * 1000),
  (6,  'CE-008', 'Resistencia de puesta a tierra', '27/11/2026', '16:30', '4.8',  'Ω',  'Aprobado',  'Malla de tierra bajo el límite de 5 Ω.',                           -33.4489, -70.6693, 'admin@demo.cl', UNIX_TIMESTAMP('2026-11-27 16:30:00') * 1000),
  (7,  'CB-012', 'Resistencia de aislamiento',     '01/12/2026', '12:10', '2400', 'MΩ', 'Aprobado',  'Cable alimentador en buen estado.',                                -33.4211, -70.6034, 'tec@demo.cl',   UNIX_TIMESTAMP('2026-12-01 12:10:00') * 1000),
  (8,  'TR-001', 'Resistencia de aislamiento',     '04/12/2026', '09:55', '1590', 'MΩ', 'Aprobado',  'Tendencia estable respecto a la prueba anterior.',                 -33.3612, -70.7381, 'tec@demo.cl',   UNIX_TIMESTAMP('2026-12-04 09:55:00') * 1000);

-- ============ protocolos-service ============
CREATE DATABASE IF NOT EXISTS electra_protocolos CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE electra_protocolos;
CREATE TABLE IF NOT EXISTS protocolos (
  id bigint NOT NULL AUTO_INCREMENT,
  creado_en bigint NOT NULL,
  creado_por varchar(100) NOT NULL,
  equipo varchar(20) NOT NULL,
  estado varchar(30) NOT NULL,
  fecha varchar(10) NOT NULL,
  formalizado_en bigint DEFAULT NULL,
  formalizado_por varchar(100) DEFAULT NULL,
  numero varchar(10) DEFAULT NULL,
  observaciones varchar(1000) NOT NULL,
  responsable varchar(100) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_protocolos_numero (numero)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- El número es "#" + id con 6 dígitos, igual que lo asigna protocolos-service.
INSERT IGNORE INTO protocolos (id, numero, equipo, fecha, estado, responsable, observaciones, creado_por, creado_en, formalizado_por, formalizado_en) VALUES
  (1, '#000001', 'TR-001', '17/11/2026', 'Formalizado',           'Tecnico Demo',          'Mantención anual del transformador TR-001. Pruebas aprobadas.', 'tec@demo.cl',   UNIX_TIMESTAMP('2026-11-17 11:30:00') * 1000, 'sup@demo.cl', UNIX_TIMESTAMP('2026-11-18 09:00:00') * 1000),
  (2, '#000002', 'TR-002', '20/11/2026', 'Registrado en terreno', 'Tecnico Demo',          'Pendiente repetir resistencia de aislamiento tras el secado.',  'tec@demo.cl',   UNIX_TIMESTAMP('2026-11-20 15:30:00') * 1000, NULL, NULL),
  (3, '#000003', 'RL-004', '24/11/2026', 'Registrado en terreno', 'Tecnico Demo',          'Pruebas de continuidad del relé de protección.',                 'tec@demo.cl',   UNIX_TIMESTAMP('2026-11-24 11:45:00') * 1000, NULL, NULL),
  (4, '#000004', 'CE-008', '27/11/2026', 'Formalizado',           'Administrador Electra', 'Puesta a tierra de la celda CE-008 conforme.',                   'admin@demo.cl', UNIX_TIMESTAMP('2026-11-27 17:00:00') * 1000, 'admin@demo.cl', UNIX_TIMESTAMP('2026-11-28 10:00:00') * 1000);

-- ============ archivos-service ============
-- Las fotos se suben desde la app; la tabla parte vacía.
CREATE DATABASE IF NOT EXISTS electra_archivos CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE electra_archivos;
CREATE TABLE IF NOT EXISTS archivos (
  id varchar(36) NOT NULL,
  categoria enum('EVIDENCIA','PERFIL') NOT NULL,
  nombre_en_disco varchar(50) NOT NULL,
  nombre_original varchar(255) NOT NULL,
  subido_en bigint NOT NULL,
  subido_por varchar(100) NOT NULL,
  tamano bigint NOT NULL,
  tipo_contenido varchar(20) NOT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
