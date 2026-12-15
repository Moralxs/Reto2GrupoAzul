package com.example.reto1azul;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import java.util.ArrayList;
import java.util.Locale;

/** Pantalla CRUD: crear, consultar, modificar y eliminar clientes. */
public class ClientesActivity extends AppCompatActivity {
    private final ArrayList<Cliente> clientes = new ArrayList<>();
    private Datos datos;
    private LinearLayout lista;
    private EditText buscar;
    private TextView total, titulo;
    private boolean todos, eliminando;
    private MenuLateral menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_clientes);
        // Evita que el contenido quede debajo de la barra de estado o navegación.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainClientes), (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });

        menu = new MenuLateral(this);
        if (isFinishing()) return;
        lista = findViewById(R.id.listaClientes);
        buscar = findViewById(R.id.buscarCliente);
        total = findViewById(R.id.totalClientes);
        titulo = findViewById(R.id.tituloLista);
        datos = new Datos(this);
        if (!datos.puedeGestionarClientes()) {
            finish();
            return;
        }
        cargarClientes();

        // Cada botón cambia el modo de la lista o abre el formulario.
        findViewById(R.id.agregarCliente).setOnClickListener(v -> formulario(null));
        findViewById(R.id.verTodos).setOnClickListener(v -> {
            todos = !todos || eliminando;
            eliminando = false;
            buscar.setText("");
            mostrarClientes();
        });
        findViewById(R.id.eliminarCliente).setOnClickListener(v -> {
            eliminando = true;
            todos = true;
            buscar.setText("");
            mostrarClientes();
            Toast.makeText(this, "Busca o selecciona el cliente", Toast.LENGTH_SHORT).show();
        });

        // TextWatcher actualiza la lista en cada pulsación sin otro botón.
        buscar.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { mostrarClientes(); }
            public void afterTextChanged(Editable s) {}
        });
        mostrarClientes();
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (menu != null) menu.procesarRaton(event);
        return super.dispatchGenericMotionEvent(event);
    }

    private void cargarClientes() {
        clientes.clear();
        clientes.addAll(datos.clientes());
    }

    private void mostrarClientes() {
        // Se borra solo la representación visual, NO los objetos guardados.
        lista.removeAllViews();
        total.setText("Total de clientes: " + clientes.size());
        titulo.setText(eliminando ? "Selecciona un cliente para eliminar" :
                todos ? "Todos los clientes" : "Clientes recientes");
        ((android.widget.Button) findViewById(R.id.verTodos)).setText(
                todos && !eliminando ? "Ver recientes" : "Ver todos");
        String consulta = buscar.getText().toString().trim().toLowerCase(Locale.ROOT);
        int mostrados = 0;
        for (Cliente c : clientes) {
            // contains admite nombres completos y parciales; el ID debe coincidir exactamente.
            if (!consulta.isEmpty() && !c.nombre.toLowerCase(Locale.ROOT).contains(consulta)
                    && !String.valueOf(c.id).equals(consulta)) continue;
            if (!todos && consulta.isEmpty() && mostrados >= 6) break;
            View fila = getLayoutInflater().inflate(R.layout.fila_cliente, lista, false);
            ((TextView) fila.findViewById(R.id.filaNombre)).setText("#" + c.id + "  " + c.nombre);
            ((TextView) fila.findViewById(R.id.filaEmpresa)).setText(c.nom_empresa);
            fila.setOnClickListener(v -> ficha(c));
            lista.addView(fila);
            mostrados++;
        }
        if (mostrados == 0) {
            TextView vacio = new TextView(this);
            vacio.setText("No se encontraron clientes");
            vacio.setTextColor(0xFF263B59);
            vacio.setPadding(16, 16, 16, 16);
            lista.addView(vacio);
        }
    }

    // Consultar un cliente. Desde la ficha se puede editar o eliminar.
    private void ficha(Cliente c) {
        String datos = "ID: " + c.id + "\nNombre: " + c.nombre + "\nDirección: " + c.direccion +
                "\nTeléfono: " + c.telefono + "\nEmail: " + c.email + "\nEmpresa: " + c.nom_empresa;
        new AlertDialog.Builder(this).setTitle(c.nombre).setMessage(datos)
                .setPositiveButton("Modificar datos", (d, w) -> formulario(c))
                .setNegativeButton("Eliminar", (d, w) -> confirmarEliminar(c))
                .setNeutralButton("Cerrar", null).show();
    }

    // Un único formulario sirve para dos operaciones: null = alta, objeto = edición.
    private void formulario(Cliente anterior) {
        View vista = getLayoutInflater().inflate(R.layout.formulario_cliente, null);
        EditText nombre = vista.findViewById(R.id.campo_nombre);
        EditText direccion = vista.findViewById(R.id.campo_direccion);
        EditText telefono = vista.findViewById(R.id.campo_telefono);
        EditText email = vista.findViewById(R.id.campo_email);
        EditText empresa = vista.findViewById(R.id.campo_empresa);
        if (anterior != null) {
            nombre.setText(anterior.nombre);
            direccion.setText(anterior.direccion);
            telefono.setText(anterior.telefono);
            email.setText(anterior.email);
            empresa.setText(anterior.nom_empresa);
        }
        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle(anterior == null ? "Agregar cliente" : "Modificar datos")
                .setView(vista).setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null).create();
        dialogo.show();
        // Instalamos el listener después de show para que un error no cierre el formulario.
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            for (EditText campo : new EditText[]{nombre, direccion, telefono, email, empresa}) {
                if (campo.getText().toString().trim().isEmpty()) {
                    campo.setError("Campo obligatorio");
                    campo.requestFocus();
                    return;
                }
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(valor(email)).matches()) {
                email.setError("Email no válido");
                return;
            }
            if (!valor(telefono).matches("[+0-9 ()-]{6,20}") || valor(telefono).replaceAll("[^0-9]", "").length() < 6) {
                telefono.setError("Teléfono no válido");
                return;
            }
            // Al editar conservamos el ID; al crear usamos uno nuevo y nunca lo reutilizamos.
            Cliente nuevo = new Cliente(anterior == null ? 0 : anterior.id,
                    valor(nombre), valor(direccion), valor(telefono), valor(email), valor(empresa));
            datos.guardar(nuevo, anterior == null);
            cargarClientes();
            if (anterior == null) {
                // La lista va ordenada por id descendente: el cliente recién creado es el primero.
                Cliente creado = clientes.isEmpty() ? nuevo : clientes.get(0);
                RegistroCambios.registrar(this, "cliente", RegistroCambios.ALTA, creado.id, creado.toJson());
            } else {
                RegistroCambios.registrarModificacion(this, "cliente", nuevo.id, anterior.toJson(), nuevo.toJson());
            }
            if (anterior == null) {
                todos = false;
                eliminando = false;
                buscar.setText("");
            }
            mostrarClientes();
            dialogo.dismiss();
            Toast.makeText(this, anterior == null ? "Cliente agregado" : "Datos modificados", Toast.LENGTH_SHORT).show();
            if (anterior != null) ficha(clientes.stream().filter(c -> c.id == nuevo.id).findFirst().orElse(nuevo));
        });
    }

    private String valor(EditText campo) {
        return campo.getText().toString().trim();
    }

    // Pedimos confirmación antes de borrar. Cancelar no altera la lista.
    private void confirmarEliminar(Cliente c) {
        new AlertDialog.Builder(this).setTitle("Eliminar cliente")
                .setMessage("¿Seguro que quieres eliminar a " + c.nombre + " (ID " + c.id + ")?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (d, w) -> {
                    datos.ocultarCliente(c.id);
                    RegistroCambios.registrar(this, "cliente", RegistroCambios.BAJA, c.id, c.toJson());
                    cargarClientes();
                    mostrarClientes();
                    Toast.makeText(this, "Cliente eliminado", Toast.LENGTH_SHORT).show();
                }).show();
    }
}
