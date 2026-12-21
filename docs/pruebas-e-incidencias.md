# Decasport ERP · Pruebas funcionales e incidencias

Pruebas ejecutadas el **21/12/2026** con:
- la aplicación de escritorio (rama `feature/erp-java`);
- la API de la rama `feature/api-rest-json`, ejecutada en local (`127.0.0.1:3999`) con sus datos iniciales;
- OpenJDK 21.0.12 y Node 24.22.3.

Las pruebas de interfaz se hicieron sobre la propia ventana: login escribiendo en los campos, navegación con los botones del menú y capturas de cada pantalla (`docs/img/`). Las del flujo de negocio se ejecutaron llamando a las mismas clases que usa la interfaz (`erp.Erp`, `api.ApiClient`).

## 1. Casos de uso

### 1.1 Acceso y seguridad

| # | Caso | Pasos | Esperado | Obtenido |
|---|---|---|---|---|
| A1 | Login correcto | `admin` / `Admin2026!` | Abre la ventana principal con menú completo | ✔ Menú: Ventas, Datos maestros y Sistema (13 opciones) |
| A2 | Login comercial | `iker` / `Iker2026!` | Sin Actividad ni Configuración | ✔ 11 opciones: no aparecen Actividad ni Configuración |
| A3 | Contraseña incorrecta | `iker` / `mala` | Aviso en la ventana y se queda en el acceso | ✔ «Usuario o contraseña incorrectos (intento 1 de 3)» en rojo |
| A4 | Bloqueo | 3 fallos seguidos | Bloqueo de 30 s | ✔ 3.º: «…Acceso bloqueado 30 s»; 4.º: «Demasiados intentos. Espera 30 s.» |
| A5 | Usuario inexistente | `noexiste` | Mismo mensaje que con contraseña mal (no da pistas) | ✔ |
| A6 | Contraseña débil | Alta con `corta` | Rechazo | ✔ «La contraseña necesita al menos 8 caracteres, con letras y números.» |
| A7 | Alta de usuario | `ane`, rol Almacén, `Almacen2026` | Se crea con hash, id 4 | ✔ id 4, hash guardado, no aparece como comercial |
| A8 | Quitar el último admin | Cambiar `admin` a Comercial | Rechazo | ✔ «Tiene que quedar al menos un administrador activo.» |
| A9 | Registro de accesos | Ver `actividad.log` tras A1 y A3 | Línea por acceso, también los fallidos | ✔ `…;Administración;Inicio de sesión (Administrador)` y `…;iker;Intento de acceso fallido` |
| A10 | Prueba de arranque | Abrir con la API encendida | «● API conectada» en verde | ✔ |

### 1.2 Ciclo de venta (transacción completa)

| # | Caso | Esperado | Obtenido |
|---|---|---|---|
| V1 | Crear oportunidad «Equipación club» (cliente 2, 500 €, 30 %) | Etapa NUEVA y apunte SISTEMA en seguimiento | ✔ |
| V2 | Crear presupuesto con 4 × DS-001 y 2 × DS-003 | Base 238,96 €, total 289,14 €. La oportunidad pasa a PROPUESTA | ✔ |
| V3 | Convertir en pedido un presupuesto en BORRADOR | Rechazo | ✔ «Solo un presupuesto ACEPTADO se convierte en pedido.» |
| V4 | BORRADOR → ENVIADO → ACEPTADO | Estados válidos. La oportunidad pasa a NEGOCIACION | ✔ |
| V5 | Convertir en pedido (ACEPTADO) | `POST /api/ventas` → 201 | ✔ Pedido nº 3, total de la API **289,14 €** (igual que el presupuesto) |
| V6 | Estado tras convertir | Presupuesto PEDIDO con venta 3; oportunidad GANADA, 100 %, venta_id 3 | ✔ |
| V7 | Stock tras el pedido | DS-001 50 → 46 | ✔ |
| V8 | Fechas del pedido (`PUT /api/ventas/3`) | fecha_envio = 2026-12-23 | ✔ |
| V9 | Pedido sin stock (1000 × DS-005) | 409, no se crea nada | ✔ «No hay stock suficiente de DS-005 (quedan 15)» |
| V10 | Anular el pedido 3 | Vuelve el stock | ✔ DS-001 46 → 50 |
| V11 | Historial | 5 apuntes automáticos: creación, presupuesto, enviado, aceptado y pedido | ✔ |
| V12 | Comercial ve solo lo suyo | Iker no ve la oportunidad de Leire | ✔ Kanban de Iker sin «Equipación montaña» (de Leire) |

