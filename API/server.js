const express = require('express');
const fs = require('fs');
const pc = require('picocolors');

const app = express();
const port = process.env.API_PORT || 3000;
const host = process.env.API_HOST || '127.0.0.1';   // solo local: NGINX la publica hacia fuera

// ============================================================
// LECTURA Y ESCRITURA DE LOS FICHEROS JSON
// (un fichero por cada colección del modelo de MongoDB)
// ============================================================

const RUTA_DATOS = './datos/';

// Leemos con readFileSync y no con require(): require() guarda el fichero en caché
// y, aunque el JSON cambie en disco, siempre devolvería lo que leyó la primera vez.
function leer(fichero) {
  return JSON.parse(fs.readFileSync(RUTA_DATOS + fichero, 'utf8'));
}

// Escritura segura: primero se escribe un fichero temporal y luego se renombra.
// Si algo falla a mitad de la escritura, el JSON bueno sigue intacto.
function guardar(fichero, datos) {
  const ruta = RUTA_DATOS + fichero;
  fs.writeFileSync(ruta + '.tmp', JSON.stringify(datos, null, 2));
  fs.renameSync(ruta + '.tmp', ruta);
}

const clientes = leer('clientes.json');
const productos = leer('productos.json');
const ventas = leer('ventas.json');
const inventario = leer('inventario.json');
const partners = leer('partners.json');
const contadores = leer('contadores.json');

// Id seguro: el contador solo sube, así un id borrado no se vuelve a usar nunca.
// (Con length + 1 o con Math.max + 1 se repetiría al borrar el último.)
function nuevoId(coleccion) {
  contadores[coleccion] = contadores[coleccion] + 1;
  guardar('contadores.json', contadores);
  return contadores[coleccion];
}

// Fecha y hora actual en formato ISO (2026-12-16T10:00:00.000Z)
function ahora() {
  return new Date().toISOString();
}

// Redondeo a 2 decimales (céntimos)
function redondear(numero) {
  return Math.round(numero * 100) / 100;
}

const IVA = 0.21;
const ESTADOS = ['BORRADOR', 'CONFIRMADA', 'ENTREGADA', 'ANULADA'];
const ESTADOS_ACTIVOS = ['BORRADOR', 'CONFIRMADA'];   // ventas que aún están en marcha

// Permitir recibir datos en formato JSON en el body
app.use(express.json());

// Middleware: Logger en consola con colores para ver las peticiones
app.use((req, res, next) => {
  res.on('finish', () => {
    const status = res.statusCode;

    // Asignamos color al estado HTTP (verde 2xx/3xx, rojo 4xx/5xx)
    const statusColor = status < 400 ? pc.green(status) : pc.red(status);
    const metodo = pc.bold(pc.cyan(req.method));
    const url = pc.white(req.url);

    console.log(`[${metodo}] ${url} -> Estado: ${statusColor}`);
  });

  next();
});

// Middleware: API token. Se pone solo en las rutas que escriben (POST, PUT, DELETE).
// El token no está en el código: llega por la variable de entorno API_TOKEN.
function comprobarToken(req, res, next) {
  const tokenServidor = process.env.API_TOKEN;
  const cabecera = req.headers.authorization;   // "Bearer <token>"

  if (!tokenServidor) {
    return res.status(503).json({ error: 'El servidor no tiene token configurado' });
  }

  if (!cabecera || !cabecera.startsWith('Bearer ')) {
    return res.status(401).json({ error: 'Falta el token de acceso' });
  }

  const token = cabecera.replace('Bearer ', '');

  if (token !== tokenServidor) {
    return res.status(403).json({ error: 'Token no válido' });
  }

  next();
}

// GET /api/health -> Comprobación de que la API responde (la usa el watchdog)
app.get('/api/health', (req, res) => {
  res.json({ estado: 'ok' });
});

