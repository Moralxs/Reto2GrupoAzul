package com.example.reto1azul;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.mail.AuthenticationFailedException;

/**
 * Pantalla Exportar cambios: muestra el registro de cambios (RegistroCambios),
 * lo convierte en cambios.json y cambios.csv y los envía adjuntos por SMTP (CorreoSmtp).
 */
public class Exportar extends AppCompatActivity {
    private static final int MAX_FILAS = 50; // la lista solo muestra los más recientes

    // Hilo secundario para el envío: la red no se puede usar en el hilo principal.
    private final ExecutorService hilo = Executors.newSingleThreadExecutor();

    private TextView total, resumen, destino, estado;
    private LinearLayout lista;
    private ProgressBar progreso;
    private Button btnGenerar, btnEnviar, btnVaciar;
    private MenuLateral menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.exportar);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainExportar), (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });

        menu = new MenuLateral(this);
        if (isFinishing()) return; // sin sesión, MenuLateral ya ha mandado al login
        // El registro incluye datos de todos los clientes: solo para empleados, no para clientes.
        if (!new Datos(this).puedeGestionarClientes()) {
            finish();
            return;
        }
        total = findViewById(R.id.totalCambios);
        resumen = findViewById(R.id.resumenCambios);
        destino = findViewById(R.id.destinoCorreo);
        estado = findViewById(R.id.estadoExportar);
        lista = findViewById(R.id.listaCambios);
        progreso = findViewById(R.id.progresoEnvio);
        btnGenerar = findViewById(R.id.btnGenerarArchivos);
        btnEnviar = findViewById(R.id.btnEnviarCorreo);
        btnVaciar = findViewById(R.id.btnVaciarRegistro);

        destino.setText(CorreoSmtp.configurado()
                ? "Se enviará a: " + CorreoSmtp.destinatario()
                : "Correo sin configurar: faltan datos smtp.* en local.properties");

        btnGenerar.setOnClickListener(v -> generar());
        btnEnviar.setOnClickListener(v -> enviar());
        btnVaciar.setOnClickListener(v -> confirmarVaciar());
    }

    // Al volver de otra pantalla puede haber cambios nuevos.
    @Override
    protected void onResume() {
        super.onResume();
        if (total == null) return; // la pantalla se está cerrando por falta de sesión
        mostrar();
    }

    @Override
    protected void onDestroy() {
        hilo.shutdown();
        super.onDestroy();
    }

    private void mostrar() {
        List<JSONObject> cambios = RegistroCambios.obtener(this);
        total.setText("Cambios: " + cambios.size());

        StringBuilder texto = new StringBuilder("Cambios registrados: " + cambios.size());
        for (Map.Entry<String, Integer> e : RegistroCambios.contarPorEntidad(cambios).entrySet()) {
            texto.append("\n• ").append(e.getKey()).append(": ").append(e.getValue());
        }
        resumen.setText(texto);

        lista.removeAllViews();
        for (int i = cambios.size() - 1, n = 0; i >= 0 && n < MAX_FILAS; i--, n++) {
            JSONObject c = cambios.get(i);
            View fila = getLayoutInflater().inflate(R.layout.fila_cambio, lista, false);
            String id = c.optString("id");
            ((TextView) fila.findViewById(R.id.filaCambioTitulo)).setText(
                    accion(c.optString("accion")) + " · " + c.optString("entidad")
                            + (id.isEmpty() ? "" : " #" + id));
            String usuario = c.optString("usuario");
            ((TextView) fila.findViewById(R.id.filaCambioFecha)).setText(
                    c.optString("fecha").replace('T', ' ') + (usuario.isEmpty() ? "" : " · " + usuario));
            ((TextView) fila.findViewById(R.id.filaCambioDetalle)).setText(RegistroCambios.detalle(c));
            lista.addView(fila);
        }
        if (cambios.isEmpty()) {
            TextView vacio = new TextView(this);
            vacio.setText("Todavía no hay cambios. Da de alta, modifica o elimina clientes o pedidos.");
            vacio.setTextColor(0xFF263B59);
            vacio.setBackgroundColor(0xFFFFFFFF);
            vacio.setPadding(16, 16, 16, 16);
            lista.addView(vacio);
        }
    }

    /** Escribe cambios.json y cambios.csv en la carpeta privada de la app. */
    private File[] crearArchivos(List<JSONObject> cambios) throws IOException {
        File carpeta = new File(getFilesDir(), "exportaciones");
        // Solo se guarda la última exportación, para no acumular archivos.
        File[] anteriores = carpeta.listFiles();
        if (anteriores != null) for (File f : anteriores) f.delete();

        String sello = RegistroCambios.ahora("yyyyMMdd_HHmmss");
        File json = RegistroCambios.exportarJson(this, cambios, new File(carpeta, "cambios_" + sello + ".json"));
        File csv = RegistroCambios.exportarCsv(cambios, new File(carpeta, "cambios_" + sello + ".csv"));
        return new File[]{json, csv};
    }

    private void generar() {
        List<JSONObject> cambios = RegistroCambios.obtener(this);
        if (cambios.isEmpty()) {
            Toast.makeText(this, "No hay cambios que exportar", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            File[] archivos = crearArchivos(cambios);
            estado.setText("Archivos generados:\n" + archivos[0].getName() + "\n" + archivos[1].getName());
        } catch (IOException e) {
            estado.setText("Error al generar los archivos: " + e.getMessage());
        }
    }

    private void enviar() {
        List<JSONObject> cambios = RegistroCambios.obtener(this);
        if (cambios.isEmpty()) {
            Toast.makeText(this, "No hay cambios que enviar", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!CorreoSmtp.configurado()) {
            new AlertDialog.Builder(this).setTitle("Correo sin configurar")
                    .setMessage("Añade smtp.user, smtp.password y smtp.to en local.properties "
                            + "y vuelve a compilar la aplicación.")
                    .setPositiveButton("Aceptar", null).show();
            return;
        }

        File[] archivos;
        try {
            archivos = crearArchivos(cambios);
        } catch (IOException e) {
            estado.setText("Error al generar los archivos: " + e.getMessage());
            return;
        }

        String fecha = RegistroCambios.ahora("dd/MM/yyyy HH:mm");
        String asunto = "DecaSport - Cambios registrados (" + fecha + ")";
        String cuerpo = "Hola,\n\nSe adjuntan los cambios registrados en la aplicación DecaSport "
                + "hasta el " + fecha + ".\n\n" + resumen.getText()
                + "\n\nArchivos adjuntos: " + archivos[0].getName() + " y " + archivos[1].getName()
                + ".\n\nUn saludo.";

        ocupado(true);
        estado.setText("Enviando correo a " + CorreoSmtp.destinatario() + "…");
        hilo.execute(() -> {
            String error = null;
            try {
                CorreoSmtp.enviar(asunto, cuerpo, archivos);
            } catch (Exception e) {
                error = mensajeError(e);
            }
            String resultado = error;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                ocupado(false);
                if (resultado == null) {
                    estado.setText("Correo enviado a " + CorreoSmtp.destinatario() + " (" + fecha + ")");
                    preguntarVaciarTrasEnvio(cambios.size());
                } else {
                    estado.setText("No se pudo enviar: " + resultado);
                }
            });
        });
    }

    // Tras enviar, se ofrece vaciar el registro para que el siguiente envío solo lleve lo nuevo.
    private void preguntarVaciarTrasEnvio(int enviados) {
        new AlertDialog.Builder(this).setTitle("Correo enviado")
                .setMessage("Se han enviado " + enviados + " cambios. ¿Vaciar el registro "
                        + "para que el próximo envío solo incluya los cambios nuevos?")
                .setNegativeButton("Conservar", null)
                .setPositiveButton("Vaciar", (d, w) -> vaciar()).show();
    }

    private void confirmarVaciar() {
        new AlertDialog.Builder(this).setTitle("Vaciar registro")
                .setMessage("Se borrará el historial de cambios. Los clientes y pedidos no se tocan.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Vaciar", (d, w) -> vaciar()).show();
    }

    private void vaciar() {
        RegistroCambios.vaciar(this);
        mostrar();
        Toast.makeText(this, "Registro vaciado", Toast.LENGTH_SHORT).show();
    }

    private void ocupado(boolean si) {
        progreso.setVisibility(si ? View.VISIBLE : View.GONE);
        btnGenerar.setEnabled(!si);
        btnEnviar.setEnabled(!si);
        btnVaciar.setEnabled(!si);
    }

    // Traduce los fallos típicos de SMTP a un mensaje entendible.
    private static String mensajeError(Exception e) {
        if (e instanceof AuthenticationFailedException) {
            return "usuario o contraseña SMTP incorrectos (en Gmail hace falta una contraseña de aplicación)";
        }
        String red = errorDeRed(e, 0);
        if (red != null) return red;
        return e.getMessage() != null ? e.getMessage() : e.toString();
    }

    // Busca entre las causas (y las "next exception" de JavaMail) un fallo de red conocido.
    private static String errorDeRed(Throwable t, int profundidad) {
        if (t == null || profundidad > 10) return null;
        if (t instanceof UnknownHostException) return "sin conexión a Internet o servidor desconocido";
        if (t instanceof ConnectException) return "no se pudo conectar con el servidor (¿puerto bloqueado?)";
        if (t instanceof SocketTimeoutException) return "el servidor no responde (tiempo agotado)";
        if (t instanceof javax.mail.MessagingException) {
            String m = errorDeRed(((javax.mail.MessagingException) t).getNextException(), profundidad + 1);
            if (m != null) return m;
        }
        return errorDeRed(t.getCause(), profundidad + 1);
    }

    private static String accion(String accion) {
        switch (accion) {
            case RegistroCambios.ALTA: return "Alta";
            case RegistroCambios.MODIFICACION: return "Modificación";
            case RegistroCambios.BAJA: return "Baja";
            default: return accion;
        }
    }
}
