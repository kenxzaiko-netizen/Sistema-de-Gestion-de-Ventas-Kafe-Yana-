-- Selecciona y ejecuta cada consulta por separado con F5.
-- 1. Tablas del sistema.
SELECT table_name FROM information_schema.tables
WHERE table_schema='public' AND table_type='BASE TABLE' ORDER BY table_name;

-- 2. Cuentas registradas: no muestra contraseñas ni hashes.
SELECT id,nombre,correo,rol,activo FROM usuarios ORDER BY id;

-- 3. Catálogo y precios en bolivianos.
SELECT id,nombre,categoria,precio_centavos/100.0 AS precio_bs FROM productos ORDER BY categoria,nombre;

-- 4. Empleados, salarios, turnos y horarios.
SELECT e.id,e.nombre,e.cargo,e.salario_centavos/100.0 AS salario_bs,
 e.turno,e.hora_inicio,e.hora_fin,u.correo,u.rol
FROM empleados e LEFT JOIN usuarios u ON u.id=e.usuario_id ORDER BY e.nombre;

-- 5. Pedidos y sus estados. Un pendiente aún no es una venta cobrada.
SELECT id,cliente,modalidad,mesa,total_centavos/100.0 AS total_bs,estado,metodo_pago,estimado_minutos
FROM pedidos ORDER BY id DESC;

-- 6. Relación entre pedido y sus artículos.
SELECT p.id,p.cliente,p.modalidad,p.mesa,a.nombre,a.cantidad,a.precio_centavos/100.0 AS precio_bs
FROM pedidos p JOIN pedido_articulos a ON a.pedido_id=p.id ORDER BY p.id DESC,a.nombre;

-- 7. Compra registrada al confirmar el pago.
SELECT c.id,c.cliente,c.fecha,c.metodo_pago,c.total_centavos/100.0 AS total_bs,
 d.producto_nombre,d.cantidad,d.subtotal_centavos/100.0 AS subtotal_bs
FROM compras c JOIN detalle_compra d ON d.compra_id=c.id ORDER BY c.id DESC;

-- 8. Resumen de ingresos por día.
SELECT fecha::date AS dia,COUNT(*) AS compras,SUM(total_centavos)/100.0 AS ingresos_bs
FROM compras GROUP BY fecha::date ORDER BY dia DESC;

-- 9. Productos más vendidos por unidades.
SELECT producto_nombre,SUM(cantidad) AS unidades,SUM(subtotal_centavos)/100.0 AS ingresos_bs
FROM detalle_compra GROUP BY producto_nombre ORDER BY unidades DESC LIMIT 5;

-- 10. Calificación anónima: resultados agregados sin datos del consumidor.
SELECT e.nombre,COUNT(v.id) AS valoraciones,ROUND(AVG(v.puntuacion),1) AS promedio
FROM empleados e LEFT JOIN valoraciones_anonimas v ON v.empleado_id=e.id
GROUP BY e.id ORDER BY e.nombre;
