# API REST DecaSport (PSP · Reto 2)

API en Node.js + Express que guarda los datos en ficheros JSON. Usa **las colecciones y los nombres de campo del modelo de MongoDB** del proyecto (`decasport_mongodb.js`), para poder pasar a MongoDB en el siguiente reto sin cambiar el formato de los datos.

El código sigue la misma estructura que el ejercicio de clase `EJER1/api.js`:

```
1. IMPORTS + SETUP   → express, fs, picocolors, lectura de los JSON, express.json()
2. MIDDLEWARES       → logger con colores y comprobarToken
3. RUTAS (CRUD)      → clientes, productos, ventas, inventario y partners
4. 404 + LISTEN      → lo que no encaja da 404, y arrancar
```

## Puesta en marcha

```bash
npm install
cp .env.example .env      # pon tu token en API_TOKEN
npm start                 # = node --env-file-if-exists=.env server.js
```

Hay que lanzarlo **desde la carpeta del proyecto**, porque la ruta `./datos/` es relativa a la carpeta desde la que se ejecuta `node`. En el servidor esto lo resuelve `WorkingDirectory=/opt/api`.

| Variable | Para qué | Por defecto |
|---|---|---|
| `API_TOKEN` | Token de las rutas que escriben | *(ninguno → 503)* |
| `API_HOST` | IP en la que escucha | `127.0.0.1` |
| `API_PORT` | Puerto | `3000` |

## Datos (`datos/`): un fichero por colección

| Fichero | Colección de MongoDB | Campos |
|---|---|---|
| `clientes.json` | `clientes` | `_id, razon_social, nif, email, telefono, direccion` + **`usuario_id`** |
| `productos.json` | `productos` | `_id, sku, nombre, precio_venta, precio_coste, stock_actual, stock_minimo, proveedor_id` + **`tipo, imagen`** |
| `ventas.json` | `ventas` (con `lineas` dentro) | `_id, cliente_id, usuario_id, fecha, estado, base_imponible, total, lineas` + **`fecha_pago, fecha_envio, delegacion`** |
| `inventario.json` | `inventario` | `_id, producto_id, tipo, cantidad, fecha, venta_id, compra_id, orden_fabricacion_id` |
| `partners.json` | `partners` | `id, cif, nombre` (en el modelo esta colección usa `id`, no `_id`) |
| `contadores.json` | — | Último id usado de cada colección (lo que en MongoDB haría la aplicación) |

Cada línea de venta tiene: `_id, producto_id, cantidad, precio_unitario, subtotal`.

**Campos en negrita: ampliación del modelo.** No están en `decasport_mongodb.js`, pero los pide el enunciado del reto:
- `usuario_id` en clientes: el comercial al que se asocia el cliente.
- `tipo` e `imagen` en productos: el catálogo con imagen y agrupado por tipo.
- `fecha_pago`, `fecha_envio` y `delegacion` en ventas: los datos que pide cada pedido.

Los campos van al final de cada objeto para que se vea qué parte es del modelo original.

Del modelo se dejan fuera las colecciones que no usa la app del comercial: `roles`, `usuarios`, `proveedores`, `compras`, `documentos_fiscales`, `ordenes_fabricacion` y `oportunidades`. Los importes van con 2 decimales (en MongoDB serían `NumberDecimal`) y las fechas, como texto ISO (en MongoDB serían `Date`).

## Endpoints

🔒 = necesita la cabecera `Authorization: Bearer <token>`.

| Método | Ruta | Respuestas |
|---|---|---|
| GET | `/api/health` | 200 |
| GET | `/api/clientes` | 200 |
| GET | `/api/clientes/:id` | 200, 404 |
| POST 🔒 | `/api/clientes` | 201, 400, 409 (NIF repetido) |
| PUT 🔒 | `/api/clientes/:id` | 200, 404 |
| DELETE 🔒 | `/api/clientes/:id` | 200, 404, 409 (tiene ventas activas) |
| GET | `/api/productos` (admite `?tipo=Running`) | 200 |
| GET | `/api/productos/:id` | 200, 404 |
| GET | `/api/productos/sku/:sku` | 200, 404 |
| POST 🔒 | `/api/productos` | 201, 400, 409 (SKU repetido) |
| PUT 🔒 | `/api/productos/:id` | 200, 404 |
| DELETE 🔒 | `/api/productos/:id` | 200, 404, 409 (está en una venta activa) |
| GET | `/api/ventas` | 200 |
| GET | `/api/ventas/:id` | 200, 404 |
| POST 🔒 | `/api/ventas` | 201, 400, 404 (cliente o producto no existe), 409 (sin stock) |
| PUT 🔒 | `/api/ventas/:id` | 200, 404 |
| PUT 🔒 | `/api/ventas/:id/estado` | 200, 400, 404, 409 (ya está en ese estado / venta cerrada) |
| DELETE 🔒 | `/api/ventas/:id` | 200, 404, 409 (venta activa) |
| GET | `/api/inventario` (admite `?producto_id=1`) | 200 |
| GET | `/api/inventario/:id` | 200, 404 |
| GET | `/api/partners` | 200 |
| GET | `/api/partners/:id` | 200, 404 |
| POST 🔒 | `/api/partners` | 201, 400, 409 (CIF repetido) |
| PUT 🔒 | `/api/partners/:id` | 200, 404 |
| DELETE 🔒 | `/api/partners/:id` | 200, 404 |

