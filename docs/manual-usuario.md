# Decasport ERP · Manual de usuario

Manual para comerciales y administración de la delegación. Explica la gestión de los **datos maestros**, las **transacciones** del ciclo de venta (oportunidad → presupuesto → seguimiento → pedido) y la **generación de informes**.

---

## Índice

1. [Acceso](#1-acceso)
2. [La pantalla principal](#2-la-pantalla-principal)
3. [Inicio: cuadro de mando](#3-inicio-cuadro-de-mando)
4. [Datos maestros](#4-datos-maestros)
5. [El ciclo de venta](#5-el-ciclo-de-venta)
6. [Oportunidades](#6-oportunidades)
7. [Presupuestos](#7-presupuestos)
8. [Seguimiento](#8-seguimiento)
9. [Pedidos](#9-pedidos)
10. [Agenda de visitas](#10-agenda-de-visitas)
11. [Informes](#11-informes)
12. [Actividad](#12-actividad)
13. [Configuración (administración)](#13-configuración-administración)
14. [Atajos de teclado y accesibilidad](#14-atajos-de-teclado-y-accesibilidad)
15. [Mensajes frecuentes](#15-mensajes-frecuentes)
16. [Glosario](#16-glosario)

---

## 1. Acceso

![Pantalla de acceso](img/login.png)

1. Escribe tu **usuario** y tu **contraseña** y pulsa **Entrar** (o la tecla Intro).
2. Si te equivocas, el aviso sale en rojo debajo de los campos. Al tercer fallo seguido el acceso se bloquea 30 segundos.
3. Debajo del botón se ve si la aplicación tiene conexión con el servidor:
   - **● API conectada** (verde): todo funciona.
   - **● API sin conexión** (rojo): puedes entrar y trabajar con oportunidades, presupuestos, seguimiento y agenda, pero no ver ni crear pedidos, clientes ni productos. Avisa a soporte.

Lo que ves dentro depende de tu **rol**:

| Rol | Qué ve |
|---|---|
| Comercial | Su cartera: sus oportunidades, presupuestos, seguimiento, agenda y pedidos. Clientes, partners, productos e informes de lo suyo |
| Administrador | Todo, de todos los comerciales, más Actividad y Configuración. Es el único que puede borrar clientes, partners y pedidos |
| Almacén | Pedidos (para marcarlos como entregados), productos e inventario |

Para salir pulsa **Cerrar sesión** (arriba a la derecha). La aplicación vuelve a la pantalla de acceso.

## 2. La pantalla principal

- **Cabecera**: logo, empresa y delegación a la izquierda; tu nombre, tu rol y *Cerrar sesión* a la derecha.
- **Menú lateral** (morado), por secciones:
  - *Ventas*: Inicio, Oportunidades, Presupuestos, Seguimiento, Pedidos, Agenda.
  - *Datos maestros*: Clientes, Partners, Productos, Inventario.
  - *Sistema*: Informes, Actividad, Configuración.
  - La pantalla abierta aparece en **negrita**. Las 9 primeras opciones se abren también con **Ctrl+1 … Ctrl+9**.
- **Zona central**: título de la pantalla y, a su derecha, los botones de acción. El botón morado es la acción principal.

Todas las listas funcionan igual:
- **Buscar**: filtra mientras escribes, en todas las columnas.
- Pulsa la **cabecera de una columna** para ordenar por ella.
- **Doble clic** o **Intro** sobre una fila abre o edita el registro.
- **F5** o **Actualizar** vuelve a cargar los datos. Además, cada pantalla se recarga sola al abrirla desde el menú.

## 3. Inicio: cuadro de mando

![Inicio](img/inicio.png)

- **Datos de la empresa**: logo, delegación, dirección, teléfono, email y CIF.
- **Indicadores**:
  - *Ventas del mes*: suma de los pedidos del mes, sin los anulados.
  - *Pedidos en curso*: en BORRADOR o CONFIRMADA.
  - *Poco stock*: productos con existencias iguales o inferiores al mínimo.
  - *Previsión ponderada*: suma de importe × probabilidad de las oportunidades abiertas.
  - *Presupuestos enviados*: esperando respuesta del cliente.
  - *Seguimientos hoy*: acciones programadas para hoy o ya vencidas.
- **Gráficos**:
  - *Embudo*: importe de las oportunidades abiertas en cada etapa.
  - *Ventas de los últimos 6 meses*.
  - Pasa el ratón por encima para ver los valores.
- **Avisos**: próximas acciones de seguimiento y productos por debajo del stock mínimo.

Un comercial ve sus propios datos; administración ve los de toda la delegación.

## 4. Datos maestros

Los datos maestros se guardan en el servidor (API). Son la base de todas las transacciones.

### 4.1 Clientes

![Clientes](img/clientes.png)

| Campo | Obligatorio | Notas |
|---|---|---|
| Razón social | Sí | Nombre fiscal del cliente |
| NIF | Sí | No puede repetirse. **No se puede cambiar después** |
| Email | No | Formato `nombre@dominio.es`. Hace falta para enviar presupuestos por email |
| Teléfono | No | Entre 9 y 15 cifras |
| Dirección | No | Sale en el presupuesto |
| Comercial | Automático | El cliente queda asignado al comercial que lo da de alta |

- **Nuevo** (Ctrl+N) abre la ficha vacía. **Editar** (o doble clic) abre la del cliente seleccionado.
- **Eliminar** (solo administración): no se puede borrar un cliente con pedidos en BORRADOR o CONFIRMADA.

### 4.2 Partners

![Partners](img/partners.png)

Clubes, gimnasios y colaboradores a los que se visita (ver [Agenda](#10-agenda-de-visitas)).
- **CIF**: obligatorio, no se repite y no se cambia después.
- **Nombre**: obligatorio.

### 4.3 Productos

![Productos](img/productos.png)

Catálogo de la delegación, ordenado por tipo: código (SKU), nombre, precio de venta y existencias. Es de consulta: los precios y el stock se mantienen en el servidor. Los productos aparecen al añadir líneas a presupuestos y pedidos.

### 4.4 Inventario

![Inventario](img/inventario.png)

Movimientos de stock: una **SALIDA** por cada línea de pedido creada y una **ENTRADA** por cada línea de pedido anulado. Lo genera el servidor solo; sirve para consultar por qué ha cambiado el stock de un producto.

## 5. El ciclo de venta

```
 OPORTUNIDAD ──▶ PRESUPUESTO ──▶ (aceptado) ──▶ PEDIDO
      │               │                            │
      └──────── SEGUIMIENTO (llamadas, emails, visitas, cambios de estado) ─┘
```

1. Aparece una posible venta → creas una **oportunidad** (cliente, qué quiere y cuánto se estima).
2. Le preparas una oferta → **crear presupuesto** desde la oportunidad. La oportunidad pasa sola a *PROPUESTA*.
3. Envías el presupuesto (email o HTML) y lo marcas *ENVIADO*. Apuntas en **seguimiento** las llamadas y visitas, con la próxima acción.
4. El cliente acepta → marcas el presupuesto *ACEPTADO*. La oportunidad pasa a *NEGOCIACION*.
5. **Convertir en pedido** → se crea el pedido en el servidor, se descuenta el stock, el presupuesto queda *PEDIDO* y la oportunidad *GANADA*.

También se puede crear un **pedido directo** sin oportunidad ni presupuesto (venta de mostrador o reposición), desde Pedidos → *Nuevo pedido*.

Cada cambio de etapa o de estado queda anotado solo en el seguimiento (tipo *SISTEMA*), así se ve la historia completa de cada venta.

## 6. Oportunidades

![Oportunidades en kanban](img/oportunidades.png)

### 6.1 Vistas

- **Kanban** (por defecto): una columna por etapa con el número de oportunidades y su importe. Cada tarjeta muestra título, cliente, importe, estrellas de probabilidad (★ hasta 39 %, ★★ hasta 74 %, ★★★ desde 75 %), comercial, cierre previsto y nº de pedido si se ganó.
  - **Arrastra una tarjeta** a otra columna para cambiar su etapa.
  - **Clic** selecciona la tarjeta y **doble clic** (o Intro) la abre.
- **Lista**: la misma información en tabla, con buscador y orden por columnas.
- **Solo abiertas**: oculta las ganadas y perdidas. En kanban se siguen viendo las cerradas en los últimos 30 días.
- Abajo: oportunidades abiertas, cartera (suma de importes), previsión ponderada y tasa de éxito (ganadas / cerradas).

### 6.2 Alta y edición

**Nueva** (Ctrl+N):

| Campo | Notas |
|---|---|
| Cliente | De la lista de clientes. No se cambia después |
| Título | Qué se quiere vender: «Equipación club», «Material torneo»… |
| Comercial | El tuyo. Administración puede asignarla a otro |
| Importe estimado | En euros, con coma: `1250,00` |
| Probabilidad % | De 0 a 100, en pasos de 5 |
| Cierre previsto | No puede ser anterior a hoy |
| Notas | Libre |

Una oportunidad GANADA o PERDIDA ya no se puede editar.

### 6.3 Etapas

| Etapa | Significado | Cómo se llega |
|---|---|---|
| NUEVA | Acaba de aparecer | Al crearla |
| CUALIFICADA | Interés y presupuesto comprobados | A mano (botón o arrastrar) |
| PROPUESTA | Tiene presupuesto | **Sola**, al crear el primer presupuesto |
| NEGOCIACION | El cliente ha aceptado un presupuesto | **Sola**, al marcarlo ACEPTADO (o a mano) |
| GANADA | Se ha convertido en pedido | **Solo** al convertir un presupuesto en pedido. No se elige a mano |
| PERDIDA | El cliente no compra | A mano, con confirmación. No se puede reabrir |

### 6.4 Otros botones

- **Crear presupuesto**: abre un presupuesto nuevo con el cliente y el comercial de la oportunidad.
- **Seguimiento**: abre el historial de esa oportunidad.
- **Eliminar** (solo administración): no se puede si ya tiene presupuestos. En ese caso, márcala PERDIDA.

## 7. Presupuestos

![Presupuestos](img/presupuestos.png)

### 7.1 Crear un presupuesto

Desde una oportunidad (**Crear presupuesto**) o suelto (**Nuevo**, Ctrl+N).

![Ficha de presupuesto](img/ficha-presupuesto.png)

1. Arriba, la **barra de estados** muestra en qué punto está (BORRADOR › ENVIADO › ACEPTADO › PEDIDO).
2. Revisa cliente, comercial, delegación y **válido hasta** (por defecto, 30 días).
3. **Añadir producto** (Alt+D): elige el producto (se ve precio y stock) y la cantidad. Si ya estaba en la lista, se suman las cantidades.
   - **Cambiar cantidad** (Alt+R) y **Quitar línea** (Alt+Q) actúan sobre la línea seleccionada.
   - Si pides más de lo que hay en stock, la aplicación avisa: se puede presupuestar, pero habrá que reponer antes del pedido.
4. Abajo se calculan **base imponible, IVA (21 %) y total**. Cada línea es precio × cantidad.
5. **Guardar** (Ctrl+S). Solo se puede modificar mientras está en BORRADOR. **Volver** (Esc) regresa a la lista sin guardar.

El precio de cada línea es el del catálogo en el momento de presupuestar.

### 7.2 Estados

| Estado | Puede pasar a | Notas |
|---|---|---|
| BORRADOR | ENVIADO | Editable y se puede borrar |
| ENVIADO | ACEPTADO, RECHAZADO, BORRADOR | Esperando respuesta del cliente |
| ACEPTADO | (Convertir en pedido) | La oportunidad pasa a NEGOCIACION |
| RECHAZADO | BORRADOR | Para rehacerlo |
| CADUCADO | BORRADOR | Ha pasado la fecha de validez |
| PEDIDO | — | Ya generó su pedido (columna *Pedido*) |

Usa **Cambiar estado**: solo ofrece los estados permitidos.

### 7.3 Enviar al cliente

- **Enviar por email**: abre tu programa de correo con el email del cliente, el asunto y el detalle del presupuesto (líneas, base y total con IVA). Si estaba en BORRADOR, pregunta si lo marca como ENVIADO. Si el equipo no tiene programa de correo, el texto se copia al portapapeles.
- **Exportar HTML**: guarda el presupuesto con los datos de la empresa y del cliente, listo para imprimir o adjuntar en PDF (desde el navegador: Imprimir → Guardar como PDF).

### 7.4 Convertir en pedido

Selecciona un presupuesto **ACEPTADO** y pulsa **Convertir en pedido**:
- Se pide confirmación con el total. Si algún precio del catálogo ha cambiado desde que se hizo el presupuesto, se avisa (el pedido sale con el precio actual).
- La aplicación envía el pedido al servidor. Si no hay stock suficiente, el servidor lo rechaza y **no se cambia nada**.
- Si todo va bien: el presupuesto pasa a PEDIDO con su número de pedido, la oportunidad queda GANADA (100 %) y se anota en el seguimiento.

## 8. Seguimiento

![Seguimiento](img/seguimiento.png)

Historial de lo que se ha hecho con cada oportunidad y recordatorio de lo que queda por hacer.

- **Filtros**: por oportunidad, *Solo pendientes*, *Ocultar automáticos* (oculta los apuntes SISTEMA) y buscador.
- **Nueva acción** (Ctrl+N):
  - Oportunidad (obligatoria) y presupuesto (opcional).
  - Tipo: LLAMADA, EMAIL, VISITA, REUNION o NOTA.
  - *Qué se ha hecho* (obligatorio).
  - *Próxima acción* y *Programar recordatorio* con su fecha (no puede ser pasada).
- **Estado** de cada fila: *Hecha*, *Pendiente*, *Hoy* o *Vencida*. Abajo, en rojo, cuántas tienes para hoy o vencidas. También salen en Inicio.
- **Marcar hecha**: cierra el recordatorio seleccionado.

## 9. Pedidos

![Pedidos](img/pedidos.png)

Los pedidos se guardan en el servidor. La lista muestra número, fecha, cliente, comercial, delegación, total, estado y fechas de envío y pago.

### 9.1 Nuevo pedido directo

![Nuevo pedido](img/ficha-pedido-nuevo.png)

1. **Nuevo pedido** (Ctrl+N). La fecha del pedido es la del día.
2. Elige el **cliente**. El comercial es el tuyo; administración puede elegir otro.
3. Revisa la **delegación**. Las **fechas de envío y pago** son opcionales (formato AAAA-MM-DD).
4. Añade las líneas como en el presupuesto. Aquí **no** se puede pedir más de lo que hay en stock.
5. **Confirmar pedido** muestra el **resumen**: fecha, cliente, comercial, delegación, líneas (código, producto, cantidad, precio, subtotal), base, IVA y total. Pulsa *Aceptar* para crearlo.
6. El servidor devuelve el **nº de pedido**, descuenta el stock y anota la salida en el inventario.

### 9.2 Consultar y modificar

![Pedido](img/ficha-pedido.png)

**Abrir** (o doble clic) muestra el pedido con su barra de estados y sus líneas. Cliente, comercial y líneas ya no se cambian. Las fechas de envío y pago y la delegación sí: **Guardar fechas**.

### 9.3 Estados

| Estado | Significado |
|---|---|
| BORRADOR | Recién creado |
| CONFIRMADA | Confirmado con el cliente |
| ENTREGADA | Entregado. Ya no se puede cambiar |
| ANULADA | Anulado: el stock vuelve al almacén. Ya no se puede cambiar |

**Cambiar estado** ofrece solo los estados posibles. Anular pide confirmación. Almacén solo puede marcar ENTREGADA.

**Eliminar** (solo administración): únicamente pedidos ENTREGADOS o ANULADOS. Un pedido en curso hay que anularlo antes, para que devuelva el stock.

## 10. Agenda de visitas

![Agenda](img/agenda.png)

- **Nueva visita** (Ctrl+N):
  - Fecha (no anterior a hoy) y hora, en tramos de 15 minutos de 07:00 a 21:00.
  - Partner y comercial.
  - Notas.
- No se puede dar a un comercial dos visitas a la misma hora, ni programar una visita en el pasado.
- **Editar** y **Eliminar** sobre la visita seleccionada.
- **Ver pasadas** muestra también las visitas ya hechas. Por defecto solo salen las próximas, ordenadas por fecha y hora.

## 11. Informes

![Informes](img/informes.png)

1. Elige el **informe** y el rango **Desde / Hasta**, y pulsa **Generar**. Al cambiar de informe se genera solo.

| Informe | Qué muestra |
|---|---|
| Ventas por comercial | Nº de pedidos, unidades e importe de cada comercial |
| Ventas por cliente | Lo mismo, por cliente, de mayor a menor |
| Ventas por producto | Veces vendido, unidades e importe (sin IVA) por producto |
| Ventas por mes | Evolución mensual |
| Embudo de oportunidades | Nº e importe estimado de las oportunidades creadas en el periodo, por etapa |
| Presupuestos por estado | Nº, unidades e importe de los presupuestos del periodo, por estado |

2. A la derecha, un **gráfico de barras** con los 12 primeros conceptos. Abajo, los totales.
3. **Exportar CSV**: fichero que se abre con Excel (separador `;` e importes con coma decimal).
4. **Exportar HTML**: página con la cabecera de la empresa, el periodo, quién lo generó y barras, lista para imprimir.

Los pedidos anulados no cuentan en las ventas. Un comercial solo ve sus datos (el pie indica «solo tus datos»).

## 12. Actividad

![Actividad](img/actividad.png)

*Solo administración.* Cada acción importante queda anotada con fecha, hora y usuario en un fichero de texto (`actividad.log`):
- inicios y cierres de sesión, e intentos fallidos;
- altas, cambios y bajas;
- pedidos y cambios de estado;
- exportaciones y copias de seguridad.

La lista muestra lo más reciente arriba y tiene buscador. **Exportar a HTML** guarda el registro como página web.

## 13. Configuración (administración)

![Configuración](img/configuracion.png)

| Pestaña | Para qué |
|---|---|
| Empresa | Nombre, delegación, dirección, teléfono, email y CIF. Se usan en la cabecera, Inicio, presupuestos e informes |
| Usuarios y roles | Alta y edición de usuarios (rol, delegación, email, activo) y cambio de contraseña. Ver aviso abajo |
| Conexión | URL del servidor (con `/api`) y token. **Probar conexión** comprueba que responde |
| Copias de seguridad | Crear y restaurar copias de los datos locales. Ver el manual de soporte |

![Usuarios y roles](img/config-usuarios.png)

> **Aviso:** el servidor no gestiona usuarios, así que los usuarios están en la memoria de la aplicación. Las altas y los cambios de contraseña hechos aquí duran hasta cerrar la aplicación.

## 14. Atajos de teclado y accesibilidad

| Teclas | Acción |
|---|---|
| Ctrl+1 … Ctrl+9 | Abrir las 9 primeras opciones del menú |
| Ctrl+N | Nuevo (en la pantalla abierta) |
| F5 | Actualizar |
| Intro / doble clic | Abrir o editar la fila (o tarjeta) seleccionada |
| Ctrl+S | Guardar el presupuesto |
| Esc | Volver desde una ficha |
| Alt + letra subrayada | Pulsar ese botón (p. ej. Alt+N = Nuevo) |
| Tab / Mayús+Tab | Pasar de un campo a otro |

- Todos los botones tienen una **ayuda emergente** al pasar el ratón, con su atajo.
- Las etiquetas de los formularios están asociadas a su campo, y los gráficos y la barra de estados tienen una descripción para lectores de pantalla.
- Los errores se explican en texto (no solo con color) e indican qué hacer.
- Las acciones que no se pueden deshacer piden confirmación: anular, borrar o marcar como perdida.

## 15. Mensajes frecuentes

| Mensaje | Qué hacer |
|---|---|
| Selecciona una fila / una tarjeta | Pulsa primero sobre el registro |
| No hay clientes cargados | No hay conexión con el servidor: avisa a soporte |
| No hay stock suficiente de … (quedan N) | Reduce la cantidad o espera a que se reponga |
| Solo un presupuesto ACEPTADO se convierte en pedido | Cambia antes el estado del presupuesto |
| Una oportunidad se gana al convertir un presupuesto aceptado en pedido | No se puede poner GANADA a mano |
| La oportunidad tiene presupuestos: márcala como PERDIDA | No se borra para no perder el historial |
| El pedido está … anúlalo antes de eliminarlo | Cambia el estado a ANULADA |
| No tienes permiso. Revisa el token | Avisa a administración: falta el token del servidor |
| El cliente no tiene email | Añade el email en Clientes |

## 16. Glosario

| Término | Significado |
|---|---|
| Oportunidad | Venta posible que aún no se ha cerrado |
| Cartera | Suma de los importes de las oportunidades abiertas |
| Previsión ponderada | Importe × probabilidad: lo que se espera vender de verdad |
| Presupuesto | Oferta con productos, cantidades y precios para un cliente |
| Pedido | Venta confirmada. Descuenta stock en el servidor |
| Seguimiento | Historial de acciones comerciales y recordatorios |
| Partner | Club, gimnasio o colaborador al que se visita |
| SKU | Código del producto (DS-001…) |
| Base imponible | Importe sin IVA |
| API | Servidor que guarda clientes, productos, inventario y pedidos |
