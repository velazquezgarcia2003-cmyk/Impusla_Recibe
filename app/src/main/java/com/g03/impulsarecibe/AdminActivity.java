package com.g03.impulsarecibe;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.g03.impulsarecibe.adapter.CampanaAdapter;
import com.g03.impulsarecibe.modelo.Campana;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class AdminActivity extends AppCompatActivity {

    // Elementos de la pantalla de administración.
    private TextView tvEstadoAdmin;
    private RecyclerView rvCampanasAdmin;
    private Button btnNuevaCampana;

    // Conexiones con la sesión y Firestore.
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    // Prepara la pantalla y comprueba que sea el administrador
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        tvEstadoAdmin = findViewById(R.id.tvEstadoAdmin);
        rvCampanasAdmin = findViewById(R.id.rvCampanasAdmin);
        btnNuevaCampana = findViewById(R.id.btnNuevaCampana);

        rvCampanasAdmin.setLayoutManager(
                new LinearLayoutManager(this));

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Si no está registrado vuelve al inicio de sesión.
        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Botón para crear una campaña.
        btnNuevaCampana.setOnClickListener(v -> abrirFormulario(null));

        // Verifica el rol en Firestore antes de cargar el panel.
        comprobarRolAdmin();
    }

    // Lee el rol del perfil si no es administrador cierra el panel
    private void comprobarRolAdmin() {
        assert auth.getCurrentUser() != null;
        String uid = auth.getCurrentUser().getUid();

        db.collection("usuarios")
                .document(uid)
                .get()
                .addOnSuccessListener(documento -> {
                    String rol = documento.getString("rol");

                    if (!"admin".equalsIgnoreCase(rol)) {
                        Toast.makeText(this, "No tienes permiso para administrar campañas",
                                Toast.LENGTH_LONG
                        ).show();
                        finish();
                        return;
                    }

                    // Solo los administradores llegan a cargar la lista.
                    cargarCampanas();
                })
                .addOnFailureListener(error -> {
                    Toast.makeText(this, "No se pudo comprobar el rol",
                            Toast.LENGTH_LONG
                    ).show();
                    finish();
                });
    }

    // Coge todas las campañas y las muestra
    @SuppressLint("SetTextI18n")
    private void cargarCampanas() {
        tvEstadoAdmin.setText("Cargando campañas...");

        db.collection("campanas")
                .get()
                .addOnSuccessListener(resultado -> {
                    List<Campana> campanas = resultado.toObjects(Campana.class);

                    // Mira si esta vacío
                    if (campanas.isEmpty()) {
                        tvEstadoAdmin.setText("Todavía no hay campañas");
                        return;
                    }

                    tvEstadoAdmin.setText("Campañas: " + campanas.size());

                    // Abre la campaña para poder editarla
                    CampanaAdapter adapter = new CampanaAdapter(campanas,
                            campana -> abrirFormulario(campana.getId()));
                    rvCampanasAdmin.setAdapter(adapter);
                })
                .addOnFailureListener(error ->
                        tvEstadoAdmin.setText("No se pudieron cargar las campañas"));
    }


    // Al abrir si recibe un id edita la campaña y si no crea una nueva
    private void abrirFormulario(String campanaId) {
        Intent intent = new Intent(this, FormularioCampanaActivity.class);

        if (campanaId != null) {
            intent.putExtra("campanaId", campanaId);
        }

        startActivity(intent);
    }
}













