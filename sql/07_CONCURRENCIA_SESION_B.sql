-- Ejecutar mientras la sesión A conserva el bloqueo del primer pedido.
BEGIN;
SET LOCAL lock_timeout='3s';
SELECT id,estado FROM pedidos ORDER BY id LIMIT 1 FOR UPDATE;
-- Debe esperar y fallar por lock_timeout si A mantiene el bloqueo.
-- Después del error, ejecuta SOLO esta sentencia para cerrar B:
-- ROLLBACK;
-- Cierra también A con ROLLBACK.
-- Si no hay pedidos, primero crea uno desde la aplicación.
