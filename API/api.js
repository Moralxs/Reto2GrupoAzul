const express = require('express');
const pc = require('picocolors');
const { conectar, col, siguienteId, decimal, limpiar } = require('./db');
const { hashPassword, verificarPassword } = require('./seguridad');
const { exportarYAvisar } = require('./correo');

const port = Number(process.env.PORT || 5086);
const IVA = Number(process.env.IVA || 0.21);
const ROL_CLIENTE = 6;
const verde = pc.green;
const rojo = pc.red;

const app = express();

app.use(express.json());

app.use((req, res, next) =>{
    res.on("finish", () => {
        const status = res.statusCode < 400 ? verde : rojo;
        const metodo = req.method;
        const url = req.url;

        console.log(status(`[Metodo: ${metodo}] Codigo devuelto: ${res.statusCode} Url: ${url}`));
    });
    next();
});

function error(status, mensaje) {
    const e = new Error(mensaje);
    e.status = status;
    return e;
}

function entero(valor, campo) {
    const n = Number(valor);
    if (!Number.isInteger(n)) throw error(400, `${campo} debe ser un número entero`);
    return n;
}

function texto(valor, campo) {
    const t = typeof valor === 'string' ? valor.trim() : '';
    if (!t) throw error(400, `Falta ${campo}`);
    return t;
}

async function usuarioPublico(u) {
    const rol = await col('roles').findOne({ _id: u.rol_id });
    return {
        _id: u._id,
        username: u.username,
        rol_id: u.rol_id,
        rol: rol ? rol.nombre : null,
        activo: u.activo,
        cliente_id: u.cliente_id ?? null,
    };
}

// ---------- Acceso ----------

app.post('/api/registro', async (req, res) => {
    const username = texto(req.body.username, 'username');
    const password = texto(req.body.password, 'password');
    const razonSocial = texto(req.body.razon_social, 'razon_social');
    const nif = texto(req.body.nif, 'nif');

    if (await col('usuarios').findOne({ username })) throw error(409, 'Ese usuario ya existe');
    let cliente = await col('clientes').findOne({ nif });
    if (!cliente) {
        cliente = { _id: await siguienteId('clientes'), razon_social: razonSocial, nif };
        await col('clientes').insertOne(cliente);
    }
    const usuario = {
        _id: await siguienteId('usuarios'),
        username,
        password_hash: hashPassword(password),
        rol_id: ROL_CLIENTE,
        activo: true,
        cliente_id: cliente._id,
    };
    await col('usuarios').insertOne(usuario);
    res.status(201).json(await usuarioPublico(usuario));
});

app.post('/api/login', async (req, res) => {
    const username = texto(req.body.username, 'username');
    const password = texto(req.body.password, 'password');
    const usuario = await col('usuarios').findOne({ username });
    if (!usuario || !verificarPassword(password, usuario.password_hash)) {
        throw error(401, 'Usuario o contraseña incorrectos');
    }
    if (!usuario.activo) throw error(403, 'El usuario está desactivado');
    res.json(await usuarioPublico(usuario));
});

// ---------- Usuarios y roles ----------

app.get('/api/roles', async (req, res) => {
    res.json(await col('roles').find().sort({ _id: 1 }).toArray());
});

app.get('/api/usuarios', async (req, res) => {
    const usuarios = await col('usuarios').find().sort({ _id: 1 }).toArray();
    res.json(await Promise.all(usuarios.map(usuarioPublico)));
});

app.post('/api/usuarios', async (req, res) => {
    const username = texto(req.body.username, 'username');
    const password = texto(req.body.password, 'password');
    const rolId = entero(req.body.rol_id, 'rol_id');
    if (!(await col('roles').findOne({ _id: rolId }))) throw error(400, 'El rol no existe');
    if (await col('usuarios').findOne({ username })) throw error(409, 'Ese usuario ya existe');

    const usuario = {
        _id: await siguienteId('usuarios'),
        username,
        password_hash: hashPassword(password),
        rol_id: rolId,
        activo: req.body.activo !== false,
    };
    if (req.body.cliente_id != null) {
        const clienteId = entero(req.body.cliente_id, 'cliente_id');
        if (!(await col('clientes').findOne({ _id: clienteId }))) throw error(400, 'El cliente no existe');
        usuario.cliente_id = clienteId;
    } else if (rolId === ROL_CLIENTE) {
        throw error(400, 'Un usuario CLIENTE necesita cliente_id');
    }
    await col('usuarios').insertOne(usuario);
    res.status(201).json(await usuarioPublico(usuario));
});

