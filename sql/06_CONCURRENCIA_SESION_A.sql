-- Abre DOS Query Tool sobre la MISMA base kafe_yana.
-- Sesión A: ejecuta estas dos sentencias y deja la transacción abierta.
-- Requiere que exista al menos un pedido.
BEGIN;
SELECT id,estado FROM pedidos ORDER BY id LIMIT 1 FOR UPDATE;
-- Ahora ejecuta la sesión B. Regresa aquí y ejecuta SOLO:
-- ROLLBACK;
-- Esta demostración no cambia pedidos ni ventas.
