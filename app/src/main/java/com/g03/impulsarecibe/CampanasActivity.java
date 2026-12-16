package com.g03.impulsarecibe;

// Importamos las clases necesarias de Android
import android.os.Bundle;
import android.content.Intent;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

// Importamos Firebase Authentication para comprobar la sesión
import com.google.firebase.auth.FirebaseAuth;

// Importamos nuestro Adapter y repositorio de campañas
import com.g03.impulsarecibe.adapter.CampanaAdapter;
import com.g03.impulsarecibe.repository.CampanaRepository;

public class CampanasActivity extends AppCompatActivity {

    // Elementos visuales de la pantalla
    private RecyclerView rvCampanas;
    private TextView tvEstadoCampanas;

    // Repositorio encargado de recuperar las campañas
    private CampanaRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Cargamos el diseño XML de la pantalla
        setContentView(R.layout.activity_campanas);

        // Comprobamos que el usuario tenga una sesión iniciada
        // antes de permitirle acceder a esta pantalla
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {

            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Vinculamos los elementos visuales con el XML
        rvCampanas = findViewById(R.id.rvCampanas);
        tvEstadoCampanas = findViewById(R.id.tvEstadoCampanas);

        // Configuramos la lista para mostrar las campañas
        // verticalmente, una debajo de otra
        rvCampanas.setLayoutManager(
                new LinearLayoutManager(this));

        // Creamos un objeto de nuestro repositorio
        repository = new CampanaRepository();
    }

    // Actualizamos las campañas al regresar al listado
    @Override
    protected void onResume() {

        super.onResume();

        if (repository != null) {
            cargarCampanas();
        }
    }

    // Método encargado de solicitar las campañas activas
    // al repositorio y mostrarlas en pantalla
    private void cargarCampanas() {

        repository.listarActivas()

                // Si la consulta funciona correctamente
                .addOnSuccessListener(this, campanas -> {

                    // Creamos el Adapter y detectamos
                    // qué campaña selecciona el usuario
                    CampanaAdapter adapter = new CampanaAdapter(
                            campanas, campana -> {

                        Intent intent = new Intent(
                                this, DetalleCampanaActivity.class);

                        // Enviamos el ID de la campaña seleccionada
                        intent.putExtra("campanaId", campana.getId());

                        startActivity(intent);
                    });

                    // Vinculamos el Adapter con RecyclerView
                    rvCampanas.setAdapter(adapter);

                    // Comprobamos si la lista está vacía
                    if (campanas.isEmpty()) {

                        tvEstadoCampanas.setText(
                                "No hay campañas activas");

                    } else {

                        // Mostramos la cantidad de campañas
                        tvEstadoCampanas.setText(
                                "Campañas disponibles: "
                                        + campanas.size());
                    }
                })

                // Si ocurre algún error durante la consulta
                .addOnFailureListener(this, e -> {

                    tvEstadoCampanas.setText(
                            "Error al cargar las campañas");
                });
    }
}