// ============================================================
// 1. ENDPOINTS DE CLIENTES (Fichero: clientes.json)
// ============================================================

// GET /api/clientes -> Obtener todos
app.get('/api/clientes', (req, res) => {
  res.json(clientes);
});

// GET /api/clientes/:id -> Obtener uno por ID
app.get('/api/clientes/:id', (req, res) => {
  const id = Number(req.params.id);
  const cliente = clientes.find(c => c._id === id);

  if (!cliente) {
    return res.status(404).json({ error: 'Cliente no encontrado' });
  }

  res.json(cliente);
});

// POST /api/clientes -> Dar de alta un cliente nuevo
app.post('/api/clientes', comprobarToken, (req, res) => {
  if (!req.body.razon_social || !req.body.nif || !req.body.usuario_id) {
    return res.status(400).json({ error: 'Faltan campos obligatorios: razon_social, nif y usuario_id' });
  }

  // 409: el NIF no se puede repetir
  if (clientes.some(c => c.nif === req.body.nif)) {
    return res.status(409).json({ error: 'Ya existe un cliente con ese NIF' });
  }

  const nuevoCliente = {
    _id: nuevoId('clientes'),
    razon_social: req.body.razon_social,
    nif: req.body.nif,
    email: req.body.email ?? null,
    telefono: req.body.telefono ?? null,
    direccion: req.body.direccion ?? null,
    usuario_id: Number(req.body.usuario_id)    // comercial al que se asocia
  };

  clientes.push(nuevoCliente);

  // Guardamos los cambios en el archivo clientes.json
  guardar('clientes.json', clientes);

  // Simulación del email de confirmación del alta
  console.log(pc.yellow(`[EMAIL simulado] Para: ${nuevoCliente.email} -> Bienvenido a DecaSport, ${nuevoCliente.razon_social}`));

  res.status(201).json(nuevoCliente);
});

// PUT /api/clientes/:id -> Modificar un cliente
app.put('/api/clientes/:id', comprobarToken, (req, res) => {
  const id = Number(req.params.id);
  const index = clientes.findIndex(c => c._id === id);

  if (index === -1) {
    return res.status(404).json({ error: 'Cliente no encontrado' });
  }

  // Solo se cambian los campos permitidos. El _id, el NIF y el comercial no se tocan.
  // Usamos ?? en vez de ||: así un valor como 0 o "" también se acepta.
  clientes[index] = {
    _id: id,
    razon_social: req.body.razon_social ?? clientes[index].razon_social,
    nif: clientes[index].nif,
    email: req.body.email ?? clientes[index].email,
    telefono: req.body.telefono ?? clientes[index].telefono,
    direccion: req.body.direccion ?? clientes[index].direccion,
    usuario_id: clientes[index].usuario_id
  };

  // Guardamos cambios en el archivo clientes.json
  guardar('clientes.json', clientes);

  res.json(clientes[index]);
});

// DELETE /api/clientes/:id -> Eliminar un cliente
app.delete('/api/clientes/:id', comprobarToken, (req, res) => {
  const id = Number(req.params.id);
  const index = clientes.findIndex(c => c._id === id);

  if (index === -1) {
    return res.status(404).json({ error: 'Cliente no encontrado' });
  }

  // 409: no se puede borrar si tiene ventas en marcha
  const tieneVentasActivas = ventas.some(v => v.cliente_id === id && ESTADOS_ACTIVOS.includes(v.estado));

  if (tieneVentasActivas) {
    return res.status(409).json({ error: 'El cliente tiene ventas activas y no se puede eliminar' });
  }

  clientes.splice(index, 1);

  // Guardamos los cambios en el archivo clientes.json
  guardar('clientes.json', clientes);

  res.json({ mensaje: 'Cliente eliminado correctamente' });
});


// ============================================================
// 2. ENDPOINTS DE PRODUCTOS (Fichero: productos.json)
// ============================================================

