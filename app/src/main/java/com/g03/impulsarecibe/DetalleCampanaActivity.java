package com.g03.impulsarecibe;

import android.os.Bundle;
import android.content.Intent;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.g03.impulsarecibe.modelo.Campana;
import com.g03.impulsarecibe.repository.CampanaRepository;

import java.util.Locale;

public class DetalleCampanaActivity extends AppCompatActivity {

    // Elementos visuales de la pantalla
    private TextView tvDetalleTitulo;
    private TextView tvDetalleDescripcion;
    private TextView tvDetalleRecaudacion;
    private TextView tvPorcentaje;
    private ProgressBar pbRecaudacion;

    // ID de la campaña que ha seleccionado el usuario
    private String campanaId;

    private CampanaRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle_campana);

        // Comprobamos que el usuario tenga la sesión iniciada
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {

            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Vinculamos los elementos de Java con el XML
        tvDetalleTitulo = findViewById(R.id.tvDetalleTitulo);
        tvDetalleDescripcion = findViewById(R.id.tvDetalleDescripcion);
        tvDetalleRecaudacion = findViewById(R.id.tvDetalleRecaudacion);
        tvPorcentaje = findViewById(R.id.tvPorcentaje);
        pbRecaudacion = findViewById(R.id.pbRecaudacion);

        // Recuperamos el ID enviado desde CampanasActivity
        campanaId = getIntent().getStringExtra("campanaId");

        // Comprobamos que hemos recibido el ID de una campaña
        if (campanaId == null || campanaId.isEmpty()) {

            Toast.makeText(this,
                    "No se ha seleccionado una campaña",
                    Toast.LENGTH_SHORT).show();

            finish();
            return;
        }

        repository = new CampanaRepository();

        cargarCampana();
    }

    // Recuperamos la campaña seleccionada mediante el repositorio
    private void cargarCampana() {

        repository.obtenerPorId(campanaId)

                .addOnSuccessListener(this, campana -> {

                    if (campana != null) {

                        mostrarCampana(campana);

                    } else {

                        tvDetalleTitulo.setText(
                                "No se encontró la campaña");
                    }
                })

                .addOnFailureListener(this, e -> {

                    tvDetalleTitulo.setText(
                            "Error al cargar la campaña");
                });
    }

    // Mostramos los datos de la campaña en pantalla
    private void mostrarCampana(Campana campana) {

        tvDetalleTitulo.setText(campana.getTitulo());
        tvDetalleDescripcion.setText(campana.getDescripcion());

        // Convertimos los céntimos guardados en Firebase a euros
        double recaudado = campana.getRecaudadoCent() / 100.0;
        double objetivo = campana.getMetaCent() / 100.0;
        //revisar , no lo tengo claro!"
        String textoRecaudacion = String.format(
                new Locale("es", "ES"),
                "%.2f € de %.2f €",
                recaudado,
                objetivo
        );

        tvDetalleRecaudacion.setText(textoRecaudacion);

        // Calculamos el porcentaje del objetivo conseguido
        int porcentaje = 0;

        // Evitamos dividir entre cero despues hacemos un cast a int.
        if (objetivo > 0) {

            porcentaje = (int) (recaudado / objetivo * 100);
        }

        // Limitamos el progreso de la barra entre 0 y 100, encontrado como metodos predefinidos en la documentacion de android.
        pbRecaudacion.setProgress(
                Math.max(0, Math.min(porcentaje, 100)));

        tvPorcentaje.setText(porcentaje + "% conseguido");
    }
}