-- Instalación inicial en un esquema vacío. Mantén los tres archivos juntos.
WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK
@@crear_joya.sql
@@ejemplos_joya.sql
COMMIT;
