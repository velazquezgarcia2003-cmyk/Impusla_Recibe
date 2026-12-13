package com.g03.impulsarecibe;

// clases de Android
import android.os.Bundle;
import android.content.Intent;
import android.widget.TextView;
// clases de Firebase
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

// FirebaseAutthentication para comprobar las sesiones.
import com.google.firebase.auth.FirebaseAuth;
// Clases de nuestra aplicación propias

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
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {

            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Vinculamos los elementos visuales con el XML
        rvCampanas = findViewById(R.id.rvCampanas);
        tvEstadoCampanas = findViewById(R.id.tvEstadoCampanas);

        // Configuramos la lista para mostrar las campañas de forma vertical una debajo de la otra

        rvCampanas.setLayoutManager(
                new LinearLayoutManager(this));

        // Creamos un objeto de nuestro repositorio
        repository = new CampanaRepository();

        // Llamamos al método que recupera las campañas
        cargarCampanas();
    }

    // Método encargado de solicitar las campañas activas
    // al repositorio y mostrarlas en pantalla
    private void cargarCampanas() {

        repository.listarActivas()

                // Si la consulta funciona correctamente
                .addOnSuccessListener(this, campanas -> {

                    // Creamos un Adapter entregándole
                    // la lista de campañas recuperadas
                    CampanaAdapter adapter =
                            new CampanaAdapter(campanas);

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