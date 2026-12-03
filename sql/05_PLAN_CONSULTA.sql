-- Revisar el plan real en tu PostgreSQL. No inventar tiempos ni mejoras.
EXPLAIN (ANALYZE, BUFFERS)
SELECT id,cliente,estado,total_centavos FROM pedidos
WHERE correo_cliente='cliente@ejemplo.com' ORDER BY id DESC LIMIT 50;

-- Cambia el correo de ejemplo por una cuenta real para estudiar sus pedidos.
-- Con pocos datos PostgreSQL puede preferir Seq Scan: no significa que exista un error.
SELECT indexname,indexdef FROM pg_indexes WHERE schemaname='public' ORDER BY tablename,indexname;
