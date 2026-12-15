-- DecaSport ERP para SQLite
-- Los importes se expresan en centimos enteros y las fechas como texto ISO.
-- Ejecutar sobre una base vacia. Activar foreign_keys en cada conexion.
PRAGMA foreign_keys = ON;
BEGIN;

CREATE TABLE roles (
    id      INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre  TEXT NOT NULL,
    CONSTRAINT uq_rol_nombre UNIQUE (nombre)
);

CREATE TABLE usuarios (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    username       TEXT  NOT NULL,
    password_hash  TEXT NOT NULL,
    rol_id         INTEGER          NOT NULL,
    activo         INTEGER   NOT NULL DEFAULT 1,
    cliente_id     INTEGER REFERENCES clientes (id),
    CONSTRAINT uq_usuario_username UNIQUE (username),
    CONSTRAINT fk_usuario_rol FOREIGN KEY (rol_id)
        REFERENCES roles (id) ON UPDATE CASCADE,
    CHECK (activo IN (0, 1))
);

CREATE TABLE clientes (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    razon_social  TEXT NOT NULL,
    nif           TEXT  NOT NULL,
    email         TEXT,
    telefono      TEXT,
    direccion     TEXT,
    CONSTRAINT uq_cliente_nif UNIQUE (nif)
);

CREATE TABLE proveedores (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    razon_social  TEXT NOT NULL,
    nif           TEXT  NOT NULL,
    email         TEXT,
    telefono      TEXT,
    direccion     TEXT,
    CONSTRAINT uq_proveedor_nif UNIQUE (nif)
);

CREATE TABLE productos (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    sku           TEXT   NOT NULL,
    nombre        TEXT  NOT NULL,
    precio_venta INTEGER NOT NULL DEFAULT 0 CHECK (typeof(precio_venta) = 'integer'),
    precio_coste INTEGER NOT NULL DEFAULT 0 CHECK (typeof(precio_coste) = 'integer'),
    stock_actual  INTEGER           NOT NULL DEFAULT 0,
    stock_minimo  INTEGER           NOT NULL DEFAULT 0,
    proveedor_id  INTEGER           NULL,
    CONSTRAINT uq_producto_sku UNIQUE (sku),
    CONSTRAINT ck_producto_precio_venta CHECK (precio_venta >= 0),
    CONSTRAINT ck_producto_precio_coste CHECK (precio_coste >= 0),
    CONSTRAINT ck_producto_stock_actual CHECK (stock_actual >= 0),
    CONSTRAINT ck_producto_stock_minimo CHECK (stock_minimo >= 0),
    CONSTRAINT fk_producto_proveedor FOREIGN KEY (proveedor_id)
        REFERENCES proveedores (id) ON DELETE SET NULL
);

CREATE TABLE ventas (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    cliente_id      INTEGER           NOT NULL,
    usuario_id      INTEGER           NOT NULL,
    fecha           TEXT      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado TEXT NOT NULL DEFAULT 'BORRADOR' CHECK (estado IN ('BORRADOR','CONFIRMADA','ENTREGADA','ANULADA')),
    base_imponible INTEGER NOT NULL DEFAULT 0 CHECK (typeof(base_imponible) = 'integer'),
    total INTEGER NOT NULL DEFAULT 0 CHECK (typeof(total) = 'integer'),
    CONSTRAINT fk_venta_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id),
    CONSTRAINT fk_venta_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);

CREATE TABLE lineas_venta (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    venta_id         INTEGER           NOT NULL,
    producto_id      INTEGER           NOT NULL,
    cantidad         INTEGER           NOT NULL,
    precio_unitario INTEGER NOT NULL CHECK (typeof(precio_unitario) = 'integer'),
    subtotal INTEGER NOT NULL CHECK (typeof(subtotal) = 'integer'),
    CONSTRAINT ck_linea_venta_cantidad CHECK (cantidad > 0),
    CONSTRAINT fk_linea_venta_venta FOREIGN KEY (venta_id)
        REFERENCES ventas (id) ON DELETE CASCADE,
    CONSTRAINT fk_linea_venta_producto FOREIGN KEY (producto_id)
        REFERENCES productos (id)
);

