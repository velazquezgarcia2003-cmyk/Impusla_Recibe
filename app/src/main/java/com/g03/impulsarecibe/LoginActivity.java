package com.g03.impulsarecibe;

import android.os.Bundle;
import android.content.Intent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail;
    private EditText etPassword;
    private Button btnLogin;
    private Button btnCrearCuenta;

    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnCrearCuenta = findViewById(R.id.btnCrearCuenta);

        auth = FirebaseAuth.getInstance();

        btnLogin.setOnClickListener(v -> iniciarSesion());

        btnCrearCuenta.setOnClickListener(v -> {
            Intent intent = new Intent(this, RegistroActivity.class);
            startActivity(intent);
        });
    }

    // Comprovar si existe una sesion activa.
    @Override
    protected void onStart() {
        super.onStart();

        if (auth.getCurrentUser() != null) {

            Intent intent = new Intent(this, MainActivity.class);

            startActivity(intent);

            finish();
        }
    }

    private void iniciarSesion() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty()) {
            etEmail.setError("Escribe tu correo");
            return;
        }

        if (password.isEmpty()) {
            etPassword.setError("Escribe tu contraseña");
            return;
        }

        btnLogin.setEnabled(false);

        auth.signInWithEmailAndPassword(email, password)

                .addOnSuccessListener(resultado -> {

                    Toast.makeText(this,
                            "Inicio de sesión correcto",
                            Toast.LENGTH_SHORT).show();

                    btnLogin.setEnabled(true);

                    Intent intent = new Intent(this, MainActivity.class);
                    startActivity(intent);
                    finish();
                })

                .addOnFailureListener(e -> {

                    Toast.makeText(this,
                            "No se pudo iniciar sesión: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();

                    btnLogin.setEnabled(true);
                });
    }
}