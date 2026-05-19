-- =============================================================
--  PROFECO - Sistema de Quejas  |  Entrega Final
--  schema.sql  -  PostgreSQL 15
-- =============================================================

CREATE TABLE IF NOT EXISTS ciudadanos (
    id         BIGSERIAL    PRIMARY KEY,
    nombre     VARCHAR(120) NOT NULL,
    email      VARCHAR(100) NOT NULL,
    telefono   VARCHAR(20),
    fecha_alta TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS quejas (
    id                  BIGSERIAL     PRIMARY KEY,
    ciudadano_id        BIGINT        NOT NULL REFERENCES ciudadanos(id),
    descripcion         VARCHAR(2000) NOT NULL,
    empresa             VARCHAR(200),
    estado              VARCHAR(30)   NOT NULL DEFAULT 'REGISTRADA',
    fecha_registro      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMP     DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS evidencias (
    id             BIGSERIAL    PRIMARY KEY,
    queja_id       BIGINT       NOT NULL REFERENCES quejas(id),
    nombre_archivo VARCHAR(255) NOT NULL,
    ruta_archivo   VARCHAR(500) NOT NULL,
    tipo_mime      VARCHAR(100),
    fecha_subida   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS historial_estados (
    id              BIGSERIAL   PRIMARY KEY,
    queja_id        BIGINT      NOT NULL REFERENCES quejas(id),
    estado_anterior VARCHAR(30),
    estado_nuevo    VARCHAR(30) NOT NULL,
    comentario      VARCHAR(500),
    fecha_cambio    TIMESTAMP   DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS usuarios (
    id           BIGSERIAL    PRIMARY KEY,
    usuario      VARCHAR(60)  NOT NULL UNIQUE,
    password     VARCHAR(100) NOT NULL,
    rol          VARCHAR(20)  NOT NULL,
    ciudadano_id BIGINT       REFERENCES ciudadanos(id),
    fecha_alta   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

-- Datos de prueba: ciudadanos
INSERT INTO ciudadanos (id, nombre, email, telefono)
    SELECT 1, 'Juan Perez Lopez', 'juan.perez@ejemplo.com', '5551234567'
    WHERE NOT EXISTS (SELECT 1 FROM ciudadanos WHERE id = 1);

INSERT INTO ciudadanos (id, nombre, email, telefono)
    SELECT 2, 'Maria Garcia Ruiz', 'maria.garcia@ejemplo.com', '5559876543'
    WHERE NOT EXISTS (SELECT 1 FROM ciudadanos WHERE id = 2);

-- Datos de prueba: usuarios
-- NOTA: Las contrasenas estan hasheadas con BCrypt (cost=12).
-- Contrasenas en texto plano: juan/maria=1234, funcionario=profeco2024, admin=admin123
INSERT INTO usuarios (usuario, password, rol, ciudadano_id)
    SELECT 'juan', '$2a$12$yIz6mOapsuGW0HPuFlcJkeyQTuWCfqcOPvcVekg5FzAYewLolgfhC', 'CIUDADANO', 1
    WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE usuario = 'juan');

INSERT INTO usuarios (usuario, password, rol, ciudadano_id)
    SELECT 'maria', '$2a$12$yIz6mOapsuGW0HPuFlcJkeyQTuWCfqcOPvcVekg5FzAYewLolgfhC', 'CIUDADANO', 2
    WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE usuario = 'maria');

INSERT INTO usuarios (usuario, password, rol, ciudadano_id)
    SELECT 'funcionario', '$2a$12$ETObY.RL7c86mMIoyCn/1uDXuC1RfMwxG/zvAye/uWgoZsmeq7dhi', 'FUNCIONARIO', NULL
    WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE usuario = 'funcionario');

INSERT INTO usuarios (usuario, password, rol, ciudadano_id)
    SELECT 'admin', '$2a$12$0Rsp0N5BR/0eq4eGeiuOyeNeZ5seGwDbggNuwBlTZpm9rrWFyPWUK', 'FUNCIONARIO', NULL
    WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE usuario = 'admin');
