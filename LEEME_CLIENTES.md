# DecaSport — Gestión de clientes

## Abrir el proyecto
1. Descomprimir el ZIP.
2. Abrir la carpeta Reto2GrupoAzul-master desde Android Studio (File > Open).
3. Esperar a la sincronización de Gradle y ejecutar la aplicación.
4. En Inicio, abrir el menú (☰) y elegir Clientes.

## Cómo funciona
- El menú común se recoge al inicio. Con ratón, acercarse a su borde lo abre y salir de él lo recoge. En móvil, pulsar ☰.
- Se muestran seis clientes de ejemplo inicialmente; Ver todos permite consultar los ocho.
- Escribir un nombre completo/parcial o un ID en el buscador.
- Pulsar una fila para consultar su ficha. Modificar datos abre el formulario con los valores actuales.
- Agregar cliente abre el mismo formulario vacío. Se comprueba que todos los campos estén rellenos y que teléfono y email tengan formato válido.
- Eliminar cliente activa la lista completa, para buscar y seleccionar al cliente. La ficha permite eliminarlo tras confirmar.
- Cada alta recibe un ID único; una modificación mantiene el ID.
- Los datos se almacenan localmente como JSON mediante SharedPreferences. No hay conexión a una base de datos remota. Los ejemplos son ficticios.

## Archivos a explicar en clase
| Archivo | Responsabilidad |
| --- | --- |
| Cliente.java | Modelo: ID, nombre, dirección, teléfono, email y nom_empresa. |
| ClientesActivity.java | Eventos, búsqueda, formularios, CRUD y persistencia. |
| MenuLateral.java | Comportamiento del menú común y navegación. |
| activity_clientes.xml | Distribución de la ventana de clientes. |
| fila_cliente.xml | Diseño de una fila. |
| formulario_cliente.xml | Campos reutilizados para alta y modificación. |
| menu_lateral.xml | Menú compartido por Inicio y Clientes. |
| MainActivity.java y activity_main.xml | Integración con la pantalla existente, tanto vertical como horizontal. |
| AndroidManifest.xml | Registro de ClientesActivity. |

## Para explicar el CRUD
Create = añadir un objeto Cliente; Read = mostrar la lista o ficha; Update = reemplazar un objeto conservando su ID; Delete = quitar el objeto tras confirmar. Después de cada cambio se guarda la lista y se actualiza la interfaz.

Las secciones Productos, Ventas y Pedidos siguen pendientes, como en el proyecto de partida. No se modificó el login ni se añadieron dependencias.

