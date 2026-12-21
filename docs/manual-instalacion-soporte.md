# Decasport ERP · Manual de instalación y soporte

Dirigido al **departamento de soporte informático** del cliente. Explica qué hay que instalar, cómo se configura, dónde guarda los datos la aplicación, cómo se hacen copias y cómo resolver las incidencias habituales.

Versión de la aplicación: 1.0 (rama `feature/erp-java`) · Última verificación: 21/12/2026

---

## 1. Arquitectura

```
┌──────────────────────────┐        HTTP (JSON)        ┌──────────────────────────┐
│ Decasport ERP (escritorio)│ ───────────────────────▶ │ API REST (Node + Express)│
│ Java 21 + Swing           │   GET / POST / PUT / DEL │ /api/clientes, /ventas…  │
│                           │ ◀─────────────────────── │ datos/*.json             │
└────────────┬─────────────┘                           └──────────────────────────┘
             │ ficheros locales
             ▼
   ~/.decasport/ (oportunidades, presupuestos, seguimiento, agenda, configuración, registro)
```

| Capa | Qué guarda | Dónde |
|---|---|---|
| API REST | Clientes, partners, productos, inventario y **pedidos** | Servidor, carpeta `datos/` de la API |
| Aplicación (local) | Oportunidades, presupuestos, seguimiento, agenda, datos de empresa, conexión y registro de actividad | Carpeta `.decasport` del usuario |
| Aplicación (memoria) | Usuarios, roles y contraseñas (la API no tiene usuarios) | Dentro de la aplicación |

El único dato del ciclo comercial que se envía a la API es el **pedido** (`POST /api/ventas`). La API descuenta el stock y anota la salida en el inventario.

## 2. Requisitos

| Componente | Versión mínima | Comprobado con |
|---|---|---|
| Java (JDK o JRE) | 21 | OpenJDK 21.0.12 |
| Maven (solo para compilar) | 3.9 | Maven 3.9.9 |
| Node.js (servidor de la API) | 20.6 (por `--env-file-if-exists`) | Node 24.22.3 |
| Sistema operativo | Windows 10/11, Linux o macOS con escritorio | Linux (WSL2 con escritorio) |
| Pantalla | 1280 × 800 recomendado (mínimo 960 × 620) | 1280 × 800 |

## 3. Instalación de la API REST

> Si la API ya está instalada en el servidor (servicio `api-rest`), sigue en el apartado 4.

1. Copia la carpeta `API/` del repositorio en el servidor (en producción: `/opt/api`).
2. Instala las dependencias:
   ```bash
   cd /opt/api
   npm install
   ```
3. Crea el fichero de entorno con el token. **El token no va en el código ni en el repositorio.**
   ```bash
   cp .env.example .env        # en local
   # en el servidor el fichero es /etc/api-rest.env (root:root, chmod 600)
   ```
   | Variable | Para qué | Por defecto |
   |---|---|---|
   | `API_TOKEN` | Token de las rutas que escriben (POST, PUT, DELETE) | sin token, la API responde 503 al escribir |
   | `API_HOST` | IP en la que escucha | `127.0.0.1` (NGINX la publica hacia fuera) |
   | `API_PORT` | Puerto | `3000` |
4. Arranca desde la carpeta de la API (las rutas a `datos/` son relativas):
   ```bash
   npm start
   ```
5. Comprueba que responde:
   ```bash
   curl http://127.0.0.1:3000/api/health      # {"estado":"ok"}
   ```

Los detalles de los endpoints y las pruebas de la API están en `API/README.md`.

## 4. Instalación de la aplicación de escritorio

### 4.1 Compilar el ejecutable

En un equipo con Maven:

```bash
cd java-ui
mvn clean package
```

Se genera `java-ui/target/decasport-erp.jar`. Incluye todo lo necesario: basta con Java 21 en los puestos.

### 4.2 Instalar en cada puesto