CREATE TABLE compras (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id      INTEGER           NOT NULL,
    fecha           TEXT      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado TEXT NOT NULL DEFAULT 'BORRADOR' CHECK (estado IN ('BORRADOR','CONFIRMADA','RECIBIDA','ANULADA')),
    base_imponible INTEGER NOT NULL DEFAULT 0 CHECK (typeof(base_imponible) = 'integer'),
    total INTEGER NOT NULL DEFAULT 0 CHECK (typeof(total) = 'integer'),
    CONSTRAINT fk_compra_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);

CREATE TABLE lineas_compra (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    compra_id     INTEGER           NOT NULL,
    producto_id   INTEGER           NOT NULL,
    cantidad      INTEGER           NOT NULL,
    precio_coste INTEGER NOT NULL CHECK (typeof(precio_coste) = 'integer'),
    subtotal INTEGER NOT NULL CHECK (typeof(subtotal) = 'integer'),
    CONSTRAINT ck_linea_compra_cantidad CHECK (cantidad > 0),
    CONSTRAINT fk_linea_compra_compra FOREIGN KEY (compra_id)
        REFERENCES compras (id) ON DELETE CASCADE,
    CONSTRAINT fk_linea_compra_producto FOREIGN KEY (producto_id)
        REFERENCES productos (id)
);

CREATE TABLE componentes_producto (
    producto_id    INTEGER NOT NULL,
    componente_id  INTEGER NOT NULL,
    cantidad       INTEGER NOT NULL,
    PRIMARY KEY (producto_id, componente_id),
    CONSTRAINT ck_componente_cantidad CHECK (cantidad > 0),
    CONSTRAINT fk_componente_producto FOREIGN KEY (producto_id)
        REFERENCES productos (id) ON DELETE CASCADE,
    CONSTRAINT fk_componente_componente FOREIGN KEY (componente_id)
        REFERENCES productos (id),
    CHECK (producto_id <> componente_id)
);

CREATE TABLE ordenes_fabricacion (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    producto_id   INTEGER      NOT NULL,
    usuario_id    INTEGER      NOT NULL,
    cantidad      INTEGER      NOT NULL,
    estado TEXT NOT NULL DEFAULT 'BORRADOR' CHECK (estado IN ('BORRADOR','CONFIRMADA','EN_CURSO','TERMINADA','ANULADA')),
    fecha_inicio  TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_fin     TEXT NULL,
    CONSTRAINT ck_orden_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_orden_fechas CHECK (fecha_fin IS NULL OR fecha_fin >= fecha_inicio),
    CONSTRAINT fk_orden_producto FOREIGN KEY (producto_id) REFERENCES productos (id),
    CONSTRAINT fk_orden_usuario  FOREIGN KEY (usuario_id)  REFERENCES usuarios (id)
);

CREATE TABLE inventario (
    id                    INTEGER PRIMARY KEY AUTOINCREMENT,
    producto_id           INTEGER      NOT NULL,
    tipo TEXT NOT NULL CHECK (tipo IN ('ENTRADA','SALIDA','AJUSTE')),
    cantidad              INTEGER      NOT NULL,
    fecha                 TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    venta_id              INTEGER      NULL,
    compra_id             INTEGER      NULL,
    orden_fabricacion_id  INTEGER      NULL,

    CONSTRAINT ck_inventario_origen CHECK (
        (venta_id IS NOT NULL) + (compra_id IS NOT NULL)
        + (orden_fabricacion_id IS NOT NULL) <= 1
    ),
    CONSTRAINT fk_inventario_producto FOREIGN KEY (producto_id)
        REFERENCES productos (id),
    CONSTRAINT fk_inventario_venta FOREIGN KEY (venta_id)
        REFERENCES ventas (id),
    CONSTRAINT fk_inventario_compra FOREIGN KEY (compra_id)
        REFERENCES compras (id),
    CONSTRAINT fk_inventario_orden FOREIGN KEY (orden_fabricacion_id)
        REFERENCES ordenes_fabricacion (id)
);

