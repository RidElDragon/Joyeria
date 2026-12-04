-- Script Oracle para Caso 14: Joyería
-- Crea usuario/esquema (opcional) y tabla para persistir Anillo y Collar en una sola tabla.

-- EJECUTAR COMO DBA (por ejemplo SYSTEM) SI DESEA CREAR USUARIO:
-- Ajuste la ruta del datafile según su instalación/Docker.
-- CREATE USER joyeria IDENTIFIED BY joyeria;
-- GRANT CONNECT, RESOURCE TO joyeria;
-- ALTER USER joyeria QUOTA UNLIMITED ON USERS;

-- Conectado como usuario joyeria (o el esquema que use la app):
BEGIN
    EXECUTE IMMEDIATE 'DROP TABLE joya PURGE';
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE != -942 THEN
            RAISE;
        END IF;
END;
/

CREATE TABLE joya (
    id NUMBER(19) PRIMARY KEY,
    tipo_joya VARCHAR2(20) NOT NULL,
    tiene_certificado NUMBER(1) NOT NULL,
    descripcion VARCHAR2(120) NOT NULL,
    anio_elaboracion NUMBER(4) NOT NULL,
    peso_gramos NUMBER(10,2) NOT NULL,
    es_de_compromiso NUMBER(1),
    material VARCHAR2(20),
    tiene_dije NUMBER(1),
    largo VARCHAR2(20),
    CONSTRAINT ck_joya_tipo CHECK (tipo_joya IN ('Anillo', 'Collar')),
    CONSTRAINT ck_joya_certificado CHECK (tiene_certificado IN (0, 1)),
    CONSTRAINT ck_joya_peso CHECK (peso_gramos > 0),
    CONSTRAINT ck_joya_anio CHECK (anio_elaboracion BETWEEN 1900 AND 2100),
    CONSTRAINT ck_joya_compromiso CHECK (es_de_compromiso IN (0, 1)),
    CONSTRAINT ck_joya_material CHECK (material IN ('Oro', 'Plata', 'Platino')),
    CONSTRAINT ck_joya_dije CHECK (tiene_dije IN (0, 1)),
    CONSTRAINT ck_joya_largo CHECK (largo IN ('Corto', 'Medio', 'Largo')),
    CONSTRAINT ck_joya_subtipo CHECK (
        (tipo_joya = 'Anillo' AND es_de_compromiso IS NOT NULL AND material IS NOT NULL AND tiene_dije IS NULL AND largo IS NULL)
        OR
        (tipo_joya = 'Collar' AND tiene_dije IS NOT NULL AND largo IS NOT NULL AND es_de_compromiso IS NULL AND material IS NULL)
    )
);

-- Datos de ejemplo (opcional)
INSERT INTO joya (id, tipo_joya, tiene_certificado, descripcion, anio_elaboracion, peso_gramos, es_de_compromiso, material, tiene_dije, largo)
VALUES (1, 'Anillo', 1, 'Anillo de oro con diseño clásico', 2022, 8.50, 1, 'Oro', NULL, NULL);

INSERT INTO joya (id, tipo_joya, tiene_certificado, descripcion, anio_elaboracion, peso_gramos, es_de_compromiso, material, tiene_dije, largo)
VALUES (2, 'Collar', 0, 'Collar de plata con dije', 2021, 15.20, NULL, NULL, 1, 'Medio');

COMMIT;