// GET /api/productos -> Obtener todos (o solo los de un tipo: ?tipo=Running)
app.get('/api/productos', (req, res) => {
  const tipo = req.query.tipo;

  if (tipo) {
    return res.json(productos.filter(p => p.tipo === tipo));
  }

  res.json(productos);
});

// GET /api/productos/sku/:sku -> Obtener uno por su código (DS-001)
app.get('/api/productos/sku/:sku', (req, res) => {
  const sku = req.params.sku;
  const producto = productos.find(p => p.sku === sku);

  if (!producto) {
    return res.status(404).json({ error: 'Producto no encontrado' });
  }

  res.json(producto);
});

// GET /api/productos/:id -> Obtener uno por ID
app.get('/api/productos/:id', (req, res) => {
  const id = Number(req.params.id);
  const producto = productos.find(p => p._id === id);

  if (!producto) {
    return res.status(404).json({ error: 'Producto no encontrado' });
  }

  res.json(producto);
});

// POST /api/productos -> Crear un producto nuevo
app.post('/api/productos', comprobarToken, (req, res) => {
  if (!req.body.sku || !req.body.nombre || req.body.precio_venta === undefined) {
    return res.status(400).json({ error: 'Faltan campos obligatorios: sku, nombre y precio_venta' });
  }

  // 409: el SKU no se puede repetir
  if (productos.some(p => p.sku === req.body.sku)) {
    return res.status(409).json({ error: 'Ya existe un producto con ese SKU' });
  }

  const nuevoProducto = {
    _id: nuevoId('productos'),
    sku: req.body.sku,
    nombre: req.body.nombre,
    precio_venta: req.body.precio_venta,
    precio_coste: req.body.precio_coste ?? 0,
    stock_actual: req.body.stock_actual ?? 0,
    stock_minimo: req.body.stock_minimo ?? 0,
    proveedor_id: req.body.proveedor_id ?? null,
    tipo: req.body.tipo ?? null,
    imagen: req.body.imagen ?? null
  };

  productos.push(nuevoProducto);

  // Guardamos los cambios en el archivo productos.json
  guardar('productos.json', productos);

  res.status(201).json(nuevoProducto);
});

// PUT /api/productos/:id -> Modificar un producto
app.put('/api/productos/:id', comprobarToken, (req, res) => {
  const id = Number(req.params.id);
  const index = productos.findIndex(p => p._id === id);

  if (index === -1) {
    return res.status(404).json({ error: 'Producto no encontrado' });
  }

  // Campos permitidos: todos menos el _id y el SKU
  productos[index] = {
    _id: id,
    sku: productos[index].sku,
    nombre: req.body.nombre ?? productos[index].nombre,
    precio_venta: req.body.precio_venta ?? productos[index].precio_venta,
    precio_coste: req.body.precio_coste ?? productos[index].precio_coste,
    stock_actual: req.body.stock_actual ?? productos[index].stock_actual,
    stock_minimo: req.body.stock_minimo ?? productos[index].stock_minimo,
    proveedor_id: req.body.proveedor_id ?? productos[index].proveedor_id,
    tipo: req.body.tipo ?? productos[index].tipo,
    imagen: req.body.imagen ?? productos[index].imagen
  };

  // Guardamos cambios en el archivo productos.json
  guardar('productos.json', productos);

  res.json(productos[index]);
});

// DELETE /api/productos/:id -> Eliminar un producto
app.delete('/api/productos/:id', comprobarToken, (req, res) => {
  const id = Number(req.params.id);
  const index = productos.findIndex(p => p._id === id);

  if (index === -1) {
    return res.status(404).json({ error: 'Producto no encontrado' });
  }

  // 409: no se puede borrar si aparece en alguna venta activa
  const estaEnVentaActiva = ventas.some(v =>
    ESTADOS_ACTIVOS.includes(v.estado) && v.lineas.some(l => l.producto_id === id)
  );

  if (estaEnVentaActiva) {
    return res.status(409).json({ error: 'El producto está en ventas activas y no se puede eliminar' });
  }

  productos.splice(index, 1);

  // Guardamos los cambios en el archivo productos.json
  guardar('productos.json', productos);

  res.json({ mensaje: 'Producto eliminado correctamente' });
});