### 1.3 Datos maestros, informes y copias

| # | Caso | Esperado | Obtenido |
|---|---|---|---|
| D1 | Listar clientes | Ids reales 1–4 (antes llegaban a 0) | ✔ `[1, 2, 3, 4]` |
| D2 | Alta de cliente | 201 con `usuario_id` del comercial | ✔ id 5, usuario 1 |
| D3 | Importes de pedidos | 332,57 € y 192,39 € | ✔ (antes se mostraban 3,32 € y 1,92 €) |
| I1 | Inicio: ventas del mes | 332,57 + 192,39 = 524,96 € | ✔ |
| I2 | Informe ventas por comercial (Iker) | 2 pedidos, 17 unidades, 524,96 €, «solo tus datos» | ✔ |
| I3 | Embudo en Inicio con datos de prueba | Barras por etapa | ✔ NUEVA 1.200 €, CUALIFICADA 2.400 €, NEGOCIACION 600 € |
| C1 | Crear copia | `.zip` con fecha y comprobado | ✔ 8 ficheros |
| C2 | Restaurar tras vaciar `oportunidades.json` | Vuelve el contenido y se guarda una copia previa | ✔ Contenido idéntico, previa `antes-de-restaurar-….zip` |
| E1 | `mvn clean package` | `target/decasport-erp.jar` | ✔ 2,8 MB |
| E2 | `java -jar decasport-erp.jar` | Abre el acceso sin errores | ✔ Sin salida de error |

## 2. Incidencias encontradas y corregidas

| # | Incidencia | Causa | Solución |
|---|---|---|---|
| 1 | Todos los clientes, pedidos y movimientos tenían id 0: editar y borrar fallaban, y los pedidos mostraban el cliente equivocado | La API usa `_id` y los modelos Java leían `id` | `@JsonProperty("_id")` en `Cliente`, `Venta`, `LineaVenta` e `Inventario` |
| 2 | Los importes salían divididos entre 100 (332,57 € → 3,32 €) | La API manda euros con decimales y la app esperaba céntimos (`long`) | Importes como `BigDecimal` y `Dinero.formatear(BigDecimal)` |
| 3 | La app no conectaba nunca con la configuración por defecto | La URL por defecto no llevaba `/api` | `ApiClient.URL_POR_DEFECTO = http://localhost:3000/api` |
| 4 | Alta de cliente → 400 «Faltan campos obligatorios» | No se enviaba `usuario_id` | `Cliente` incluye `usuario_id` (el comercial de la sesión) |
| 5 | La ficha de pedido era una maqueta (datos fijos, «Confirmar» sin función) | Pendiente de conectar | Ficha real con `POST /api/ventas`, líneas, resumen y fechas |
| 6 | El login dejaba entrar con cualquier usuario y contraseña | Validación provisional | Usuarios en memoria con hash PBKDF2, bloqueo tras 3 fallos y permisos por rol |
| 7 | Al abrir Inicio saltaba `NullPointerException` | `Grafico` y `BarraEstados` heredan de `JComponent`, que no trae `AccessibleContext` | `getAccessibleContext()` propio en ambos |
| 8 | El kanban se salía de la pantalla (scroll horizontal) | El panel no se ajustaba al ancho visible | `Kanban implements Scrollable` con `getScrollableTracksViewportWidth() = true` |
| 9 | En Pedidos, la barra de botones tapaba el título | Demasiados controles en la cabecera | Buscador, Actualizar y Eliminar pasan a una fila propia |
| 10 | Los campos de solo lectura casi no se leían (gris claro) | Colores por defecto de Swing para campos desactivados | Gris oscuro `#4A4A4A` en `UI.instalar()` |
| 11 | La agenda se perdía al cerrar | Las citas estaban solo en memoria | `Almacen` → `~/.decasport/erp/agenda.json` |
| 12 | Configuración: empresa, copia y prueba de conexión no hacían nada | Botones sin conectar | `ConfiguracionPanel` con datos guardados, copias y prueba real |

## 3. Pendiente / limitaciones conocidas

- Los usuarios viven en memoria: lo creado desde Configuración se pierde al cerrar (la API no tiene endpoint de usuarios).
- «Enviar por email» abre el gestor de correo con el texto. `mailto:` no permite adjuntos: el HTML del presupuesto se adjunta a mano.
- No se ha probado contra el servidor real (estaba apagado). Las pruebas se hicieron con la misma API ejecutada en local.