app.delete('/api/usuarios/:id', async (req, res) => {
    const id = entero(req.params.id, 'id');
    const r = await col('usuarios').deleteOne({ _id: id });
    if (r.deletedCount === 0) throw error(404, 'Usuario no encontrado');
    res.status(204).end();
});

app.get('/api/clientes', async (req, res) => {
    res.json(await col('clientes').find().sort({ _id: 1 }).toArray());
});

// ---------- Partners, catálogo y agenda ----------

app.get('/api/partners', async (req, res) => {
    const partners = await col('partners').find({}, { projection: { _id: 0 } }).sort({ id: 1 }).toArray();
    res.json(partners);
});

app.get('/api/productos', async (req, res) => {
    const productos = await col('productos').find().sort({ nombre: 1 }).toArray();
    res.json(limpiar(productos));
});

app.get('/api/reuniones', async (req, res) => {
    const reuniones = await col('reuniones').find().sort({ fecha: 1 }).toArray();
    res.json(limpiar(reuniones));
});

app.post('/api/reuniones', async (req, res) => {
    const partnerId = entero(req.body.partner_id, 'partner_id');
    const usuarioId = entero(req.body.usuario_id, 'usuario_id');
    const asunto = texto(req.body.asunto, 'asunto');
    const fecha = new Date(texto(req.body.fecha, 'fecha'));
    if (Number.isNaN(fecha.getTime())) throw error(400, 'fecha no válida');
    if (!(await col('partners').findOne({ id: partnerId }))) throw error(400, 'El partner no existe');

    const reunion = { _id: await siguienteId('reuniones'), partner_id: partnerId, usuario_id: usuarioId, fecha, asunto };
    await col('reuniones').insertOne(reunion);
    res.status(201).json(limpiar(reunion));
});

// ---------- Pedidos (ventas) ----------

app.get('/api/ventas', async (req, res) => {
    const filtro = req.query.cliente_id ? { cliente_id: entero(req.query.cliente_id, 'cliente_id') } : {};
    const ventas = await col('ventas').find(filtro).sort({ fecha: -1 }).toArray();
    res.json(limpiar(ventas));
});

app.post('/api/ventas', async (req, res) => {
    const clienteId = entero(req.body.cliente_id, 'cliente_id');
    const usuarioId = entero(req.body.usuario_id, 'usuario_id');
    const pedidas = Array.isArray(req.body.lineas) ? req.body.lineas : [];
    if (pedidas.length === 0) throw error(400, 'El pedido no tiene líneas');
    if (!(await col('clientes').findOne({ _id: clienteId }))) throw error(400, 'El cliente no existe');

    const lineas = [];
    let base = 0;
    for (const [i, l] of pedidas.entries()) {
        const productoId = entero(l.producto_id, 'producto_id');
        const cantidad = entero(l.cantidad, 'cantidad');
        if (cantidad < 1) throw error(400, 'La cantidad mínima es 1');
        const producto = await col('productos').findOne({ _id: productoId });
        if (!producto) throw error(400, `El producto ${productoId} no existe`);
        const precio = Number(producto.precio_venta.toString());
        const subtotal = Math.round(precio * cantidad * 100) / 100;
        base += subtotal;
        lineas.push({ _id: i + 1, producto_id: productoId, cantidad, precio_unitario: decimal(precio), subtotal: decimal(subtotal) });
    }
    const venta = {
        _id: await siguienteId('ventas'),
        cliente_id: clienteId,
        usuario_id: usuarioId,
        fecha: new Date(),
        estado: 'CONFIRMADA',
        base_imponible: decimal(base),
        total: decimal(base * (1 + IVA)),
        lineas,
    };
    await col('ventas').insertOne(venta);
    res.status(201).json(limpiar(venta));
});

// ---------- Enviar a delegación ----------

app.post('/api/delegacion', async (req, res) => {
    const datos = { ...req.body, recibido: new Date().toISOString() };
    res.json(await exportarYAvisar(datos));
});

app.use((req, res) =>{
    res.status(404).send("Pagina no encontrada.");
});

// Errores: los de validación de MongoDB (121) y claves duplicadas (11000) se devuelven como 400/409.
app.use((err, req, res, next) => {
    let status = err.status || 500;
    if (err.code === 121) status = 400;
    if (err.code === 11000) status = 409;
    if (status === 500) console.error(rojo(err.stack || err));
    res.status(status).json({ error: status === 500 ? 'Error interno del servidor' : err.message });
});

conectar()
    .then(() => {
        app.listen(port, () =>{
            console.log(verde(`Servidor corriendo y escuchando en: http://127.0.0.1:${port}`));
        });
    })
    .catch((err) => {
        console.error(rojo(`No se pudo conectar a MongoDB: ${err.message}`));
        process.exit(1);
    });
