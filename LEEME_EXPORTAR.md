# DecaSport — Exportar cambios

Pestaña **Exportar cambios** del menú lateral. Recoge los cambios hechos en la aplicación,
genera un **JSON** y un **CSV** y los envía **adjuntos** por correo (SMTP).

## Configuración del correo (`local.properties`)
`local.properties` está en `.gitignore`: **no se sube al repositorio**. Cada persona que
compile la app tiene que añadir estas líneas (Android Studio ya pone `sdk.dir`):

```properties
smtp.host=smtp.gmail.com
# 587 = STARTTLS, 465 = SSL
smtp.port=587
smtp.user=cuenta.que.envia@gmail.com
# Contraseña de aplicación de Gmail (https://myaccount.google.com/apppasswords).
# Puede llevar los espacios con los que la muestra Google.
smtp.password=xxxx xxxx xxxx xxxx
smtp.to=destinatario@gmail.com
```

Después de cambiar `local.properties` hay que **sincronizar Gradle y volver a compilar**:
los valores se copian en `BuildConfig` al compilar.

## Cómo funciona
1. Cada pantalla, después de guardar sus datos en SQLite (`Datos`), llama a
   `RegistroCambios.registrar(...)`. El historial va aparte, como JSON en
   SharedPreferences (`registro_cambios`), así no hace falta cambiar la base de datos.
2. En **Exportar cambios** se ve el resumen y los últimos 50 cambios.
3. **Generar JSON y CSV** crea `cambios_<fecha>.json` y `cambios_<fecha>.csv` en
   `getFilesDir()/exportaciones` (solo se guarda la última exportación).
4. **Enviar por correo** genera los archivos y los envía adjuntos en un hilo secundario.
   Al terminar pregunta si vaciar el registro, para que el siguiente envío solo lleve lo nuevo.
5. **Vaciar registro** borra el historial (no toca clientes ni pedidos).

## Qué se registra
| Pantalla | Entidad | Acciones |
| --- | --- | --- |
| Clientes | `cliente` | alta, modificacion (antes/después), baja |
| Resumen del pedido | `pedido` | alta al confirmar (cabecera, comercial y líneas) |
| Pedidos | `pedido` | baja |
| Agenda | `agenda` | alta (evento enviado al calendario) |

El registro es del dispositivo, no de cada usuario, e incluye datos de clientes:
por eso **Exportar cambios** solo aparece para empleados (igual que Clientes).

Para registrar algo nuevo:
```java
RegistroCambios.registrar(this, "pedido", RegistroCambios.BAJA, p.numero, p.toJson());
RegistroCambios.registrarModificacion(this, "cliente", nuevo.id, anterior.toJson(), nuevo.toJson());
```

## Formato de los archivos
**JSON**
```json
{
  "aplicacion": "DecaSport",
  "generado": "2026-12-15T17:30:00+01:00",
  "usuario": "ane",
  "total": 1,
  "cambios": [
    { "fecha": "2026-12-15T17:25:12+01:00", "usuario": "ane", "entidad": "pedido",
      "accion": "alta", "id": "4", "datos": { "numero": 4, "nombre": "...", "total": 25.5 } }
  ]
}
```
**CSV** (separador `;` y UTF-8 con BOM para que Excel en español lo abra bien):
```
fecha;usuario;entidad;accion;id;detalle
2026-12-15T17:25:12+01:00;ane;cliente;modificacion;3;email: viejo@x.com → nuevo@x.com
2026-12-15T17:31:40+01:00;ane;pedido;alta;7;numero=7 | fecha=15/12/2026 | partner=Sport Center | comercial=ane | total=659.98 | lineas=[BIC-001 Bicicleta… 1 599.99 599.99, ZAP-001 Zapatillas… 1 59.99 59.99]
```

## Archivos
| Archivo | Responsabilidad |
| --- | --- |
| `RegistroCambios.java` | Guarda el historial y lo convierte a JSON y CSV. |
| `CorreoSmtp.java` | Envía el correo con adjuntos (librería `com.sun.mail:android-mail`). |
| `Exportar.java`, `exportar.xml`, `fila_cambio.xml` | Pantalla de la pestaña. |
| `app/build.gradle.kts` | Lee `smtp.*` de `local.properties` y los pasa a `BuildConfig`. |

## Problemas típicos
- **"usuario o contraseña SMTP incorrectos"**: en Gmail hace falta una contraseña de
  aplicación (requiere verificación en dos pasos), no la contraseña normal.
- **"no se pudo conectar con el servidor"**: la red bloquea el puerto. Probar `smtp.port=465`
  o con otra red (datos del móvil).
- **"Correo sin configurar"**: faltan `smtp.user`, `smtp.password` o `smtp.to`, o no se ha
  recompilado tras editar `local.properties`.
- Para probar sin Gmail: un servidor SMTP de pruebas (smtp4dev, Mailpit) en el PC y
  `smtp.host=10.0.2.2` desde el emulador. La app exige TLS y usuario/contraseña, así que en
  el servidor de pruebas hay que activar STARTTLS y aceptar cualquier usuario.
