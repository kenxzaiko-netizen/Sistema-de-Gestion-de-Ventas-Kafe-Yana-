-- Catálogo de 17 productos de referencia. Conserva productos ya existentes.
INSERT INTO productos(id,nombre,precio_centavos,categoria,descripcion) VALUES
(1,'Café expreso',2500,'Cafés','Preparado con cariño en Kafe Yana'),
(2,'Café americano',2000,'Cafés','Preparado con cariño en Kafe Yana'),
(3,'Desayuno americano',5500,'Desayunos completos','Preparado con cariño en Kafe Yana'),
(4,'Desayuno boliviano',4000,'Desayunos completos','Preparado con cariño en Kafe Yana'),
(5,'Brownie de chocolate',2200,'Postres','Preparado con cariño en Kafe Yana'),
(6,'Café capuchino',2500,'Cafés','Preparado con cariño en Kafe Yana'),
(7,'Café latte',2800,'Cafés','Preparado con cariño en Kafe Yana'),
(8,'Chocolate caliente',2200,'Bebidas','Preparado con cariño en Kafe Yana'),
(9,'Croissant de jamón y queso',2800,'Salados','Preparado con cariño en Kafe Yana'),
(10,'Desayuno continental',4800,'Desayunos completos','Preparado con cariño en Kafe Yana'),
(11,'Desayuno saludable',5200,'Desayunos completos','Preparado con cariño en Kafe Yana'),
(12,'Jugo de naranja',2000,'Bebidas','Preparado con cariño en Kafe Yana'),
(13,'Limonada natural',1800,'Bebidas','Preparado con cariño en Kafe Yana'),
(14,'Porción de cheesecake',2800,'Postres','Preparado con cariño en Kafe Yana'),
(15,'Sándwich de pollo',3000,'Salados','Preparado con cariño en Kafe Yana'),
(16,'Torta de chocolate',2500,'Postres','Preparado con cariño en Kafe Yana'),
(17,'Tostadas con palta',2500,'Salados','Preparado con cariño en Kafe Yana')
ON CONFLICT(id) DO NOTHING;
