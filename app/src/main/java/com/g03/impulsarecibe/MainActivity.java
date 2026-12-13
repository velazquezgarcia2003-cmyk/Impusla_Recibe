package com.g03.impulsarecibe;

import android.os.Bundle;
import android.content.Intent;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    private TextView tvNombre;
    private TextView tvEmail;
    private TextView tvPuntos;
    private TextView tvRol;

    private Button btnCerrarSesion;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Vincular elementos del XML
        tvNombre = findViewById(R.id.tvNombre);
        tvEmail = findViewById(R.id.tvEmail);
        tvPuntos = findViewById(R.id.tvPuntos);
        tvRol = findViewById(R.id.tvRol);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);

        // Conexiones con Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Acción del botón de cerrar sesión vinculado al metodo cerrar sesion
        btnCerrarSesion.setOnClickListener(v -> cerrarSesion());

        // Recuperar datos del usuario
        cargarUsuario();

        // Vinculamos el botón para ver las campañas en main
        Button btnVerCampanas = findViewById(R.id.btnVerCampanas);


        btnVerCampanas.setOnClickListener(v -> {

            Intent intent = new Intent(this, CampanasActivity.class);

            startActivity(intent);
        });
    }

    private void cargarUsuario() {

        FirebaseUser usuarioActual = auth.getCurrentUser();

        if (usuarioActual == null) {
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        String uid = usuarioActual.getUid();

        db.collection("usuarios").document(uid).get()

                .addOnSuccessListener(documento -> {

                    if (documento.exists()) {

                        String nombre = documento.getString("nombre");
                        String email = documento.getString("email");
                        Long puntos = documento.getLong("puntos");
                        String rol = documento.getString("rol");

                        tvNombre.setText("Hola, " + nombre);
                        tvEmail.setText(email);
                        tvPuntos.setText("Puntos: " + puntos);
                        tvRol.setText("Rol: " + rol);

                    } else {
                        mostrarError("No se encontró el perfil");
                    }
                })

                .addOnFailureListener(e -> {
                    mostrarError("Error al cargar los datos");
                });
    }

    private void mostrarError(String mensaje) {

        tvNombre.setText(mensaje);
        tvEmail.setText("");
        tvPuntos.setText("Puntos no disponibles");
        tvRol.setText("");

        Toast.makeText(this, mensaje,
                Toast.LENGTH_LONG).show();
    }

    // Nuevo boton (metodo) para cerrar sesión
    private void cerrarSesion() {

        auth.signOut();

        Intent intent = new Intent(this, LoginActivity.class);

        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);

        finish();
    }
}