Todas las rutas 🔒 además pueden dar **401** (no hay token), **403** (token incorrecto) y **503** (el servidor no tiene token configurado).

### Reglas de negocio

**Campos que se pueden modificar con PUT:**

| Recurso | Se puede cambiar | No se toca |
|---|---|---|
| Cliente | `razon_social`, `email`, `telefono`, `direccion` | `_id`, `nif`, `usuario_id` |
| Producto | Todo lo demás | `_id`, `sku` |
| Venta (`PUT /ventas/:id`) | `fecha_pago`, `fecha_envio`, `delegacion` (las decide la sede) | El resto |
| Partner | `nombre` | `id`, `cif` |

**Estados de la venta** (los del modelo): `BORRADOR` → `CONFIRMADA` → `ENTREGADA`, o bien `ANULADA`.
- Las ventas *activas* son las que están en `BORRADOR` o `CONFIRMADA`.
- `ENTREGADA` y `ANULADA` son estados cerrados: ya no se pueden cambiar.

**Al crear una venta:**
- Se calcula el `subtotal` de cada línea, la `base_imponible` (la suma de los subtotales) y el `total` (base + 21 % de IVA).
- Se **descuenta** el `stock_actual` de cada producto.
- Se apunta una **SALIDA** en el `inventario` por cada línea.

**Al anular una venta:**
- El stock **vuelve** a los productos.
- Se apunta una **ENTRADA** en el `inventario` por cada línea.

## Decisiones (para la defensa)

**¿Por qué `express.json()` y el logger van antes de las rutas?**
- Express ejecuta los `app.use` y las rutas **en el orden en que están escritos**. Si el logger estuviera después, las peticiones que ya ha respondido una ruta nunca llegarían a él.
- Sin `express.json()` delante, `req.body` sería `undefined`.
- El logger usa `res.on('finish')` porque se ejecuta **antes** que la ruta, y en ese momento todavía no se sabe el código final.
- El logger no cambia la respuesta: solo la mira y llama a `next()`.

**¿Por qué `readFileSync` y no `require()`?** `require()` guarda el fichero en una **caché**: lo lee una vez y, si se vuelve a pedir, devuelve lo que tiene en memoria aunque el JSON haya cambiado en disco. `fs.readFileSync` + `JSON.parse` lee siempre el contenido real del fichero.

**Escritura segura (`guardar`).**
- Primero se escribe `fichero.json.tmp` y luego se renombra encima del fichero bueno con `renameSync`.
- Si el programa falla a mitad de la escritura, solo queda roto el `.tmp` y el JSON original sigue intacto.
- El renombrado es de golpe: o está el fichero viejo o el nuevo, nunca uno a medias.

**Operaciones que tocan varios ficheros** (crear venta y cambiar estado). Para no dejar los datos a medias:
1. Primero se **comprueba todo**: que existan el cliente y los productos, que haya stock y que el estado sea válido. Si algo falla, se responde con un error **sin haber cambiado nada**.
2. Solo después se modifican los arrays y se guardan **todos los ficheros afectados en la misma operación**: `ventas.json`, `productos.json` e `inventario.json`.

(En MongoDB esto se resolvería con una *transacción*.)

**Ids que no se repiten.**
- Con `length + 1`, al borrar un elemento se repiten ids.
- Con `Math.max(...) + 1` también, si se borra el último.
- Por eso se guarda un `contadores.json` que **solo sube**: un id borrado no se vuelve a usar (prueba 49).

**`??` en vez de `||` en los PUT.** `||` trata el `0` como "no enviado", así que `"stock_actual": 0` no se guardaría. `??` solo se queda con el valor anterior si el campo no viene (`undefined` o `null`). Lo comprueba la prueba 33.

**DELETE con `some()`.** Para saber si hay dependencias activas basta con comprobar si *alguna* venta cumple la condición, por ejemplo:

```js
ventas.some(v => v.cliente_id === id && ESTADOS_ACTIVOS.includes(v.estado))
```

**Token.**
- Se comprueba en un middleware propio (`comprobarToken`) que se pone solo en las rutas que escriben.
- El token no está en el código ni en el repositorio: llega por la variable de entorno `API_TOKEN`. En el servidor viene de `/etc/api-rest.env`.

| Código | Significado |
|---|---|
| 401 | Falta la cabecera `Authorization: Bearer ...` (culpa del cliente) |
| 403 | La cabecera llega, pero el token es incorrecto; por ejemplo, un token antiguo después de cambiarlo |
| 503 | El servidor no tiene `API_TOKEN` configurado (culpa del servidor) |

## Registro de pruebas

