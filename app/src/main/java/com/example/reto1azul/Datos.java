package com.example.reto1azul;

import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import java.util.Scanner;

final class Datos {
    final SQLiteDatabase db;
    final long usuario;
    private static Base base;

    private static class Base extends SQLiteOpenHelper {
        final Context app;
        Base(Context app) {
            super(app, "decasport.db", null, 4);
            this.app = app;
        }

        public void onConfigure(SQLiteDatabase db) {
            db.setForeignKeyConstraintsEnabled(true);
        }

        public void onCreate(SQLiteDatabase db) {
            // SQLiteOpenHelper ya abre una transacción para la instalación.
            ejecutar(db, "decasport.sql");
            ejecutar(db, "movil.sql");
            columnasMoviles(db);
            ejecutar(db, "catalogo.sql");
            importar(db);
            crearPedidoDemoMarta(db);
        }

        // Lee un script de assets y ejecuta sus sentencias una a una (execSQL solo admite una).
        private void ejecutar(SQLiteDatabase db, String file) {
            try (InputStream input = app.getAssets().open(file);
                 Scanner scanner = new Scanner(input, "UTF-8").useDelimiter(";")) {
                while (scanner.hasNext()) {
                    String sql = scanner.next().replaceAll("(?m)^--.*", "").trim();
                    if (!sql.isEmpty() && !sql.startsWith("PRAGMA") &&
                            !sql.equals("BEGIN") && !sql.equals("COMMIT")) db.execSQL(sql);
                }
            } catch (java.io.IOException e) {
                throw new IllegalStateException(file, e);
            }
        }

        // Los registros anteriores eran globales. Se conservan sin atribuirlos al primer usuario.
        private void importar(SQLiteDatabase db) {
            try {
                String prev = app.getSharedPreferences("clientes",0).getString("lista",null);
                JSONArray clientes = new JSONArray(prev == null ? "[]" : prev);
                if (prev == null) {
                    String[] nombres = {"Iker García","Ane Martínez","Mikel López","Laura Fernández",
                            "Jon Ruiz","Nerea Pérez","Ander Alonso","Maialen Díaz"};
                    String[] empresas = {"DecaSport","Sport Center","Fit Global","Urban Sport",
                            "Active Gym","Sport Center","Fit Global","Urban Sport"};
                    for (int i=0; i<nombres.length; i++) {
                        db.execSQL("INSERT INTO clientes(razon_social,nif,contacto,direccion,telefono,email) VALUES(?,?,?,?,?,?)",
                                new Object[]{empresas[i],"DEMO-"+i,nombres[i],"Bilbao","60000000"+(i+1),"cliente"+(i+1)+"@example.com"});
                    }
                }
                for (int i=0; i<clientes.length(); i++) {
                    JSONObject c = clientes.getJSONObject(i);
                    db.execSQL("INSERT INTO clientes(razon_social,nif,contacto,direccion,telefono,email) VALUES(?,?,?,?,?,?)",
                            new Object[]{c.getString("nom_empresa"),"LOCAL-"+c.getInt("id"),c.getString("nombre"),
                                    c.getString("direccion"),c.getString("telefono"),c.getString("email")});
                }
                String json = app.getSharedPreferences("pedidos",0).getString("lista",null);
                db.execSQL("INSERT INTO usuarios(username,password_hash,rol_id,activo) VALUES('archivo','!',2,0)");
                long archivo = DatabaseUtils.longForQuery(db,"SELECT id FROM usuarios WHERE username='archivo'",null);
                if (json == null) {
                    insertar(db,archivo,new Pedido(1,"Equipación club","Camisetas y pantalones","14/12/2026","DecaSport",249.90));
                    insertar(db,archivo,new Pedido(2,"Zapatillas running","Reposición de tallas","13/12/2026","Nike",89.95));
                    insertar(db,archivo,new Pedido(3,"Balones entrenamiento","Lote de 10 balones","12/12/2026","Adidas",159.00));
                } else {
                    JSONArray pedidos = new JSONArray(json);
                    for (int i=0; i<pedidos.length(); i++) {
                        JSONObject p = pedidos.getJSONObject(i);
                        insertar(db,archivo,new Pedido(p.getInt("numero"),p.getString("nombre"),p.getString("descripcion"),
                                p.getString("fecha"),p.getString("partner"),p.getDouble("total")));
                    }
                }
            } catch (org.json.JSONException e) {
                throw new IllegalStateException("Datos antiguos no válidos",e);
            }
        }

