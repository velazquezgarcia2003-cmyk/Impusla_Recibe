package com.g03.impulsarecibe;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.g03.impulsarecibe.adapter.CampanaAdapter;
import com.g03.impulsarecibe.modelo.Campana;
import com.g03.impulsarecibe.repository.CampanaRepository;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class AdminActivity extends AppCompatActivity {

    // Elementos de la pantalla de gestión.
    private TextView tvEstadoAdmin;
    private RecyclerView rvCampanasAdmin;
    private Button btnNuevaCampana;
    private Button btnGestionRegalos;
    private Button btnVerDonacionesAdmin;

    // Conexiones con la sesión y Firestore.
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private CampanaRepository repository;

    // Reutilizamos la pantalla para administración y Mis campañas.
    private boolean modoAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        tvEstadoAdmin = findViewById(R.id.tvEstadoAdmin);
        rvCampanasAdmin = findViewById(R.id.rvCampanasAdmin);
        btnNuevaCampana = findViewById(R.id.btnNuevaCampana);
        btnGestionRegalos = findViewById(R.id.btnGestionRegalos);
        btnVerDonacionesAdmin = findViewById(R.id.btnVerDonacionesAdmin);

        rvCampanasAdmin.setLayoutManager(new LinearLayoutManager(this));

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        repository = new CampanaRepository();

        modoAdmin = getIntent().getBooleanExtra("modoAdmin", false);

        TextView tvTituloGestion = findViewById(R.id.tvTituloGestion);
        TextView tvDescripcionGestion = findViewById(R.id.tvDescripcionGestion);

        if (modoAdmin) {

            tvTituloGestion.setText("Administración");
            tvDescripcionGestion.setText("Gestiona todas las campañas");

        } else {

            tvTituloGestion.setText("Mis campañas");
            tvDescripcionGestion.setText("Crea y gestiona tus propias campañas");
        }

        btnNuevaCampana.setEnabled(false);
        btnNuevaCampana.setOnClickListener(v -> abrirFormulario(null));

        // Abrimos la gestión del catálogo desde el panel de administración.
        btnGestionRegalos.setOnClickListener(v ->
                startActivity(new Intent(this, AdminRegalosActivity.class)));

        // Acceso al historial general de donaciones.
        btnVerDonacionesAdmin.setOnClickListener(v ->
                startActivity(new Intent(this, AdminDonacionesActivity.class)));
    }

    // Al volver del formulario refrescamos las campañas.
    @Override
    protected void onResume() {

        super.onResume();
        comprobarPermiso();
    }

    private void comprobarPermiso() {

        btnNuevaCampana.setEnabled(false);
        btnGestionRegalos.setVisibility(View.GONE);
        btnVerDonacionesAdmin.setVisibility(View.GONE);
        rvCampanasAdmin.setAdapter(null);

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

                    if (!documento.exists() ||
                            (modoAdmin && !"admin".equals(documento.getString("rol")))) {

                        Toast.makeText(this, "No tienes permiso",
                                Toast.LENGTH_LONG).show();

                        finish();
                        return;
                    }

                    btnNuevaCampana.setEnabled(true);

                    // Solo mostramos este botón en el panel del administrador.
                    if (modoAdmin) {
                        btnGestionRegalos.setVisibility(View.VISIBLE);
                        btnVerDonacionesAdmin.setVisibility(View.VISIBLE);
                    }

                    cargarCampanas();
                })
                .addOnFailureListener(error -> {

                    Toast.makeText(this, "No se pudo comprobar el permiso",
                            Toast.LENGTH_LONG).show();

                    finish();
                });
    }

    // Según el acceso mostramos todas las campañas o solo las propias.
    @SuppressLint("SetTextI18n")
    private void cargarCampanas() {

        tvEstadoAdmin.setText("Cargando campañas...");

        Task<List<Campana>> consulta;

        if (modoAdmin) {

            consulta = repository.listarTodas();

        } else {

            consulta = repository.listarPropias();
        }

        consulta.addOnSuccessListener(resultado -> {

                    List<Campana> campanas = new ArrayList<>();

                    // Una campaña eliminada no se muestra en el listado.
                    for (Campana campana : resultado) {

                        if (!"eliminada".equals(campana.getEstado())) {
                            campanas.add(campana);
                        }
                    }

                    CampanaAdapter adapter = new CampanaAdapter(campanas,
                            campana -> abrirFormulario(campana.getId()));

                    rvCampanasAdmin.setAdapter(adapter);

                    if (campanas.isEmpty()) {

                        tvEstadoAdmin.setText("Todavía no hay campañas");

                    } else {

                        tvEstadoAdmin.setText("Campañas: " + campanas.size());
                    }
                })
                .addOnFailureListener(error ->

                        tvEstadoAdmin.setText("No se pudieron cargar las campañas"));
    }

    // Si recibe un id edita la campaña y si no crea una nueva.
    private void abrirFormulario(String campanaId) {

        Intent intent = new Intent(this, FormularioCampanaActivity.class);

        if (campanaId != null) {

            intent.putExtra("campanaId", campanaId);
        }

        startActivity(intent);
    }
}
