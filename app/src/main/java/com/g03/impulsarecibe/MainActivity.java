package com.g03.impulsarecibe;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.content.Intent;
import android.widget.Button;
import android.widget.TextView;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    private Button btnAdministracion;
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

        // Vincular elementos del XML
        tvNombre = findViewById(R.id.tvNombre);
        tvEmail = findViewById(R.id.tvEmail);
        tvPuntos = findViewById(R.id.tvPuntos);
        tvRol = findViewById(R.id.tvRol);
        Button btnCerrarSesion = findViewById(R.id.btnCerrarSesion);

        // Conexiones con Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Acción del botón de cerrar sesión vinculado al metodo cerrar sesion
        btnCerrarSesion.setOnClickListener(v -> cerrarSesion());

        // Abrimos la pantalla para editar los datos del perfil.
        Button btnEditarPerfil = findViewById(R.id.btnEditarPerfil);

        btnEditarPerfil.setOnClickListener(v ->
                startActivity(new Intent(this, EditarPerfilActivity.class)));

        // Vinculamos el botón para ver las campañas en main
        Button btnVerCampanas = findViewById(R.id.btnVerCampanas);

        btnVerCampanas.setOnClickListener(v -> {

            Intent intent = new Intent(this, CampanasActivity.class);

            startActivity(intent);
        });

        // El donante también puede gestionar sus propias campañas.
        Button btnMisCampanas = findViewById(R.id.btnMisCampanas);

        btnMisCampanas.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminActivity.class);
            intent.putExtra("modoAdmin", false);
            startActivity(intent);
        });

        // Vinculamos el botón para ver el historial de donaciones
        Button btnHistorialDonaciones = findViewById(R.id.btnHistorialDonaciones);

        btnHistorialDonaciones.setOnClickListener(v -> {

            Intent intent = new Intent(MainActivity.this, HistorialDonacionesActivity.class);

            startActivity(intent);
        });

        // Vinculamos el botón para ver el historial de cambios
        Button btnHistorialCambios = findViewById(R.id.btnHistorialCambios);

        btnHistorialCambios.setOnClickListener(v -> {

            Intent intent = new Intent(MainActivity.this, HistorialCambiosActivity.class);

            startActivity(intent);
        });

        // Vinculamos el botón de administración
        btnAdministracion = findViewById(R.id.btnAdministracion);

        btnAdministracion.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminActivity.class);
            intent.putExtra("modoAdmin", true);
            startActivity(intent);
        });

        // Abrimos el catálogo de regalos
        Button btnRegalos = findViewById(R.id.btnRegalos);

        btnRegalos.setOnClickListener(v -> {

            Intent intent = new Intent(this, RegalosActivity.class);

            startActivity(intent);
        });
    }

    // Actualizamos los datos al regresar al perfil
    @Override
    protected void onResume() {

        super.onResume();

        cargarUsuario();
    }

    @SuppressLint("SetTextI18n")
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

                        // Muestra el botón admin si coincide con su rol
                        btnAdministracion.setVisibility(
                                "admin".equals(rol)
                                        ? View.VISIBLE : View.GONE);

                        // Limpia el nombre y pone en mayúscula su primera letra.
                        String nombreVisible = nombre == null ? "" : nombre.trim();

                        if (!nombreVisible.isEmpty()) {

                            nombreVisible = nombreVisible.substring(0, 1).toUpperCase()
                                    + nombreVisible.substring(1);
                        }

                        tvNombre.setText("Hola, " + nombreVisible);
                        tvEmail.setText(email);
                        tvPuntos.setText("Puntos: " + puntos);
                        tvRol.setText("Rol: " + rol);

                    } else {

                        mostrarError("No se encontró el perfil");
                    }
                })

                .addOnFailureListener(e ->
                        mostrarError("Error al cargar los datos"));
    }

    @SuppressLint("SetTextI18n")
    private void mostrarError(String mensaje) {

        tvNombre.setText(mensaje);
        tvEmail.setText("");
        tvPuntos.setText("Puntos no disponibles");
        tvRol.setText("");
        btnAdministracion.setVisibility(View.GONE);

        Toast.makeText(this, mensaje,
                Toast.LENGTH_LONG).show();
    }

    // Nuevo botón para cerrar sesión
    private void cerrarSesion() {

        auth.signOut();

        Intent intent = new Intent(this, LoginActivity.class);

        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);

        finish();
    }
}