Ejecutadas el 16/12/2026 con `pruebas.http`, en orden, a partir de los datos iniciales del repositorio.

| # | Prueba | Esperado | Obtenido |
|---|---|---|---|
| 1 | GET health | 200 | 200 `{"estado":"ok"}` |
| 2 | GET clientes | 200 | 200, los 3 clientes del JSON |
| 3 | GET cliente 2 | 200 | 200 Deportes Bilbao S.L. |
| 4 | GET cliente 99 | 404 | 404 `Cliente no encontrado` |
| 5 | GET productos | 200 | 200, los 5 productos del JSON |
| 6 | GET productos?tipo=Running | 200 | 200, DS-003 y DS-004 |
| 7 | GET producto 3 | 200 | 200 Zapatillas de running |
| 8 | GET producto por SKU DS-003 | 200 | 200 Zapatillas de running |
| 9 | GET producto por SKU XX-999 | 404 | 404 `Producto no encontrado` |
| 10 | GET ventas | 200 | 200, las 2 ventas del JSON |
| 11 | GET venta 1 | 200 | 200 |
| 12 | GET venta 99 | 404 | 404 `Venta no encontrada` |
| 13 | GET inventario?producto_id=1 | 200 | 200, 1 SALIDA de la venta 1 |
| 14 | GET movimiento 99 | 404 | 404 |
| 15 | GET partners | 200 | 200, los 2 partners del JSON |
| 16 | GET partner 99 | 404 | 404 |
| 17 | GET ruta inexistente | 404 | 404 HTML |
| 18 | POST sin token | 401 | 401 `Falta el token de acceso` |
| 19 | POST token incorrecto | 403 | 403 `Token no válido` |
| 20 | POST cliente | 201 | 201 `_id` 4 + email simulado en consola |
| 21 | POST cliente con NIF repetido | 409 | 409 |
| 22 | POST cliente sin NIF | 400 | 400 |
| 23 | POST producto DS-006 | 201 | 201 `_id` 6 |
| 24 | POST producto con SKU repetido | 409 | 409 |
| 25 | POST venta (4×DS-001, 2×DS-003) | 201 | 201 `_id` 3: base 238.96, total 289.14, estado BORRADOR. Stock DS-001 50→46 y DS-003 30→28. Inventario: SALIDAS 4 y 5 |
| 26 | POST venta, cliente 99 | 404 | 404 `Cliente no encontrado` |
| 27 | POST venta, producto 99 | 404 | 404 `Producto 99 no encontrado` |
| 28 | POST venta 1000×DS-005 | 409 | 409 `quedan 15`. No se crea nada |
| 29 | POST partner | 201 | 201 id 3 |
| 30 | POST partner con CIF repetido | 409 | 409 |
| 31 | PUT cliente 2 (intenta cambiar `_id`, NIF y comercial) | 200 | 200: cambia el teléfono; `_id`, NIF y `usuario_id` se mantienen |
| 32 | PUT cliente 99 | 404 | 404 |
| 33 | PUT producto 2 con stock 0 | 200 | 200 `stock_actual: 0` |
| 34 | PUT venta 1 (fecha_pago, fecha_envio) | 200 | 200 con las fechas |
| 35 | PUT venta 1 → CONFIRMADA | 200 | 200 |
| 36 | PUT venta 1 → CONFIRMADA otra vez | 409 | 409 `ya está en estado CONFIRMADA` |
| 37 | PUT venta 1 → ANULADA | 200 | 200. Stock DS-001 46→56 y DS-004 100→105. Inventario: ENTRADAS 6 y 7 |
| 38 | PUT venta anulada → BORRADOR | 409 | 409 `está ANULADA` |
| 39 | PUT estado `PAGADA` | 400 | 400 `Estado no válido` |
| 40 | PUT estado de la venta 99 | 404 | 404 |
| 41 | PUT partner 1 | 200 | 200 |
| 42 | DELETE cliente 4 (venta activa) | 409 | 409 |
| 43 | DELETE producto 3 (en una venta activa) | 409 | 409 |
| 44 | DELETE venta 3 (activa) | 409 | 409 |
| 45 | DELETE venta 1 (anulada) | 200 | 200 |
| 46 | DELETE cliente 2 | 200 | 200 |
| 47 | DELETE cliente 99 | 404 | 404 |
| 48 | DELETE partner 3 | 200 | 200 |
| 49 | POST partner después de borrar el 3 | 201, id 4 | 201 **id 4** (el 3 no se reutiliza) |
| 50 | Reiniciar el servidor y GET partner 4 / venta 3 | 200 | 200: los cambios sobreviven al reinicio |
| 51 | Arrancar sin `API_TOKEN` y hacer POST | 503 | 503 `El servidor no tiene token configurado` |

En consola, el logger muestra en **verde** los 2xx y en **rojo** los 4xx, con el método, la URL y el código.

> Las pruebas modifican los ficheros de `datos/`. Para repetirlas desde cero, recupera los JSON originales (`git checkout datos/`).
