package com.g03.impulsarecibe;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class EditarPerfilActivity extends AppCompatActivity {

    private EditText etNombrePerfil;
    private TextView tvCorreoPerfil;
    private Button btnGuardarPerfil;
    private Button btnCambiarContrasena;

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private String uid;
    private String correo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editar_perfil);

        etNombrePerfil = findViewById(R.id.etNombrePerfil);
        tvCorreoPerfil = findViewById(R.id.tvCorreoPerfil);
        btnGuardarPerfil = findViewById(R.id.btnGuardarPerfil);
        btnCambiarContrasena = findViewById(R.id.btnCambiarContrasena);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnGuardarPerfil.setEnabled(false);
        btnCambiarContrasena.setEnabled(false);

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {

            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        uid = usuario.getUid();
        correo = usuario.getEmail();

        btnGuardarPerfil.setOnClickListener(v -> guardarPerfil());
        btnCambiarContrasena.setOnClickListener(v -> confirmarCambioContrasena());

        cargarPerfil();
    }

    // Recuperamos los datos del usuario que tiene la sesión iniciada.
    private void cargarPerfil() {

        db.collection("usuarios")
                .document(uid)
                .get()
                .addOnSuccessListener(this, documento -> {

                    if (!documento.exists()) {

                        mostrarMensaje("No se encontró el perfil");
                        finish();
                        return;
                    }

                    etNombrePerfil.setText(documento.getString("nombre"));

                    // El correo se muestra, pero no se modifica desde Firestore.
                    tvCorreoPerfil.setText(correo == null ? "" : correo);

                    btnGuardarPerfil.setEnabled(true);
                    btnCambiarContrasena.setEnabled(
                            correo != null && !correo.isEmpty());
                })
                .addOnFailureListener(this, error -> {

                    mostrarMensaje("No se pudo cargar el perfil");
                    finish();
                });
    }

    // Guardamos únicamente el nombre, sin cambiar los puntos ni el rol.
    private void guardarPerfil() {

        String nombre = etNombrePerfil.getText().toString().trim();

        if (nombre.isEmpty() || nombre.length() > 100) {

            etNombrePerfil.setError("Escribe un nombre de entre 1 y 100 caracteres");
            return;
        }

        if (auth.getCurrentUser() == null ||
                !uid.equals(auth.getCurrentUser().getUid())) {

            mostrarMensaje("Debes iniciar sesión");
            finish();
            return;
        }

        btnGuardarPerfil.setEnabled(false);

        db.collection("usuarios")
                .document(uid)
                .update("nombre", nombre)
                .addOnSuccessListener(unused -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    mostrarMensaje("Perfil actualizado");
                    finish();
                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnGuardarPerfil.setEnabled(true);
                    mostrarMensaje("No se pudo actualizar: " + error.getMessage());
                });
    }

    // Confirmamos el envío de un correo para cambiar la contraseña.
    private void confirmarCambioContrasena() {

        if (correo == null || correo.isEmpty()) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Cambiar contraseña")
                .setMessage("Se enviará un enlace al correo de tu cuenta para establecer una nueva contraseña.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Enviar", (dialog, which) -> enviarCorreo())
                .show();
    }

    private void enviarCorreo() {

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null || !uid.equals(usuario.getUid())) {

            mostrarMensaje("Debes iniciar sesión");
            finish();
            return;
        }

        btnCambiarContrasena.setEnabled(false);

        auth.sendPasswordResetEmail(correo)
                .addOnSuccessListener(unused -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnCambiarContrasena.setEnabled(true);
                    mostrarMensaje("Solicitud enviada. Revisa tu correo.");
                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnCambiarContrasena.setEnabled(true);
                    mostrarMensaje("No se pudo enviar el correo: " + error.getMessage());
                });
    }

    private void mostrarMensaje(String mensaje) {

        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }
}
