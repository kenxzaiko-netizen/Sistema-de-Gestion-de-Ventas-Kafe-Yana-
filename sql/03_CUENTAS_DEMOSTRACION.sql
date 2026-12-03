-- Opcional: cuentas para presentar en una base nueva.
-- Conserva las contraseñas y roles de los correos que ya existan.
BEGIN;
INSERT INTO usuarios(nombre,correo,clave_hash,rol,activo) VALUES
('Ana López','ana@kafe.com','$2b$12$7CtPE6qYqrM2qa5ukMc.b.ApArcNeK6bhq5XfIXJc8JfR9wB/ZnIW','EMPLEADO',true),
('Carlos Pérez','carlos@kafe.com','$2b$12$DMRd6K7uZS.DVusRNqNTAeVP6dUMzn52qIw6KCs.9XFg.0FP4dbgy','EMPLEADO',true),
('María Rojas','maria@kafe.com','$2b$12$bz59dmJQ3FtWeNInL28zAeeMigSMFNYkMWmPtjrPkHN0FmJHOaGCK','EMPLEADO',true),
('Gerente demo','gerente@kafe.com','$2b$12$Wa0XWVJ8r/uHJ1v6R5AFpeJoygsf.sTw61KNu9KMq.5ee/rQZ7BtG','GERENTE',true)
ON CONFLICT(correo) DO NOTHING;
INSERT INTO empleados(nombre,cargo,salario_centavos,turno,hora_inicio,hora_fin,usuario_id)
SELECT d.nombre,d.cargo,250000,d.turno,d.inicio::time,d.fin::time,u.id
FROM (VALUES
('Ana López','Cajera','DIA','06:00','14:00','ana@kafe.com'),
('Carlos Pérez','Mesero','TARDE','14:00','22:00','carlos@kafe.com'),
('María Rojas','Cajera','NOCHE','22:00','06:00','maria@kafe.com')
) AS d(nombre,cargo,turno,inicio,fin,correo)
JOIN usuarios u ON u.correo=d.correo
WHERE NOT EXISTS(SELECT 1 FROM empleados e WHERE e.usuario_id=u.id OR LOWER(TRIM(e.nombre))=LOWER(TRIM(d.nombre)));
COMMIT;
