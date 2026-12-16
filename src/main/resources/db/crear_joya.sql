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
    tipo_cierre VARCHAR2(40 CHAR),
    ajustable NUMBER(1),
    cantidad_eslabones NUMBER(4),
    longitud_cm NUMBER,
    CONSTRAINT ck_joya_certificado CHECK (tiene_certificado IN (0, 1)),
    CONSTRAINT ck_joya_peso CHECK (peso_gramos > 0),
    CONSTRAINT ck_joya_anio CHECK (anio_elaboracion BETWEEN 1900 AND 2100),
    CONSTRAINT ck_joya_compromiso CHECK (es_de_compromiso IN (0, 1)),
    CONSTRAINT ck_joya_material CHECK (material IN ('Oro', 'Plata', 'Platino')),
    CONSTRAINT ck_joya_dije CHECK (tiene_dije IN (0, 1)),
    CONSTRAINT ck_joya_largo CHECK (largo IN ('Corto', 'Medio', 'Largo')),
    CONSTRAINT ck_joya_subtipo_v2 CHECK (
        (tipo_joya IN ('Anillo', 'Collar') AND tipo_cierre IS NULL AND ajustable IS NULL
            AND cantidad_eslabones IS NULL AND longitud_cm IS NULL AND (
                (tipo_joya = 'Anillo' AND es_de_compromiso IS NOT NULL AND material IS NOT NULL
                    AND tiene_dije IS NULL AND largo IS NULL)
                OR (tipo_joya = 'Collar' AND tiene_dije IS NOT NULL AND largo IS NOT NULL
                    AND es_de_compromiso IS NULL AND material IS NULL)))
        OR (tipo_joya = 'Pulsera' AND es_de_compromiso IS NULL AND material IS NULL
            AND tiene_dije IS NULL AND largo IS NULL AND TRIM(tipo_cierre) IS NOT NULL
            AND ajustable IS NOT NULL AND ajustable IN (0, 1)
            AND cantidad_eslabones IS NOT NULL AND cantidad_eslabones BETWEEN 1 AND 9999
            AND longitud_cm IS NOT NULL AND longitud_cm > 0 AND longitud_cm <= 100)
    )
) SEGMENT CREATION IMMEDIATE;
