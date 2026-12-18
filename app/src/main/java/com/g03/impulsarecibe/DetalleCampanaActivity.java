package com.g03.impulsarecibe;

import android.os.Bundle;
import android.content.Intent;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.g03.impulsarecibe.modelo.Campana;
import com.g03.impulsarecibe.repository.CampanaRepository;
import com.g03.impulsarecibe.repository.DonacionRepository;
import com.g03.impulsarecibe.util.ImagenesSolidarias;

import java.util.Locale;
import java.util.UUID;
import java.math.BigDecimal;

public class DetalleCampanaActivity extends AppCompatActivity {

    private ImageView ivDetalleCampana;
    private TextView tvTitulo;
    private TextView tvDescripcion;
    private TextView tvRecaudacion;
    private TextView tvPorcentaje;
    private ProgressBar pbRecaudacion;
    private Button btnDonar;
    private CampanaRepository repository;
    private String campanaId;

    private DonacionRepository donacionRepository;
    private String operacionId;
    private long importePendiente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle_campana);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        ivDetalleCampana = findViewById(R.id.ivDetalleCampana);
        tvTitulo = findViewById(R.id.tvDetalleTitulo);
        tvDescripcion = findViewById(R.id.tvDetalleDescripcion);
        tvRecaudacion = findViewById(R.id.tvDetalleRecaudacion);
        tvPorcentaje = findViewById(R.id.tvPorcentaje);
        pbRecaudacion = findViewById(R.id.pbRecaudacion);
        btnDonar = findViewById(R.id.btnDonar);
        repository = new CampanaRepository();

        donacionRepository = new DonacionRepository();

        // Recuperamos la operación si se ha girado la pantalla
        if (savedInstanceState != null) {
            operacionId = savedInstanceState.getString("operacionId");
            importePendiente = savedInstanceState.getLong("importePendiente");
        }

        campanaId = getIntent().getStringExtra("campanaId");

        if (campanaId == null || campanaId.trim().isEmpty()) {
            mostrarError("No se encontró la campaña solicitada");
            btnDonar.setEnabled(false);
            return;
        }

        btnDonar.setEnabled(false);

        btnDonar.setOnClickListener(v -> {

            if (operacionId != null) {
                ejecutarDonacion();
            } else {
                mostrarDialogoAportacion();
            }
        });

        cargarCampana();
    }

    private void cargarCampana() {

        btnDonar.setEnabled(false);

        repository.obtenerPorId(campanaId)
                .addOnSuccessListener(this, campana -> {

                    if (campana == null) {
                        mostrarError("La campaña no existe");
                        btnDonar.setEnabled(false);
                        return;
                    }

                    mostrarCampana(campana);

                    boolean activa = "activa".equals(campana.getEstado());

                    btnDonar.setEnabled(activa || operacionId != null);

                    btnDonar.setText(operacionId != null
                            ? "Reintentar donación"
                            : activa
                            ? getString(R.string.apoyar_esta_campa_a)
                            : getString(R.string.campa_a_finalizada));
                })

                .addOnFailureListener(this, error ->
                        mostrarError("No se pudo cargar la campaña"));
    }

    private void mostrarCampana(Campana campana) {

        ImagenesSolidarias.mostrarCampana(ivDetalleCampana,
                campana.getTitulo(), campana.getDescripcion());

        tvTitulo.setText(valor(campana.getTitulo(), "Campaña"));

        tvDescripcion.setText(
                valor(campana.getDescripcion(), "Sin descripción"));

        long meta = Math.max(0, campana.getMetaCent());
        long recaudado = Math.max(0, campana.getRecaudadoCent());

        tvRecaudacion.setText(String.format(
                Locale.getDefault(), "%.2f € de %.2f €",
                recaudado / 100.0, meta / 100.0));

        int porcentaje = meta == 0 ? 0
                : (int) Math.min(100, recaudado * 100.0 / meta);

        pbRecaudacion.setProgress(porcentaje);

        tvPorcentaje.setText(
                getString(R.string.porcentaje_conseguido, porcentaje));
    }

    private void mostrarDialogoAportacion() {

        EditText importe = new EditText(this);
        importe.setHint("Importe en euros");

        importe.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        importe.setText("5");

        new AlertDialog.Builder(this)
                .setTitle("Aportación simulada")
                .setMessage("No se realizará ningún pago real. "
                        + "Recibirás un punto por cada euro completo.")
                .setView(importe)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Confirmar", (dialog, which) ->
                        registrarAportacion(importe.getText().toString()))
                .show();
    }

    private void registrarAportacion(String valor) {

        long centimos;

        try {

            String texto = valor.trim().replace(',', '.');

            if (!texto.matches("[0-9]+(\\.[0-9]{1,2})?")) {
                throw new NumberFormatException();
            }

            centimos = new BigDecimal(texto)
                    .movePointRight(2)
                    .longValueExact();

            if (centimos <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException | ArithmeticException error) {

            Toast.makeText(this,
                    "Introduce un importe válido mayor que cero",
                    Toast.LENGTH_LONG).show();

            return;
        }

        // Generamos el identificador de la donación
        operacionId = UUID.randomUUID().toString();
        importePendiente = centimos;

        ejecutarDonacion();
    }

    // Registramos la donación y actualizamos los puntos
    private void ejecutarDonacion() {

        if (operacionId == null) {
            return;
        }

        btnDonar.setEnabled(false);

        donacionRepository.donar(
                        campanaId,
                        importePendiente,
                        operacionId)

                .addOnSuccessListener(this, puntos -> {

                    operacionId = null;
                    importePendiente = 0;

                    Toast.makeText(this,
                            "Donación realizada. Has ganado "
                                    + puntos + " puntos",
                            Toast.LENGTH_LONG).show();

                    cargarCampana();
                })

                .addOnFailureListener(this, error -> {

                    btnDonar.setEnabled(true);
                    btnDonar.setText("Reintentar donación");

                    Toast.makeText(this,
                            "Error: " + error.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // Conservamos los datos de la operación pendiente
    @Override
    protected void onSaveInstanceState(Bundle outState) {

        super.onSaveInstanceState(outState);

        outState.putString("operacionId", operacionId);
        outState.putLong("importePendiente", importePendiente);
    }

    private String valor(String texto, String alternativa) {

        return texto == null || texto.trim().isEmpty()
                ? alternativa : texto;
    }

    private void mostrarError(String mensaje) {

        tvTitulo.setText(mensaje);
        tvDescripcion.setText("");
        tvRecaudacion.setText("");
        tvPorcentaje.setText("");

        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }
}