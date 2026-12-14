// DecaSport ERP — ejecutar con mongosh --file decasport_mongodb.js
// Los _id y las referencias conservan los enteros del SQL.
// Usa NumberInt para identificadores/cantidades, NumberDecimal("0.00") para
// importes y new Date(...) para fechas. La aplicación asigna los ID y los
// valores por defecto, comprueba referencias y aplica las reglas de borrado.
// Referencias: rol_id -> roles; usuario_id -> usuarios; cliente_id -> clientes;
// proveedor_id -> proveedores; producto_id y componente_id -> productos;
// venta_id -> ventas; compra_id -> compras; orden_fabricacion_id ->
// ordenes_fabricacion; albaran_id -> documentos_fiscales.
// Cada elemento de lineas conserva el _id de la línea original.
// Los componentes se identifican por componente_id dentro de cada producto.

{
  const erp = db.getSiblingDB("decasport");
  const collation = { locale: "es", strength: 1 };

  const cuentaReferencia = (campo) => {
    return { $cond: [{ $ne: [{ $ifNull: ["$" + campo, null] }, null] }, 1, 0] };
  }

  const crearColeccion = (nombre, esquema, regla) => {
    if (erp.getCollectionInfos({ name: nombre }).length > 0) return;
    const validator = regla
      ? { $and: [{ $jsonSchema: esquema }, { $expr: regla }] }
      : { $jsonSchema: esquema };
    erp.createCollection(nombre, { validator, collation });
  }

  crearColeccion("roles", {
    bsonType: "object",
    required: ["_id", "nombre"],
    properties: {
      _id: { bsonType: "int" },
      nombre: { bsonType: "string", maxLength: 30 },
    },
  });

  crearColeccion("usuarios", {
    bsonType: "object",
    required: ["_id", "username", "password_hash", "rol_id", "activo"],
    properties: {
      _id: { bsonType: "int" },
      username: { bsonType: "string", maxLength: 50 },
      password_hash: { bsonType: "string", maxLength: 255 },
      rol_id: { bsonType: "int" },
      activo: { bsonType: "bool" },
    },
  });

  crearColeccion("clientes", {
    bsonType: "object",
    required: ["_id", "razon_social", "nif"],
    properties: {
      _id: { bsonType: "int" },
      razon_social: { bsonType: "string", maxLength: 150 },
      nif: { bsonType: "string", maxLength: 20 },
      email: { bsonType: ["string", "null"], maxLength: 120 },
      telefono: { bsonType: ["string", "null"], maxLength: 30 },
      direccion: { bsonType: ["string", "null"], maxLength: 255 },
    },
  });

  crearColeccion("proveedores", {
    bsonType: "object",
    required: ["_id", "razon_social", "nif"],
    properties: {
      _id: { bsonType: "int" },
      razon_social: { bsonType: "string", maxLength: 150 },
      nif: { bsonType: "string", maxLength: 20 },
      email: { bsonType: ["string", "null"], maxLength: 120 },
      telefono: { bsonType: ["string", "null"], maxLength: 30 },
      direccion: { bsonType: ["string", "null"], maxLength: 255 },
    },
  });

  crearColeccion(
    "productos",
    {
      bsonType: "object",
      required: [
        "_id",
        "sku",
        "nombre",
        "precio_venta",
        "precio_coste",
        "stock_actual",
        "stock_minimo",
      ],
      properties: {
        _id: { bsonType: "int" },
        sku: { bsonType: "string", maxLength: 50 },
        nombre: { bsonType: "string", maxLength: 150 },
        precio_venta: { bsonType: "decimal", minimum: 0 },
        precio_coste: { bsonType: "decimal", minimum: 0 },
        stock_actual: { bsonType: "int", minimum: 0 },
        stock_minimo: { bsonType: "int", minimum: 0 },
        proveedor_id: { bsonType: ["int", "null"] },
        componentes: {
          bsonType: "array",
          items: {
            bsonType: "object",
            required: ["componente_id", "cantidad"],
            properties: {
              componente_id: { bsonType: "int" },
              cantidad: { bsonType: "int", minimum: 1 },
            },
          },
        },
      },
    },
    {
      $let: {
        vars: { ids: { $ifNull: ["$componentes.componente_id", []] } },
        in: {
          $and: [
            { $not: [{ $in: ["$_id", "$$ids"] }] },
            {
              $eq: [
                { $size: "$$ids" },
                { $size: { $setUnion: ["$$ids", []] } },
              ],
            },
          ],
        },
      },
    },
  );

  crearColeccion("ventas", {
    bsonType: "object",
    required: [
      "_id",
      "cliente_id",
      "usuario_id",
      "fecha",
      "estado",
      "base_imponible",
      "total",
    ],
    properties: {
      _id: { bsonType: "int" },
      cliente_id: { bsonType: "int" },
      usuario_id: { bsonType: "int" },
      fecha: { bsonType: "date" },
      estado: {
        bsonType: "string",
        enum: ["BORRADOR", "CONFIRMADA", "ENTREGADA", "ANULADA"],
      },
      base_imponible: { bsonType: "decimal" },
      total: { bsonType: "decimal" },
      lineas: {
        bsonType: "array",
        items: {
          bsonType: "object",
          required: [
            "_id",
            "producto_id",
            "cantidad",
            "precio_unitario",
            "subtotal",
          ],
          properties: {
            _id: { bsonType: "int" },
            producto_id: { bsonType: "int" },
            cantidad: { bsonType: "int", minimum: 1 },
            precio_unitario: { bsonType: "decimal" },
            subtotal: { bsonType: "decimal" },
          },
        },
      },
    },
  });

  crearColeccion("compras", {
    bsonType: "object",
    required: [
      "_id",
      "usuario_id",
      "fecha",
      "estado",
      "base_imponible",
      "total",
    ],
    properties: {
      _id: { bsonType: "int" },
      usuario_id: { bsonType: "int" },
      fecha: { bsonType: "date" },
      estado: {
        bsonType: "string",
        enum: ["BORRADOR", "CONFIRMADA", "RECIBIDA", "ANULADA"],
      },
      base_imponible: { bsonType: "decimal" },
      total: { bsonType: "decimal" },
      lineas: {
        bsonType: "array",
        items: {
          bsonType: "object",
          required: [
            "_id",
            "producto_id",
            "cantidad",
            "precio_coste",
            "subtotal",
          ],
          properties: {
            _id: { bsonType: "int" },
            producto_id: { bsonType: "int" },
            cantidad: { bsonType: "int", minimum: 1 },
            precio_coste: { bsonType: "decimal" },
            subtotal: { bsonType: "decimal" },
          },
        },
      },
    },
  });

  crearColeccion(
    "ordenes_fabricacion",
    {
      bsonType: "object",
      required: [
        "_id",
        "producto_id",
        "usuario_id",
        "cantidad",
        "estado",
        "fecha_inicio",
      ],
      properties: {
        _id: { bsonType: "int" },
        producto_id: { bsonType: "int" },
        usuario_id: { bsonType: "int" },
        cantidad: { bsonType: "int", minimum: 1 },
        estado: {
          bsonType: "string",
          enum: ["BORRADOR", "CONFIRMADA", "EN_CURSO", "TERMINADA", "ANULADA"],
        },
        fecha_inicio: { bsonType: "date" },
        fecha_fin: { bsonType: ["date", "null"] },
      },
    },
    {
      $or: [
        { $eq: [{ $ifNull: ["$fecha_fin", null] }, null] },
        { $gte: ["$fecha_fin", "$fecha_inicio"] },
      ],
    },
  );

  crearColeccion(
    "inventario",
    {
      bsonType: "object",
      required: ["_id", "producto_id", "tipo", "cantidad", "fecha"],
      properties: {
        _id: { bsonType: "int" },
        producto_id: { bsonType: "int" },
        tipo: { bsonType: "string", enum: ["ENTRADA", "SALIDA", "AJUSTE"] },
        cantidad: { bsonType: "int" },
        fecha: { bsonType: "date" },
        venta_id: { bsonType: ["int", "null"] },
        compra_id: { bsonType: ["int", "null"] },
        orden_fabricacion_id: { bsonType: ["int", "null"] },
      },
    },
    {
      $lte: [
        {
          $add: ["venta_id", "compra_id", "orden_fabricacion_id"].map(
            cuentaReferencia,
          ),
        },
        1,
      ],
    },
  );

  crearColeccion(
    "documentos_fiscales",
    {
      bsonType: "object",
      required: [
        "_id",
        "tipo",
        "numero",
        "fecha",
        "base_imponible",
        "total",
        "estado",
      ],
      properties: {
        _id: { bsonType: "int" },
        tipo: { bsonType: "string", enum: ["ALBARAN", "FACTURA"] },
        numero: { bsonType: "string", maxLength: 30 },
        fecha: { bsonType: "date" },
        venta_id: { bsonType: ["int", "null"] },
        compra_id: { bsonType: ["int", "null"] },
        albaran_id: { bsonType: ["int", "null"] },
        base_imponible: { bsonType: "decimal" },
        total: { bsonType: "decimal" },
        estado: { bsonType: "string", enum: ["EMITIDO", "PAGADO", "ANULADO"] },
      },
    },
    {
      $and: [
        { $eq: [{ $add: ["venta_id", "compra_id"].map(cuentaReferencia) }, 1] },
        {
          $or: [
            { $eq: [{ $ifNull: ["$albaran_id", null] }, null] },
            { $eq: ["$tipo", "FACTURA"] },
          ],
        },
      ],
    },
  );

  crearColeccion(
    "oportunidades",
    {
      bsonType: "object",
      required: [
        "_id",
        "cliente_id",
        "usuario_id",
        "titulo",
        "etapa",
        "importe_estimado",
        "probabilidad",
        "fecha_creacion",
      ],
      properties: {
        _id: { bsonType: "int" },
        cliente_id: { bsonType: "int" },
        usuario_id: { bsonType: "int" },
        titulo: { bsonType: "string", maxLength: 150 },
        etapa: {
          bsonType: "string",
          enum: [
            "NUEVA",
            "CUALIFICADA",
            "PROPUESTA",
            "NEGOCIACION",
            "GANADA",
            "PERDIDA",
          ],
        },
        importe_estimado: { bsonType: "decimal", minimum: 0 },
        probabilidad: { bsonType: "int", minimum: 0, maximum: 100 },
        fecha_creacion: { bsonType: "date" },
        fecha_cierre_prevista: { bsonType: ["date", "null"] },
        venta_id: { bsonType: ["int", "null"] },
      },
    },
    {
      $or: [
        { $eq: [{ $ifNull: ["$venta_id", null] }, null] },
        { $eq: ["$etapa", "GANADA"] },
      ],
    },
  );

  erp.roles.createIndex({ nombre: 1 }, { unique: true, collation });
  erp.usuarios.createIndex({ username: 1 }, { unique: true, collation });
  erp.clientes.createIndex({ nif: 1 }, { unique: true, collation });
  erp.proveedores.createIndex({ nif: 1 }, { unique: true, collation });
  erp.productos.createIndex({ sku: 1 }, { unique: true, collation });
  erp.documentos_fiscales.createIndex(
    { numero: 1 },
    { unique: true, collation },
  );
  erp.documentos_fiscales.createIndex(
    { albaran_id: 1 },
    { unique: true, partialFilterExpression: { albaran_id: { $type: "int" } } },
  );
  erp.oportunidades.createIndex(
    { venta_id: 1 },
    { unique: true, partialFilterExpression: { venta_id: { $type: "int" } } },
  );
  erp.ventas.createIndex({ cliente_id: 1, fecha: -1 });
  erp.inventario.createIndex({ producto_id: 1, fecha: -1 });
  erp.ordenes_fabricacion.createIndex({ producto_id: 1, fecha_inicio: -1 });

  const roles = ["ADMIN", "VENTAS", "COMPRAS", "ALMACEN", "CONTABILIDAD"];
  // Verificar conflictos de ID antes de insertar cualquier rol.
  for (const [posicion, nombre] of roles.entries()) {
    const id = NumberInt(posicion + 1);
    const porId = erp.roles.findOne({ _id: id });
    const porNombre = erp.roles.findOne({ nombre }, { _id: 1 });
    if (
      (porId && porId.nombre !== nombre) ||
      (porNombre && Number(porNombre._id) !== Number(id))
    ) {
      throw new Error("Conflicto con los datos iniciales del rol " + nombre);
    }
  }
  for (const [posicion, nombre] of roles.entries()) {
    erp.roles.updateOne(
      { _id: NumberInt(posicion + 1) },
      { $setOnInsert: { nombre } },
      { upsert: true },
    );
  }
  print("DecaSport inicializado");
  printjson(erp.roles.find().sort({ _id: 1 }).toArray());
}