CREATE TABLE documentos_fiscales (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    tipo TEXT NOT NULL CHECK (tipo IN ('ALBARAN','FACTURA')),
    numero          TEXT   NOT NULL,
    fecha           TEXT      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    venta_id        INTEGER           NULL,
    compra_id       INTEGER           NULL,
    albaran_id      INTEGER           NULL,
    base_imponible INTEGER NOT NULL DEFAULT 0 CHECK (typeof(base_imponible) = 'integer'),
    total INTEGER NOT NULL DEFAULT 0 CHECK (typeof(total) = 'integer'),
    estado TEXT NOT NULL DEFAULT 'EMITIDO' CHECK (estado IN ('EMITIDO','PAGADO','ANULADO')),
    CONSTRAINT uq_docfiscal_numero UNIQUE (numero),

    CONSTRAINT uq_docfiscal_albaran UNIQUE (albaran_id),

    CONSTRAINT ck_docfiscal_origen CHECK ((venta_id IS NULL) <> (compra_id IS NULL)),

    CONSTRAINT ck_docfiscal_albaran CHECK (albaran_id IS NULL OR tipo = 'FACTURA'),
    CONSTRAINT fk_docfiscal_venta FOREIGN KEY (venta_id)
        REFERENCES ventas (id),
    CONSTRAINT fk_docfiscal_compra FOREIGN KEY (compra_id)
        REFERENCES compras (id),
    CONSTRAINT fk_docfiscal_albaran FOREIGN KEY (albaran_id)
        REFERENCES documentos_fiscales (id)
);

CREATE TABLE oportunidades (
    id                    INTEGER PRIMARY KEY AUTOINCREMENT,
    cliente_id            INTEGER           NOT NULL,
    usuario_id            INTEGER           NOT NULL,
    titulo                TEXT  NOT NULL,
    etapa TEXT NOT NULL DEFAULT 'NUEVA' CHECK (etapa IN ('NUEVA','CUALIFICADA','PROPUESTA', 'NEGOCIACION','GANADA','PERDIDA')),
    importe_estimado INTEGER NOT NULL DEFAULT 0 CHECK (typeof(importe_estimado) = 'integer'),
    probabilidad          INTEGER           NOT NULL DEFAULT 0,
    fecha_creacion        TEXT      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_cierre_prevista TEXT          NULL,
    venta_id              INTEGER           NULL,
    CONSTRAINT uq_oportunidad_venta UNIQUE (venta_id),
    CONSTRAINT ck_oportunidad_importe CHECK (importe_estimado >= 0),
    CONSTRAINT ck_oportunidad_prob CHECK (probabilidad BETWEEN 0 AND 100),

    CONSTRAINT ck_oportunidad_venta CHECK (venta_id IS NULL OR etapa = 'GANADA'),
    CONSTRAINT fk_oportunidad_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id),
    CONSTRAINT fk_oportunidad_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    CONSTRAINT fk_oportunidad_venta   FOREIGN KEY (venta_id)   REFERENCES ventas (id)
);

CREATE TABLE partners (
    id INTEGER PRIMARY KEY,
    cif TEXT NOT NULL CHECK (typeof(cif) = 'text' AND length(cif) > 0),
    nombre TEXT NOT NULL CHECK (typeof(nombre) = 'text' AND length(nombre) > 0)
);

CREATE INDEX idx_ventas_cliente_fecha ON ventas (cliente_id, fecha DESC);
CREATE INDEX idx_inventario_producto_fecha ON inventario (producto_id, fecha DESC);
CREATE INDEX idx_ordenes_producto_fecha ON ordenes_fabricacion (producto_id, fecha_inicio DESC);

-- Roles y usuarios de prueba
INSERT INTO roles (id, nombre) VALUES
    (1, 'ADMIN'), (2, 'VENTAS'), (3, 'COMPRAS'),
    (4, 'ALMACEN'), (5, 'CONTABILIDAD'), (6, 'CLIENTE');

INSERT INTO clientes (id, razon_social, nif) VALUES (1, 'Marta', 'PRUEBA-MARTA');

INSERT INTO usuarios (id, username, password_hash, rol_id, activo, cliente_id) VALUES
    (1, 'admin', 'scrypt$32768$8$3$519c3b5f8f850537adc437a46b5ec380$7638df812b685b1740525abeb41006895726fa432de40910ac6bf92fa5beab671650f29b14e02920895076d165619509e7c3cb11516b27d0e1d7d1b246499933', 1, 1, NULL),
    (2, 'marta', 'scrypt$32768$8$3$45a2b00893196180f807b47db9f3b6e2$31f55125628a3f16ad6a55ecfe108230f89f1b95757223a0cdba6cef255e1fe964b7530ae1696dfb9281efb5d492a79a547e3582176cf24808009d51c4e85a97', 6, 1, 1);

COMMIT;