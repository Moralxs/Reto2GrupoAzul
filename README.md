# DecaSport · Reto 2 (Grupo Azul)

Aplicación de escritorio en Java Swing (JFrame) que trabaja contra una API REST en Node/Express, que a su vez usa MongoDB.

```
java-ui (Swing)  ──HTTP/JSON──>  API (Express, puerto 5086)  ──>  MongoDB «decasport»
```

## Estructura

| Carpeta | Contenido |
|---|---|
| `database/decasport_mongodb.js` | Crea la base de datos `decasport`: colecciones, validadores, índices, roles y usuarios de prueba |
| `API/` | API REST (`api.js`, `db.js`, `seguridad.js`, `correo.js`) |
| `java-ui/` | Aplicación Swing (proyecto Maven, Java 21) |

## Puesta en marcha

1. **Base de datos** (una vez):
   ```
   mongosh --file database/decasport_mongodb.js
   ```
2. **API**:
   ```
   cd API
   npm install
   cp .env.example .env      # y ajusta MONGODB_URI y el SMTP si hace falta
   npm start
   ```
3. **Aplicación**: abre `java-ui` como proyecto Maven (Eclipse: *Import › Existing Maven Project*) y ejecuta `interfaz.PaginaInicio`.
   Si la API no está en `http://127.0.0.1:5086/api`, arranca con `-Ddecasport.api=http://host:puerto/api`.

## Flujo de pantallas

Registro → Inicio de sesión → Menú (Agenda, Partners, Pedidos, Enviar a delegación, Alta, Gestión y Catálogo).

| Pantalla | Colección | Qué hace |
|---|---|---|
| Registro | `usuarios`, `clientes` | Crea un usuario CLIENTE (rol_id 6) y su ficha de cliente |
| Inicio de sesión | `usuarios` | Comprueba la contraseña con scrypt y que el usuario esté activo |
| Agenda | `reuniones` (nueva, la crea la API) | Agendar reuniones con partners |
| Partners | `partners` | Listado de id, CIF y nombre |
| Catálogo | `productos` | Artículos con precio y stock; «Añadir al pedido» |
| Pedidos | `ventas` | Carrito; al confirmar crea la venta CONFIRMADA con sus líneas |
| Enviar a delegación | — | Exporta en JSON los cambios de la sesión (se guarda en `API/exportaciones/`) y envía un correo de aviso |
| Alta *(solo ADMIN)* | `usuarios`, `roles` | Alta de usuarios con rol |
| Gestión *(solo ADMIN)* | `usuarios`, `ventas`, `partners` | Alta, Baja (eliminar usuarios) y GET de pedidos y partners |

## Endpoints de la API

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/registro` | `{username, password, razon_social, nif}` |
| POST | `/api/login` | `{username, password}` |
| GET | `/api/roles` | Roles |
| GET / POST | `/api/usuarios` | Listar / crear `{username, password, rol_id, activo, cliente_id?}` |
| DELETE | `/api/usuarios/:id` | Baja de un usuario |
| GET | `/api/clientes` | Clientes |
| GET | `/api/partners` | Partners |
| GET | `/api/productos` | Catálogo |
| GET / POST | `/api/ventas` | Pedidos (`?cliente_id=` para filtrar) / crear `{cliente_id, usuario_id, lineas:[{producto_id, cantidad}]}` |
| GET / POST | `/api/reuniones` | Agenda / crear `{partner_id, usuario_id, fecha, asunto}` |
| POST | `/api/delegacion` | Guarda el JSON de cambios y envía el correo |

## Decisiones provisionales

- Quien se registra recibe el rol CLIENTE.
- Alta y Gestión solo aparecen para usuarios ADMIN.
- El total de la venta aplica un IVA del 21 % (`IVA` en `.env`).
- El correo solo se envía si `SMTP_HOST` está configurado en `API/.env`; si no, el JSON se guarda igualmente.
- Confirmar un pedido no descuenta stock ni genera movimientos en `inventario`.