// ============================================================
// 3. ENDPOINTS DE VENTAS (Fichero: ventas.json)
// ============================================================

// GET /api/ventas -> Obtener todas
app.get('/api/ventas', (req, res) => {
  res.json(ventas);
});

// GET /api/ventas/:id -> Obtener una por ID
app.get('/api/ventas/:id', (req, res) => {
  const id = Number(req.params.id);
  const venta = ventas.find(v => v._id === id);

  if (!venta) {
    return res.status(404).json({ error: 'Venta no encontrada' });
  }

  res.json(venta);
});

// POST /api/ventas -> Crear una venta (pedido) nueva: descuenta stock y lo apunta en el inventario
app.post('/api/ventas', comprobarToken, (req, res) => {
  const clienteId = Number(req.body.cliente_id);
  const usuarioId = Number(req.body.usuario_id);
  const lineasPedidas = req.body.lineas;

  if (!clienteId || !usuarioId || !Array.isArray(lineasPedidas) || lineasPedidas.length === 0) {
    return res.status(400).json({ error: 'Faltan campos obligatorios: cliente_id, usuario_id y lineas' });
  }

  // 404: el cliente tiene que existir
  const cliente = clientes.find(c => c._id === clienteId);

  if (!cliente) {
    return res.status(404).json({ error: 'Cliente no encontrado' });
  }

  // 1º se COMPRUEBAN todas las líneas, sin cambiar nada todavía
  for (const linea of lineasPedidas) {
    const producto = productos.find(p => p._id === Number(linea.producto_id));
    const cantidad = Number(linea.cantidad);

    if (!producto) {
      return res.status(404).json({ error: `Producto ${linea.producto_id} no encontrado` });
    }

    if (!cantidad || cantidad < 1) {
      return res.status(400).json({ error: `Cantidad no válida para ${producto.sku}` });
    }

    const veces = lineasPedidas.filter(l => Number(l.producto_id) === producto._id).length;

    if (veces > 1) {
      return res.status(400).json({ error: `El producto ${producto.sku} está repetido: pon la cantidad en una sola línea` });
    }

    // 409: no hay stock suficiente
    if (producto.stock_actual < cantidad) {
      return res.status(409).json({ error: `No hay stock suficiente de ${producto.sku} (quedan ${producto.stock_actual})` });
    }
  }

  // 2º todo está bien: se montan las líneas, se descuenta el stock y se apunta en el inventario
  const ventaId = nuevoId('ventas');
  const fecha = ahora();
  const lineas = [];
  let baseImponible = 0;

  for (const linea of lineasPedidas) {
    const producto = productos.find(p => p._id === Number(linea.producto_id));
    const cantidad = Number(linea.cantidad);
    const subtotal = redondear(cantidad * producto.precio_venta);

    producto.stock_actual = producto.stock_actual - cantidad;   // actualiza el recurso relacionado

    lineas.push({
      _id: nuevoId('lineas_venta'),
      producto_id: producto._id,
      cantidad: cantidad,
      precio_unitario: producto.precio_venta,
      subtotal: subtotal
    });

    inventario.push({
      _id: nuevoId('inventario'),
      producto_id: producto._id,
      tipo: 'SALIDA',
      cantidad: cantidad,
      fecha: fecha,
      venta_id: ventaId,
      compra_id: null,
      orden_fabricacion_id: null
    });

    baseImponible = baseImponible + subtotal;
  }

  const nuevaVenta = {
    _id: ventaId,
    cliente_id: clienteId,
    usuario_id: usuarioId,
    fecha: fecha,
    estado: 'BORRADOR',
    base_imponible: redondear(baseImponible),
    total: redondear(baseImponible * (1 + IVA)),
    lineas: lineas,
    fecha_pago: null,
    fecha_envio: null,
    delegacion: req.body.delegacion ?? 'Bizkaia'
  };

  ventas.push(nuevaVenta);

  // Se guardan los ficheros afectados en la misma operación
  guardar('ventas.json', ventas);
  guardar('productos.json', productos);
  guardar('inventario.json', inventario);

  res.status(201).json(nuevaVenta);
});

