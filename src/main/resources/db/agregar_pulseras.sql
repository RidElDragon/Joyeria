-- Ejecutar una vez sobre el esquema original, con la aplicación cerrada.
WHENEVER SQLERROR EXIT SQL.SQLCODE
ALTER TABLE joya ADD (
    tipo_cierre VARCHAR2(40 CHAR),
    ajustable NUMBER(1),
    cantidad_eslabones NUMBER(4),
    longitud_cm NUMBER
);

-- Instalar las nuevas reglas antes de retirar las originales.
ALTER TABLE joya ADD CONSTRAINT ck_joya_subtipo_v2 CHECK (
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
);
ALTER TABLE joya DROP CONSTRAINT ck_joya_subtipo;
ALTER TABLE joya DROP CONSTRAINT ck_joya_tipo;