1. Instala Java 21 y comprueba la versión con `java -version`.
2. Copia `decasport-erp.jar` en una carpeta del equipo, por ejemplo `C:\Decasport\` o `/opt/decasport/`.
3. Arranca con doble clic sobre el `.jar` o desde una terminal:
   ```bash
   java -jar decasport-erp.jar
   ```
4. Acceso directo en Windows: destino `javaw -jar "C:\Decasport\decasport-erp.jar"`. Con `javaw` no se abre ninguna consola.

### 4.3 Primera configuración (como administrador)

1. Entra con el usuario **admin** (contraseña inicial `Admin2026!`).
2. En la pantalla de acceso, debajo de *Entrar*, se ve el estado de la API: ● verde = conectada, ● rojo = sin conexión. Es la **prueba de arranque**.
3. Ve a **Configuración → Conexión**:
   - URL de la API **con** `/api` al final, por ejemplo `http://192.168.1.50/api` (o `http://localhost:3000/api` si la API está en el mismo equipo).
   - Token: el mismo valor que `API_TOKEN` en el servidor. Sin token se puede consultar, pero no crear pedidos ni clientes.
   - Pulsa **Guardar conexión** y después **Probar conexión**.
4. **Configuración → Empresa**: nombre, delegación, dirección, teléfono, email y CIF. Salen en la cabecera, en Inicio, en los presupuestos y en los informes.
5. **Configuración → Usuarios y roles**: cambia las contraseñas iniciales (ver 5.1).

## 5. Usuarios, roles y permisos

### 5.1 Usuarios iniciales

| Usuario | Contraseña inicial | Rol | Id (usuario_id en la API) |
|---|---|---|---|
| `admin` | `Admin2026!` | Administrador | 3 |
| `iker` | `Iker2026!` | Comercial | 1 |
| `leire` | `Leire2026!` | Comercial | 2 |

- Las contraseñas no se guardan en claro: la aplicación guarda una sal y un hash PBKDF2-SHA256 (120 000 iteraciones) y compara en memoria en tiempo constante.
- Tras **3 intentos fallidos** el acceso se bloquea **30 segundos**. Los intentos fallidos quedan en el registro de actividad.
- Una contraseña nueva necesita **8 caracteres como mínimo, con letras y números**.
- La API no tiene endpoint de usuarios, así que **los usuarios viven en memoria**: las altas y los cambios de contraseña hechos desde Configuración duran hasta cerrar la aplicación. Para que un cambio sea permanente hay que modificar `erp/Usuarios.java` y volver a compilar.
- Siempre tiene que quedar al menos un administrador activo: la aplicación no deja quitar el último.

### 5.2 Roles

| Permiso | Administrador | Comercial | Almacén |
|---|:-:|:-:|:-:|
| Oportunidades, presupuestos, seguimiento, agenda | ✔ (todas) | ✔ (solo las suyas) | — |
| Crear pedidos | ✔ | ✔ (los suyos) | — |
| Cambiar estado de pedidos | ✔ | ✔ | solo a ENTREGADA |
| Clientes y partners (alta y edición) | ✔ | ✔ | — |
| Borrar clientes, partners y pedidos | ✔ | — | — |
| Productos e inventario (consulta) | ✔ | ✔ | ✔ |
| Informes | ✔ (todo) | ✔ (lo suyo) | — |
| Actividad y Configuración | ✔ | — | — |

## 6. Ficheros de la aplicación