// PUT /api/ventas/:id -> Modificar los campos que decide la sede (fechas y delegación)
app.put('/api/ventas/:id', comprobarToken, (req, res) => {
  const id = Number(req.params.id);
  const index = ventas.findIndex(v => v._id === id);

  if (index === -1) {
    return res.status(404).json({ error: 'Venta no encontrada' });
  }

  // Campos permitidos: fecha_pago, fecha_envio y delegacion. El resto no se toca.
  ventas[index].fecha_pago = req.body.fecha_pago ?? ventas[index].fecha_pago;
  ventas[index].fecha_envio = req.body.fecha_envio ?? ventas[index].fecha_envio;
  ventas[index].delegacion = req.body.delegacion ?? ventas[index].delegacion;

  // Guardamos cambios en el archivo ventas.json
  guardar('ventas.json', ventas);

  res.json(ventas[index]);
});

// PUT /api/ventas/:id/estado -> Cambiar el estado de una venta
app.put('/api/ventas/:id/estado', comprobarToken, (req, res) => {
  const id = Number(req.params.id);
  const index = ventas.findIndex(v => v._id === id);

  if (index === -1) {
    return res.status(404).json({ error: 'Venta no encontrada' });
  }

  const estado = req.body.estado;
  const venta = ventas[index];

  if (!ESTADOS.includes(estado)) {
    return res.status(400).json({ error: `Estado no válido. Usa: ${ESTADOS.join(', ')}` });
  }

  // 409: ya está en ese estado
  if (venta.estado === estado) {
    return res.status(409).json({ error: `La venta ya está en estado ${estado}` });
  }

  // 409: una venta entregada o anulada ya está cerrada
  if (venta.estado === 'ENTREGADA' || venta.estado === 'ANULADA') {
    return res.status(409).json({ error: `La venta está ${venta.estado} y no se puede cambiar` });
  }

  venta.estado = estado;

  // Al anular, el stock vuelve al almacén y se apunta la ENTRADA en el inventario
  if (estado === 'ANULADA') {
    for (const linea of venta.lineas) {
      const producto = productos.find(p => p._id === linea.producto_id);

      if (producto) {
        producto.stock_actual = producto.stock_actual + linea.cantidad;
      }

      inventario.push({
        _id: nuevoId('inventario'),
        producto_id: linea.producto_id,
        tipo: 'ENTRADA',
        cantidad: linea.cantidad,
        fecha: ahora(),
        venta_id: venta._id,
        compra_id: null,
        orden_fabricacion_id: null
      });
    }
  }

  // Se guardan los ficheros afectados en la misma operación
  guardar('ventas.json', ventas);
  guardar('productos.json', productos);
  guardar('inventario.json', inventario);

  res.json(venta);
});

// DELETE /api/ventas/:id -> Eliminar una venta
app.delete('/api/ventas/:id', comprobarToken, (req, res) => {
  const id = Number(req.params.id);
  const index = ventas.findIndex(v => v._id === id);

  if (index === -1) {
    return res.status(404).json({ error: 'Venta no encontrada' });
  }

  // 409: una venta en marcha primero se anula (y así devuelve el stock)
  if (ESTADOS_ACTIVOS.includes(ventas[index].estado)) {
    return res.status(409).json({ error: 'La venta está activa: anúlala antes de eliminarla' });
  }

  ventas.splice(index, 1);

  // Guardamos los cambios en el archivo ventas.json
  guardar('ventas.json', ventas);

  res.json({ mensaje: 'Venta eliminada correctamente' });
});