        private void columnasMoviles(SQLiteDatabase db) {
            db.execSQL("ALTER TABLE ventas ADD COLUMN titulo TEXT");
            db.execSQL("ALTER TABLE ventas ADD COLUMN partner TEXT");
            db.execSQL("ALTER TABLE productos ADD COLUMN descripcion TEXT");
            db.execSQL("UPDATE productos SET descripcion=? WHERE sku='BIC-001'",
                    new Object[]{"Bicicleta de montaña de alto rendimiento, ideal para todo tipo de terrenos. Ligera, resistente y con un diseño moderno."});
            db.execSQL("UPDATE productos SET descripcion=? WHERE sku='ZAP-001'",
                    new Object[]{"Zapatillas deportivas cómodas y ligeras, perfectas para entrenamientos y actividades al aire libre."});
        }

        // Se ejecuta una vez al instalar o actualizar la base.
        private void crearPedidoDemoMarta(SQLiteDatabase db) {
            db.execSQL("INSERT INTO ventas(cliente_id,usuario_id,fecha,estado,base_imponible,total,titulo,nota,partner) " +
                    "SELECT c.id,u.id,strftime('%d/%m/%Y','now','localtime'),'CONFIRMADA',p.precio_venta," +
                    "p.precio_venta,p.nombre,'Pedido de prueba: 1 unidad',c.razon_social " +
                    "FROM usuarios u JOIN clientes c ON c.id=u.cliente_id " +
                    "JOIN productos p ON p.sku='BIC-001' WHERE u.username='marta' AND u.activo=1 " +
                    "AND NOT EXISTS (SELECT 1 FROM ventas v WHERE v.cliente_id=c.id AND v.usuario_id=u.id " +
                    "AND v.nota='Pedido de prueba: 1 unidad')");
        }

        public void onUpgrade(SQLiteDatabase db,int from,int to) {
            // Los móviles que ya tenían la base la actualizan sin perder sus datos.
            if (from<2) columnasMoviles(db);
            if (from<3) ejecutar(db, "catalogo.sql");
            if (from<4) crearPedidoDemoMarta(db);
        }
    }

    private static synchronized SQLiteDatabase abrir(Context context) {
        if (base == null) base = new Base(context.getApplicationContext());
        return base.getWritableDatabase();
    }

    static long autenticar(Context context, String nombre, String clave) {
        String sql = "SELECT id, password_hash FROM usuarios WHERE username=? AND activo=1";
        try (Cursor cuenta = abrir(context).rawQuery(sql, new String[]{nombre})) {
            if (cuenta.moveToFirst() && Clave.coincide(clave, cuenta.getString(1))) {
                return cuenta.getLong(0);
            }
            return 0;
        }
    }

    static boolean sesionActiva(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(MenuLateral.PREFS, 0);
        long id = prefs.getLong(MenuLateral.CLAVE_ID, 0);
        String nombre = prefs.getString(MenuLateral.CLAVE_NOMBRE, null);
        if (id <= 0 || nombre == null) return false;
        return DatabaseUtils.longForQuery(abrir(context),
                "SELECT count(*) FROM usuarios WHERE id=? AND username=? AND activo=1",
                new String[]{String.valueOf(id), nombre}) == 1;
    }

    Datos(Context context) {
        db = abrir(context);
        usuario = context.getSharedPreferences(MenuLateral.PREFS, 0).getLong(MenuLateral.CLAVE_ID, 0);
    }

    Cursor consultar(String sql,long... args) {
        String[] params=new String[args.length];
        for (int i=0;i<args.length;i++) params[i]=Long.toString(args[i]);
        return db.rawQuery(sql,params);
    }

    long numero(String sql,long... args) {
        try (Cursor c=consultar(sql,args)) {
            return c.moveToFirst()?c.getLong(0):0;
        }
    }

    private static final String CUENTA =
            " FROM usuarios u JOIN roles r ON r.id=u.rol_id WHERE u.id=? AND u.activo=1";

    boolean puedeGestionarClientes() {
        return numero("SELECT count(*)" + CUENTA + " AND r.nombre <> 'CLIENTE'", usuario) == 1;
    }

    void ocultarCliente(int id) {
        if (puedeGestionarClientes()) {
            db.execSQL("UPDATE clientes SET visible=0 WHERE id=?", new Object[]{id});
        }
    }

