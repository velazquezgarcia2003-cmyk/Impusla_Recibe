package com.g03.impulsarecibe;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.g03.impulsarecibe.modelo.Usuario;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class RegistroActivity extends AppCompatActivity {

    private EditText etNombre;
    private EditText etEmail;
    private EditText etPassword;
    private Button btnRegistrar;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro);

        etNombre = findViewById(R.id.etNombre);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnRegistrar = findViewById(R.id.btnRegistrar);

        // Conexiones con Firebase: Authentication (cuentas) y Firestore (datos)
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnRegistrar.setOnClickListener(v -> registrar());
    }

    private void registrar() {
        String nombre = etNombre.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (nombre.isEmpty()) {
            etNombre.setError("Escribe tu nombre");
            return;
        }
        if (email.isEmpty()) {
            etEmail.setError("Escribe tu correo");
            return;
        }
        if (password.length() < 6) {
            etPassword.setError("La contraseña debe tener al menos 6 caracteres");
            return;
        }

        // Desactivamos el botón para evitar pulsaciones repetidas mientras Firebase responde
        btnRegistrar.setEnabled(false);

        // 1) Crear la cuenta en Authentication
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(resultado -> {
                    String uid = resultado.getUser().getUid();

                    // 2) Guardar la ficha del usuario en la colección "usuarios" de firvase.
                    Usuario usuario = new Usuario(nombre, email, "donante");
                    db.collection("usuarios").document(uid).set(usuario)
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this, "Cuenta creada", Toast.LENGTH_LONG).show();
                                btnRegistrar.setEnabled(true);
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "No se pudo guardar el perfil: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                btnRegistrar.setEnabled(true);
                            });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "No se pudo registrar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    btnRegistrar.setEnabled(true);
                });
    }
}