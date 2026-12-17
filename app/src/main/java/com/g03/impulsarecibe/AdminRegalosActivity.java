package com.g03.impulsarecibe;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.g03.impulsarecibe.repository.RegaloRepository;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class AdminRegalosActivity extends AppCompatActivity {

    private Button btnNuevoRegalo;
    private ListView lvRegalosAdmin;
    private TextView tvEstadoRegalos;

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private RegaloRepository repository;

    private List<DocumentSnapshot> regalos = new ArrayList<>();
    private boolean autorizado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_regalos);

        btnNuevoRegalo = findViewById(R.id.btnNuevoRegalo);
        lvRegalosAdmin = findViewById(R.id.lvRegalosAdmin);
        tvEstadoRegalos = findViewById(R.id.tvEstadoRegalosAdmin);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        repository = new RegaloRepository();

        btnNuevoRegalo.setEnabled(false);
        lvRegalosAdmin.setEnabled(false);

        btnNuevoRegalo.setOnClickListener(v -> abrirFormulario(null));

        lvRegalosAdmin.setOnItemClickListener((parent, view, position, id) -> {

            if (position < regalos.size()) {

                abrirFormulario(regalos.get(position));
            }
        });
    }

    @Override
    protected void onResume() {

        super.onResume();
        comprobarPermisoAdmin();
    }

    // Comprobamos el rol antes de permitir gestionar el catálogo.
    private void comprobarPermisoAdmin() {

        autorizado = false;
        btnNuevoRegalo.setEnabled(false);
        lvRegalosAdmin.setEnabled(false);

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {

            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        db.collection("usuarios")
                .document(usuario.getUid())
                .get()
                .addOnSuccessListener(this, documento -> {

                    if (!"admin".equals(documento.getString("rol"))) {

                        mostrarMensaje("No tienes permiso para gestionar regalos");
                        finish();
                        return;
                    }

                    autorizado = true;
                    btnNuevoRegalo.setEnabled(true);
                    cargarRegalos();
                })
                .addOnFailureListener(this, error -> {

                    mostrarMensaje("No se pudo comprobar el permiso");
                    finish();
                });
    }

    // Mostramos los regalos activos e inactivos del catálogo.
    private void cargarRegalos() {

        if (!autorizado) {
            return;
        }

        lvRegalosAdmin.setEnabled(false);
        tvEstadoRegalos.setText("Cargando regalos...");

        repository.listarTodos()
                .addOnSuccessListener(this, resultado -> {

                    regalos = resultado;

                    ArrayList<String> textos = new ArrayList<>();

                    for (DocumentSnapshot regalo : regalos) {

                        String estado = Boolean.TRUE.equals(
                                regalo.getBoolean("activo"))
                                ? "Activo" : "Inactivo";

                        textos.add(regalo.getString("nombre") + "\n"
                                + regalo.getLong("costePuntos") + " puntos · Stock: "
                                + regalo.getLong("stock") + " · " + estado);
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                            this, android.R.layout.simple_list_item_1, textos) {

                        @NonNull
                        @Override
                        public View getView(int posicion, View vista,
                                            @NonNull ViewGroup padre) {

                            TextView fila = (TextView) super.getView(
                                    posicion, vista, padre);

                            fila.setTextColor(Color.parseColor("#18352A"));

                            return fila;
                        }
                    };

                    lvRegalosAdmin.setAdapter(adapter);

                    tvEstadoRegalos.setText(regalos.isEmpty()
                            ? "Todavía no hay regalos"
                            : "Selecciona un regalo para editarlo");

                    lvRegalosAdmin.setEnabled(true);
                })
                .addOnFailureListener(this, error ->

                        tvEstadoRegalos.setText("No se pudieron cargar los regalos"));
    }

    // Utilizamos el mismo formulario para crear y editar regalos.
    private void abrirFormulario(DocumentSnapshot regalo) {

        if (!autorizado) {
            return;
        }

        View vista = getLayoutInflater().inflate(
                R.layout.dialog_formulario_regalo, null);

        EditText etNombre = vista.findViewById(R.id.etNombreRegalo);
        EditText etImagen = vista.findViewById(R.id.etImagenRegalo);
        EditText etCoste = vista.findViewById(R.id.etCosteRegalo);
        EditText etStock = vista.findViewById(R.id.etStockRegalo);
        CheckBox cbActivo = vista.findViewById(R.id.cbRegaloActivo);

        Long stockGuardado = regalo == null ? Long.valueOf(0) : regalo.getLong("stock");
        long stockAnterior = stockGuardado == null ? 0L : stockGuardado;

        if (regalo != null) {

            etNombre.setText(regalo.getString("nombre"));
            etImagen.setText(regalo.getString("imagenUrl"));

            Long coste = regalo.getLong("costePuntos");
            etCoste.setText(coste == null ? "" : coste.toString());
            etStock.setText(String.valueOf(stockAnterior));

            cbActivo.setChecked(Boolean.TRUE.equals(regalo.getBoolean("activo")));

        } else {

            etStock.setText("0");
            cbActivo.setChecked(true);
        }

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle(regalo == null ? "Nuevo regalo" : "Editar regalo")
                .setView(vista)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();

        dialogo.setOnShowListener(d -> {

            Button guardar = dialogo.getButton(AlertDialog.BUTTON_POSITIVE);

            guardar.setOnClickListener(v -> {

                if (!autorizado) {
                    mostrarMensaje("No tienes permiso");
                    return;
                }

                String nombre = etNombre.getText().toString().trim();
                String imagen = etImagen.getText().toString().trim();

                if (nombre.isEmpty()) {

                    etNombre.setError("Escribe un nombre");
                    return;
                }

                long coste;
                long stock;

                try {

                    coste = Long.parseLong(etCoste.getText().toString().trim());

                    if (coste <= 0) {

                        etCoste.setError("El coste debe ser mayor que cero");
                        return;
                    }

                } catch (NumberFormatException e) {

                    etCoste.setError("Introduce un número entero válido");
                    return;
                }

                try {

                    stock = Long.parseLong(etStock.getText().toString().trim());

                    if (stock < 0) {

                        etStock.setError("El stock no puede ser negativo");
                        return;
                    }

                } catch (NumberFormatException e) {

                    etStock.setError("Introduce un número entero válido");
                    return;
                }

                guardar.setEnabled(false);
                dialogo.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
                dialogo.setCancelable(false);

                Task<?> operacion;

                if (regalo == null) {

                    operacion = repository.crear(nombre, imagen, coste,
                            stock, cbActivo.isChecked());

                } else {

                    operacion = repository.actualizar(regalo.getId(),
                            nombre, imagen, coste, stockAnterior,
                            stock, cbActivo.isChecked());
                }

                operacion.addOnSuccessListener(unused -> {

                            if (isFinishing() || isDestroyed()) {
                                return;
                            }

                            dialogo.dismiss();
                            mostrarMensaje("Regalo guardado");
                            cargarRegalos();
                        })
                        .addOnFailureListener(error -> {

                            if (isFinishing() || isDestroyed()) {
                                return;
                            }

                            guardar.setEnabled(true);
                            dialogo.getButton(AlertDialog.BUTTON_NEGATIVE)
                                    .setEnabled(true);

                            dialogo.setCancelable(true);
                            mostrarMensaje("No se pudo guardar: " + error.getMessage());
                        });
            });
        });

        dialogo.show();
    }

    private void mostrarMensaje(String mensaje) {

        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }
}