    ArrayList<Cliente> clientes() {
        ArrayList<Cliente> lista=new ArrayList<>();
        if (!puedeGestionarClientes()) return lista;
        try (Cursor c=consultar("SELECT id,coalesce(contacto,razon_social),coalesce(direccion,''),"+
                "coalesce(telefono,''),coalesce(email,''),razon_social FROM clientes WHERE visible=1 ORDER BY id DESC")) {
            while(c.moveToNext()) lista.add(new Cliente(c.getInt(0),c.getString(1),c.getString(2),
                    c.getString(3),c.getString(4),c.getString(5)));
        }
        return lista;
    }

    void guardar(Cliente c,boolean nuevo) {
        if (!puedeGestionarClientes()) return;
        android.content.ContentValues valores=new android.content.ContentValues();
        valores.put("razon_social",c.nom_empresa);
        valores.put("contacto",c.nombre);
        valores.put("direccion",c.direccion);
        valores.put("telefono",c.telefono);
        valores.put("email",c.email);
        if(nuevo) {
            valores.put("comercial",usuario);
            valores.put("nif","TEMP-"+java.util.UUID.randomUUID());
            db.insertOrThrow("clientes",null,valores);
        } else {
            db.update("clientes",valores,"id=?",new String[]{String.valueOf(c.id)});
        }
    }


    private static void insertar(SQLiteDatabase db,long usuario,Pedido p) {
        // El formulario original proporciona el nombre del partner, sin su ID.
        String[] nombre = {p.partner};
        if (DatabaseUtils.longForQuery(db,"SELECT count(*) FROM clientes WHERE razon_social=?",nombre)==0) {
            db.execSQL("INSERT INTO clientes(razon_social,nif,visible) VALUES(?,?,0)",
                    new Object[]{p.partner,"TEMP-"+java.util.UUID.randomUUID()});
        }
        long cliente = DatabaseUtils.longForQuery(db,
                "SELECT id FROM clientes WHERE razon_social=? ORDER BY visible DESC,id LIMIT 1",nombre);
        insertarVenta(db,usuario,p,cliente,p.partner);
    }

    private static void insertarVenta(SQLiteDatabase db, long usuario, Pedido p, long cliente, String partner) {
        long total = Math.round(p.total*100);
        db.execSQL("INSERT INTO ventas(id,cliente_id,usuario_id,fecha,estado,base_imponible,total,titulo,nota,partner) "+
                "VALUES(?,?,?,?,'CONFIRMADA',?,?,?,?,?)",
                new Object[]{p.numero,cliente,usuario,p.fecha,total,total,p.nombre,p.descripcion,partner});
    }

    /** Partner del desplegable: id, nombre de la empresa y persona de contacto. */
    static final class Opcion {
        final long id;
        final String nombre, contacto;

        Opcion(long id, String nombre, String contacto) {
            this.id = id;
            this.nombre = nombre;
            this.contacto = contacto;
        }

        // Lo que se ve en el Spinner. El contacto distingue empresas con el mismo nombre.
        @Override
        public String toString() {
            return contacto.isEmpty() || contacto.equals(nombre) ? nombre : nombre + " · " + contacto;
        }
    }

    // Un comercial elige entre todos los partners visibles; un cliente solo puede pedir para su empresa.
    ArrayList<Opcion> partners() {
        ArrayList<Opcion> lista = new ArrayList<>();
        String sql = puedeGestionarClientes()
                ? "SELECT id, razon_social, coalesce(contacto,'') FROM clientes WHERE visible=1 ORDER BY razon_social, id"
                : "SELECT c.id, c.razon_social, coalesce(c.contacto,'') FROM clientes c JOIN usuarios u ON u.cliente_id=c.id " +
                  "WHERE u.id=? AND u.activo=1 AND c.visible=1";
        try (Cursor c = puedeGestionarClientes() ? consultar(sql) : consultar(sql, usuario)) {
            while (c.moveToNext()) lista.add(new Opcion(c.getLong(0), c.getString(1), c.getString(2)));
        }
        return lista;
    }

    // Nombre del comercial que tiene la sesión iniciada.
    String comercial() {
        try (Cursor c = consultar("SELECT username FROM usuarios WHERE id=?", usuario)) {
            return c.moveToFirst() ? c.getString(0) : "";
        }
    }