Todo está en la carpeta personal del usuario del sistema: `C:\Users\<usuario>\.decasport\` en Windows o `~/.decasport/` en Linux/macOS.

| Fichero | Contenido |
|---|---|
| `config.properties` | URL de la API, **token** y datos de empresa. Contiene el token: no lo compartas. |
| `actividad.log` | Registro de uso en texto plano: `fecha;usuario;acción`, una línea por acción |
| `erp/oportunidades.json` | Oportunidades |
| `erp/presupuestos.json` | Presupuestos con sus líneas |
| `erp/seguimiento.json` | Llamadas, emails, visitas y cambios de estado automáticos |
| `erp/agenda.json` | Visitas programadas |
| `erp/*.json.id` | Último número usado de cada lista (los números borrados no se reutilizan) |
| `copias/` | Copias automáticas que se guardan antes de cada restauración |

Los JSON se escriben primero en un `.tmp` y después se renombran, para que un corte de luz no deje un fichero a medias.

## 7. Copias de seguridad

**Configuración → Copias de seguridad** (solo administrador):

- **Crear copia**: genera `decasport-copia-AAAAMMDD-HHMMSS.zip` con todo lo del apartado 6, en la carpeta que elijas, y lo **comprueba** leyéndolo después de escribirlo. Guárdalo fuera del equipo (regla 3-2-1: 3 copias, 2 soportes, 1 fuera).
- **Restaurar copia**: muestra qué ficheros contiene la copia y pide confirmación. Antes de sustituir nada, guarda automáticamente lo que hay ahora en `.decasport/copias/antes-de-restaurar-….zip`.
- Clientes, productos y pedidos **no** están en esta copia: están en el servidor de la API y se copian allí (`/opt/api/datos`).

Frecuencia recomendada: una copia al final de cada jornada, antes de actualizar la aplicación y antes de restaurar.

## 8. Comprobación de la instalación

Lista de verificación para dar la instalación por buena:

| # | Comprobación | Resultado esperado |
|---|---|---|
| 1 | `java -version` | 21 o superior |
| 2 | `curl http://<servidor>/api/health` | `{"estado":"ok"}` |
| 3 | Abrir la aplicación | Pantalla de acceso con el logo y ● API conectada |
| 4 | Entrar con una contraseña incorrecta | Mensaje «Usuario o contraseña incorrectos (intento 1 de 3)» |
| 5 | Entrar como `admin` | Menú completo: Ventas, Datos maestros y Sistema |
| 6 | Configuración → Conexión → Probar conexión | «La API responde en …» |
| 7 | Pedidos → Actualizar | Lista de pedidos de la API |
| 8 | Crear un pedido de prueba y anularlo | Se crea con número; al anular vuelve el stock (Productos) |
| 9 | Configuración → Copias → Crear copia | «Copia creada y comprobada: N ficheros» |
| 10 | Actividad | Aparecen las acciones anteriores con fecha y usuario |

Verificado el 21/12/2026 sobre Linux (WSL2 con escritorio), OpenJDK 21.0.12, Maven 3.9.9 y Node 24.22.3, con la API de la rama `feature/api-rest-json` ejecutada en local: los 10 puntos dieron el resultado esperado.

## 9. Incidencias frecuentes

| Síntoma | Causa | Solución |
|---|---|---|
| En el acceso sale «● API sin conexión» | El servidor de la API está apagado, la URL está mal o falta `/api` | Comprueba `curl …/api/health`. En Configuración → Conexión pon la URL con `/api` |
| «No tienes permiso. Revisa el token en Configuración.» | Falta el token o no coincide con `API_TOKEN` (401/403) | Copia el token correcto en Configuración → Conexión |
| «La API no tiene token configurado.» | El servidor arrancó sin `API_TOKEN` (503) | Revisa `/etc/api-rest.env` y reinicia el servicio |
| «No hay stock suficiente de DS-005 (quedan 15)» | El pedido pide más de lo que hay (409) | Reduce la cantidad o repón stock en el servidor |
| «La venta está activa: anúlala antes de eliminarla» | Solo se borran pedidos ENTREGADOS o ANULADOS (409) | Cambia antes el estado a ANULADA |
| «El cliente tiene ventas activas y no se puede eliminar» | El cliente tiene pedidos en BORRADOR o CONFIRMADA (409) | Entrega o anula sus pedidos primero |
| «Demasiados intentos. Espera 30 s.» | 3 contraseñas incorrectas seguidas | Espera 30 segundos. Si no recuerda la contraseña, un administrador la cambia en Configuración |
| Un usuario creado ayer ya no existe | Los usuarios están en memoria (la API no tiene usuarios) | Ver apartado 5.1 |
| No se ven las oportunidades de otro comercial | El rol Comercial solo ve lo suyo | Entra como administrador |
| «Enviar por email» no abre el correo | El equipo no tiene gestor de correo predeterminado | El texto queda copiado en el portapapeles: pégalo en un correo |
| La ventana no abre al hacer doble clic en el `.jar` | `.jar` asociado a otro programa o Java < 21 | Usa `java -jar decasport-erp.jar` desde una terminal y revisa el error |
| Un fichero de `erp/` se ha estropeado | Edición manual o disco dañado | Restaura la última copia (apartado 7) |

## 10. Actualizar la aplicación

1. Haz una copia de seguridad (apartado 7).
2. Sustituye `decasport-erp.jar` por la versión nueva.
3. Los datos de `.decasport` no se tocan al actualizar.