// Coleccion partners
if (
  db.getSiblingDB("decasport").getCollectionInfos({ name: "partners" })
    .length === 0
) {
  db.getSiblingDB("decasport").createCollection("partners", {
    validator: {
      $jsonSchema: {
        bsonType: "object",
        required: ["id", "cif", "nombre"],
        properties: {
          id: { bsonType: "int" },
          cif: { bsonType: "string", minLength: 1 },
          nombre: { bsonType: "string", minLength: 1 },
        },
      },
    },
    collation: { locale: "es", strength: 1 },
  });
}
db.getSiblingDB("decasport").partners.createIndex({ id: 1 }, { unique: true });

// Usuarios de prueba
// Si un ID o nombre ya pertenece a otro registro, el indice unico detiene esa insercion.
db.getSiblingDB("decasport").roles.updateOne(
  { _id: NumberInt(6), nombre: "CLIENTE" },
  { $setOnInsert: { nombre: "CLIENTE" } },
  { upsert: true },
);

db.getSiblingDB("decasport").clientes.updateOne(
  { _id: NumberInt(1), nif: "PRUEBA-MARTA" },
  { $setOnInsert: { razon_social: "Marta" } },
  { upsert: true },
);

db.getSiblingDB("decasport").usuarios.updateOne(
  { _id: NumberInt(1), username: "admin", rol_id: NumberInt(1) },
  {
    $setOnInsert: {
      activo: true,
      password_hash:
        "scrypt$32768$8$3$519c3b5f8f850537adc437a46b5ec380$7638df812b685b1740525abeb41006895726fa432de40910ac6bf92fa5beab671650f29b14e02920895076d165619509e7c3cb11516b27d0e1d7d1b246499933",
    },
  },
  { upsert: true },
);

db.getSiblingDB("decasport").usuarios.updateOne(
  {
    _id: NumberInt(2),
    username: "marta",
    rol_id: NumberInt(6),
    cliente_id: NumberInt(1),
  },
  {
    $setOnInsert: {
      activo: true,
      password_hash:
        "scrypt$32768$8$3$45a2b00893196180f807b47db9f3b6e2$31f55125628a3f16ad6a55ecfe108230f89f1b95757223a0cdba6cef255e1fe964b7530ae1696dfb9281efb5d492a79a547e3582176cf24808009d51c4e85a97",
    },
  },
  { upsert: true },
);

print("Usuarios de prueba preparados: admin y marta");
