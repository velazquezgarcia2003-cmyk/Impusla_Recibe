package com.g03.impulsarecibe;

import android.os.Bundle;
import android.content.Intent;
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

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Vincular los elementos del XML
        tvNombre = findViewById(R.id.tvNombre);
        tvEmail = findViewById(R.id.tvEmail);
        tvPuntos = findViewById(R.id.tvPuntos);
        tvRol = findViewById(R.id.tvRol);

        // Conexiones con Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Recuperar los datos del usuario
        cargarUsuario();
    }

    private void cargarUsuario() {

        // Obtener el usuario que tiene la sesión iniciada
        FirebaseUser usuarioActual = auth.getCurrentUser();

        // Comprobar si existe una sesión
        if (usuarioActual == null) {
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        // Obtener el identificador del usuario
        String uid = usuarioActual.getUid();

        // Buscar su perfil en Firestore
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
}