    long siguientePedido() {
        return numero("SELECT seq FROM sqlite_sequence WHERE name='ventas'") + 1;
    }

    /**
     * Guarda el pedido del carrito: la cabecera en ventas y una fila en lineas_venta por artículo.
     * Todo va en una transacción: si algo falla no queda un pedido a medias.
     * Devuelve el número del pedido, o 0 si no se ha podido guardar.
     */
    long guardarPedido(String fecha, long partnerId, String partner, List<Carrito.Linea> lineas) {
        if (lineas.isEmpty()) return 0;
        // Se comprueba que el usuario puede hacer pedidos para ese partner.
        boolean permitido = false;
        for (Opcion o : partners()) permitido |= o.id == partnerId;
        if (!permitido) return 0;

        long total = 0;
        int unidades = 0;
        for (Carrito.Linea l : lineas) {
            total += l.subtotal();
            unidades += l.cantidad;
        }
        db.beginTransaction();
        try {
            android.content.ContentValues venta = new android.content.ContentValues();
            venta.put("cliente_id", partnerId);
            venta.put("usuario_id", usuario);
            venta.put("fecha", fecha);
            venta.put("estado", "CONFIRMADA");
            venta.put("base_imponible", total);
            venta.put("total", total);
            venta.put("partner", partner);
            venta.put("nota", "Artículos: " + lineas.size() + ", unidades: " + unidades);
            long numero = db.insertOrThrow("ventas", null, venta);

            for (Carrito.Linea l : lineas) {
                android.content.ContentValues linea = new android.content.ContentValues();
                linea.put("venta_id", numero);
                linea.put("producto_id", l.productoId);
                linea.put("cantidad", l.cantidad);
                linea.put("precio_unitario", l.precio);
                linea.put("subtotal", l.subtotal());
                db.insertOrThrow("lineas_venta", null, linea);
            }
            db.setTransactionSuccessful();
            return numero;
        } finally {
            db.endTransaction();
        }
    }

    /** Detalle de un pedido para la ficha: código, nombre, cantidad, precio y subtotal de cada línea. */
    ArrayList<String> lineasPedido(int numero) {
        ArrayList<String> lista = new ArrayList<>();
        java.util.Locale es = java.util.Locale.forLanguageTag("es-ES");
        try (Cursor c = consultar("SELECT p.sku, p.nombre, l.cantidad, l.precio_unitario, l.subtotal " +
                "FROM lineas_venta l JOIN productos p ON p.id=l.producto_id WHERE l.venta_id=? ORDER BY l.id", numero)) {
            while (c.moveToNext()) {
                lista.add(String.format(es, "%s  %s\n   %d x %,.2f € = %,.2f €", c.getString(0), c.getString(1),
                        c.getInt(2), c.getLong(3) / 100.0, c.getLong(4) / 100.0));
            }
        }
        return lista;
    }

    // Comercial que registró el pedido.
    String comercialDePedido(int numero) {
        try (Cursor c = consultar("SELECT u.username FROM ventas v JOIN usuarios u ON u.id=v.usuario_id WHERE v.id=?", numero)) {
            return c.moveToFirst() ? c.getString(0) : "";
        }
    }

    // El propietario es el cliente de la venta, aunque la registre un comercial.
    private static final String PERMISO_PEDIDO =
            "EXISTS (SELECT 1" + CUENTA + " AND (r.nombre <> 'CLIENTE' OR u.cliente_id=ventas.cliente_id))";

    boolean eliminarPedido(int numero) {
        return db.delete("ventas", "id=? AND estado='CONFIRMADA' AND " + PERMISO_PEDIDO,
                new String[]{String.valueOf(numero), String.valueOf(usuario)}) == 1;
    }

    void cargarPedidos(ArrayList<Pedido> pedidos) {
        pedidos.clear();
        try (Cursor c=consultar("SELECT ventas.id,coalesce(titulo,'Pedido #'||ventas.id),coalesce(nota,''),fecha,"+
                "coalesce(partner,c.razon_social),total FROM ventas JOIN clientes c ON ventas.cliente_id=c.id "+
                "WHERE estado='CONFIRMADA' AND " + PERMISO_PEDIDO + " ORDER BY ventas.id DESC", usuario)) {
            while(c.moveToNext()) {
                pedidos.add(new Pedido(c.getInt(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getLong(5)/100.0));
            }
        }
    }
}