// ============================================================
// 4. ENDPOINTS DE INVENTARIO (Fichero: inventario.json)
//    Solo lectura: los movimientos los crean las ventas.
// ============================================================

// GET /api/inventario -> Obtener todos los movimientos (o los de un producto: ?producto_id=1)
app.get('/api/inventario', (req, res) => {
  const productoId = Number(req.query.producto_id);

  if (productoId) {
    return res.json(inventario.filter(m => m.producto_id === productoId));
  }

  res.json(inventario);
});

// GET /api/inventario/:id -> Obtener un movimiento por ID
app.get('/api/inventario/:id', (req, res) => {
  const id = Number(req.params.id);
  const movimiento = inventario.find(m => m._id === id);

  if (!movimiento) {
    return res.status(404).json({ error: 'Movimiento no encontrado' });
  }

  res.json(movimiento);
});


// ============================================================
// 5. ENDPOINTS DE PARTNERS (Fichero: partners.json)
//    En el modelo de MongoDB esta colección usa "id" y no "_id".
// ============================================================

// GET /api/partners -> Obtener todos
app.get('/api/partners', (req, res) => {
  res.json(partners);
});

// GET /api/partners/:id -> Obtener uno por ID
app.get('/api/partners/:id', (req, res) => {
  const id = Number(req.params.id);
  const partner = partners.find(p => p.id === id);

  if (!partner) {
    return res.status(404).json({ error: 'Partner no encontrado' });
  }

  res.json(partner);
});

// POST /api/partners -> Crear un partner nuevo
app.post('/api/partners', comprobarToken, (req, res) => {
  if (!req.body.cif || !req.body.nombre) {
    return res.status(400).json({ error: 'Faltan campos obligatorios: cif y nombre' });
  }

  // 409: el CIF no se puede repetir
  if (partners.some(p => p.cif === req.body.cif)) {
    return res.status(409).json({ error: 'Ya existe un partner con ese CIF' });
  }

  const nuevoPartner = {
    id: nuevoId('partners'),
    cif: req.body.cif,
    nombre: req.body.nombre
  };

  partners.push(nuevoPartner);

  // Guardamos los cambios en el archivo partners.json
  guardar('partners.json', partners);

  res.status(201).json(nuevoPartner);
});

// PUT /api/partners/:id -> Modificar un partner
app.put('/api/partners/:id', comprobarToken, (req, res) => {
  const id = Number(req.params.id);
  const index = partners.findIndex(p => p.id === id);

  if (index === -1) {
    return res.status(404).json({ error: 'Partner no encontrado' });
  }

  // Campo permitido: nombre. El id y el CIF no se tocan.
  partners[index] = {
    id: id,
    cif: partners[index].cif,
    nombre: req.body.nombre ?? partners[index].nombre
  };

  // Guardamos cambios en el archivo partners.json
  guardar('partners.json', partners);

  res.json(partners[index]);
});

// DELETE /api/partners/:id -> Eliminar un partner
app.delete('/api/partners/:id', comprobarToken, (req, res) => {
  const id = Number(req.params.id);
  const index = partners.findIndex(p => p.id === id);

  if (index === -1) {
    return res.status(404).json({ error: 'Partner no encontrado' });
  }

  partners.splice(index, 1);

  // Guardamos los cambios en el archivo partners.json
  guardar('partners.json', partners);

  res.json({ mensaje: 'Partner eliminado correctamente' });
});


app.use((req, res) => {
  res.status(404).send('<h1>Error 404</h1> \n <h2>Page Not Found </h2>');
});

// Arrancar el servidor
app.listen(port, host, () => {
  console.log(pc.green(`Servidor listo escuchando en http://${host}:${port}`));
});
