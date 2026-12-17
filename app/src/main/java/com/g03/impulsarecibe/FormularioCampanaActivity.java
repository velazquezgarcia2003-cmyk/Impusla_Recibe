package com.g03.impulsarecibe;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.g03.impulsarecibe.modelo.Campana;
import com.g03.impulsarecibe.repository.CampanaRepository;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class FormularioCampanaActivity extends AppCompatActivity {

    // Campos del formulario y botones.
    private EditText etTituloCampana;
    private EditText etDescripcionCampana;
    private EditText etMetaEuros;
    private EditText etImagenUrl;
    private Button btnGuardarCampana;
    private Button btnFinalizarCampana;
    private Button btnEliminarCampana;
    private TextView tvEstadoCampana;

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private CampanaRepository repository;

    // Si hay valor se está editando una campaña existente.
    private String campanaId;
    private String estadoActual;
    private boolean esAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario_campana);

        etTituloCampana = findViewById(R.id.etTituloCampana);
        etDescripcionCampana = findViewById(R.id.etDescripcionCampana);
        etMetaEuros = findViewById(R.id.etMetaEuros);
        etImagenUrl = findViewById(R.id.etImagenUrl);
        btnGuardarCampana = findViewById(R.id.btnGuardarCampana);
        btnFinalizarCampana = findViewById(R.id.btnFinalizarCampana);
        btnEliminarCampana = findViewById(R.id.btnEliminarCampana);
        tvEstadoCampana = findViewById(R.id.tvEstadoCampana);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        repository = new CampanaRepository();

        campanaId = getIntent().getStringExtra("campanaId");

        bloquearBotones();

        btnGuardarCampana.setOnClickListener(v -> guardarCampana());
        btnFinalizarCampana.setOnClickListener(v -> confirmarEstado("finalizada"));
        btnEliminarCampana.setOnClickListener(v -> confirmarEstado("eliminada"));

        comprobarPermiso();
    }

    // Tanto el administrador como el donante pueden crear campañas.
    @SuppressLint("SetTextI18n")
    private void comprobarPermiso() {

        if (auth.getCurrentUser() == null) {

            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        db.collection("usuarios")
                .document(uid)
                .get()
                .addOnSuccessListener(documento -> {

                    if (!documento.exists()) {

                        mostrarMensaje("No se encontró el perfil");
                        finish();
                        return;
                    }

                    esAdmin = "admin".equals(documento.getString("rol"));

                    if (campanaId == null) {

                        btnGuardarCampana.setText("Crear campaña");
                        activarBotones();

                    } else {

                        cargarCampanaParaEditar(uid);
                    }
                })
                .addOnFailureListener(error -> {

                    mostrarMensaje("No se pudo comprobar el permiso");
                    finish();
                });
    }

    // Comprobamos que la campaña pertenece al usuario o que es administrador.
    @SuppressLint("SetTextI18n")
    private void cargarCampanaParaEditar(String uid) {

        btnGuardarCampana.setText("Guardar cambios");

        repository.obtenerPorId(campanaId)
                .addOnSuccessListener(campana -> {

                    if (campana == null || "eliminada".equals(campana.getEstado())) {

                        mostrarMensaje("No se encontró la campaña");
                        finish();
                        return;
                    }

                    if (!esAdmin && !uid.equals(campana.getCreadorUid())) {

                        mostrarMensaje("Solo puedes gestionar tus propias campañas");
                        finish();
                        return;
                    }

                    etTituloCampana.setText(campana.getTitulo());
                    etDescripcionCampana.setText(campana.getDescripcion());
                    etImagenUrl.setText(campana.getImagenUrl());
                    etMetaEuros.setText(BigDecimal.valueOf(
                            campana.getMetaCent(), 2).toPlainString());

                    estadoActual = campana.getEstado();

                    tvEstadoCampana.setVisibility(View.VISIBLE);
                    tvEstadoCampana.setText("Estado: " + estadoActual);

                    btnEliminarCampana.setVisibility(View.VISIBLE);

                    if ("activa".equals(estadoActual)) {

                        btnFinalizarCampana.setVisibility(View.VISIBLE);
                    }

                    activarBotones();
                })
                .addOnFailureListener(error -> {

                    mostrarMensaje("No se pudo cargar la campaña");
                    finish();
                });
    }

    // Valida los campos y crea o edita la campaña.
    private void guardarCampana() {

        String titulo = etTituloCampana.getText().toString().trim();
        String descripcion = etDescripcionCampana.getText().toString().trim();
        String textoMeta = etMetaEuros.getText().toString().trim().replace(',', '.');
        String imagenUrl = etImagenUrl.getText().toString().trim();

        if (titulo.isEmpty()) {

            etTituloCampana.setError("Escribe un título");
            return;
        }

        if (descripcion.isEmpty()) {

            etDescripcionCampana.setError("Escribe una descripción");
            return;
        }

        if (textoMeta.isEmpty()) {

            etMetaEuros.setError("Escribe el objetivo en euros");
            return;
        }

        final long metaCent;

        try {

            metaCent = new BigDecimal(textoMeta)
                    .movePointRight(2)
                    .setScale(0, RoundingMode.UNNECESSARY)
                    .longValueExact();

            if (metaCent <= 0) {

                etMetaEuros.setError("El objetivo debe ser mayor que cero");
                return;
            }

        } catch (NumberFormatException | ArithmeticException error) {

            etMetaEuros.setError("Escribe un importe válido con hasta dos decimales");
            return;
        }

        bloquearBotones();

        if (campanaId == null) {

            repository.crear(titulo, descripcion, imagenUrl, metaCent)
                    .addOnSuccessListener(documento -> {

                        mostrarMensaje("Campaña creada");
                        finish();
                    })
                    .addOnFailureListener(error -> mostrarError(error));

        } else {

            Task<Void> operacion;

            if (esAdmin) {

                operacion = repository.editarComoAdmin(
                        campanaId, titulo, descripcion, imagenUrl, metaCent);

            } else {

                operacion = repository.editarPropia(
                        campanaId, titulo, descripcion, imagenUrl, metaCent);
            }

            operacion.addOnSuccessListener(unused -> {

                        mostrarMensaje("Cambios guardados");
                        finish();
                    })
                    .addOnFailureListener(error -> mostrarError(error));
        }
    }

    // Pedimos confirmación antes de cerrar o eliminar una campaña.
    private void confirmarEstado(String nuevoEstado) {

        if (campanaId == null || estadoActual == null ||
                "eliminada".equals(estadoActual)) {
            return;
        }

        if ("finalizada".equals(nuevoEstado) && !"activa".equals(estadoActual)) {
            return;
        }

        boolean eliminar = "eliminada".equals(nuevoEstado);

        new AlertDialog.Builder(this)
                .setTitle(eliminar ? "Eliminar campaña" : "Finalizar campaña")
                .setMessage(eliminar
                        ? "La campaña dejará de aparecer. Se conservará el historial de donaciones. ¿Continuar?"
                        : "La campaña dejará de recibir donaciones. ¿Continuar?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton(eliminar ? "Eliminar" : "Finalizar",
                        (dialog, which) -> cambiarEstado(nuevoEstado))
                .show();
    }

    // No borramos físicamente la campaña para no perder sus referencias.
    private void cambiarEstado(String nuevoEstado) {

        bloquearBotones();

        repository.cambiarEstado(campanaId, nuevoEstado)
                .addOnSuccessListener(unused -> {

                    mostrarMensaje("eliminada".equals(nuevoEstado)
                            ? "Campaña eliminada" : "Campaña finalizada");

                    finish();
                })
                .addOnFailureListener(error -> mostrarError(error));
    }

    private void bloquearBotones() {

        btnGuardarCampana.setEnabled(false);
        btnFinalizarCampana.setEnabled(false);
        btnEliminarCampana.setEnabled(false);
    }

    private void activarBotones() {

        btnGuardarCampana.setEnabled(true);
        btnFinalizarCampana.setEnabled("activa".equals(estadoActual));
        btnEliminarCampana.setEnabled(campanaId != null && estadoActual != null);
    }

    private void mostrarError(Exception error) {

        activarBotones();
        mostrarMensaje("No se pudo completar: " + error.getMessage());
    }

    private void mostrarMensaje(String mensaje) {

        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }
}
