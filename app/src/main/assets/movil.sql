ALTER TABLE clientes ADD COLUMN contacto TEXT;
ALTER TABLE clientes ADD COLUMN comercial INTEGER REFERENCES usuarios(id);
ALTER TABLE clientes ADD COLUMN visible INTEGER DEFAULT 1;
ALTER TABLE ventas ADD COLUMN nota TEXT;
ALTER TABLE productos ADD COLUMN imagen TEXT;
INSERT INTO productos(sku,nombre,precio_venta,imagen) VALUES
 ('BIC-001','Bicicleta de Montaña DecaSport Pro',59999,'bici'),
 ('ZAP-001','Zapatillas Deportivas DecaSport',7999,'images__1_');