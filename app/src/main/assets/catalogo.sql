-- Catálogo de la delegación: tipo de artículo, existencias de inicio de semana y más productos.
-- imagen = nombre del fichero en res/drawable (sin extensión). Si no existe se muestra el logo.
ALTER TABLE productos ADD COLUMN tipo TEXT;
UPDATE productos SET tipo='Ciclismo', stock_actual=12 WHERE sku='BIC-001';
UPDATE productos SET tipo='Running', stock_actual=40 WHERE sku='ZAP-001';
INSERT INTO productos(sku,nombre,precio_venta,stock_actual,tipo,imagen,descripcion) VALUES
 ('CIC-002','Casco de ciclismo DecaSport',4999,25,'Ciclismo','casco','Casco ligero y ventilado con ajuste trasero, para carretera y montaña.'),
 ('CIC-003','Bidón deportivo 750 ml',699,80,'Ciclismo','bidon','Bidón sin BPA con tapón antigoteo, compatible con cualquier portabidón.'),
 ('RUN-002','Camiseta técnica de running',1999,60,'Running','camiseta','Camiseta transpirable de secado rápido para entrenar en cualquier época.'),
 ('RUN-003','Mallas de running',2999,35,'Running','mallas','Mallas elásticas con bolsillo trasero y detalles reflectantes.'),
 ('FUT-001','Balón de fútbol talla 5',2499,50,'Fútbol','balon','Balón cosido a máquina, apto para césped natural y artificial.'),
 ('FUT-002','Botas de fútbol',6499,20,'Fútbol','botas','Botas con tacos moldeados para terreno firme y gran agarre.'),
 ('FIT-001','Mancuernas 2 x 5 kg',3499,15,'Fitness','mancuernas','Pareja de mancuernas recubiertas de neopreno, ideales para casa.'),
 ('FIT-002','Esterilla de yoga',1799,30,'Fitness','esterilla','Esterilla antideslizante de 6 mm, ligera y fácil de enrollar.');
