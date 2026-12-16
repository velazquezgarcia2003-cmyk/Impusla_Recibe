package com.g03.impulsarecibe;

import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.g03.impulsarecibe.modelo.Campana;
import com.g03.impulsarecibe.repository.CampanaRepository;

import java.util.Locale;

public class DetalleCampanaActivity extends AppCompatActivity {

    private TextView tvTitulo;
    private TextView tvDescripcion;
    private TextView tvRecaudacion;
    private TextView tvPorcentaje;
    private ProgressBar pbRecaudacion;
    private Button btnDonar;
    private CampanaRepository repository;
    private String campanaId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle_campana);

        tvTitulo = findViewById(R.id.tvDetalleTitulo);
        tvDescripcion = findViewById(R.id.tvDetalleDescripcion);
        tvRecaudacion = findViewById(R.id.tvDetalleRecaudacion);
        tvPorcentaje = findViewById(R.id.tvPorcentaje);
        pbRecaudacion = findViewById(R.id.pbRecaudacion);
        btnDonar = findViewById(R.id.btnDonar);
        repository = new CampanaRepository();

        campanaId = getIntent().getStringExtra("campanaId");
        if (campanaId == null || campanaId.trim().isEmpty()) {
            mostrarError("No se encontró la campaña solicitada");
            btnDonar.setEnabled(false);
            return;
        }
        btnDonar.setEnabled(false);
        cargarCampana();
    }

    private void cargarCampana() {
        repository.obtenerPorId(campanaId)
                .addOnSuccessListener(this, campana -> {
                    if (campana == null) {
                        mostrarError("La campaña no existe");
                        btnDonar.setEnabled(false);
                        return;
                    }
                    mostrarCampana(campana);
                    boolean activa = "activa".equalsIgnoreCase(campana.getEstado());
                    btnDonar.setEnabled(activa);
                    btnDonar.setText(activa ? getString(R.string.apoyar_esta_campa_a) : getString(R.string.campa_a_finalizada));
                    btnDonar.setOnClickListener(v -> mostrarDialogoAportacion());
                })
                .addOnFailureListener(this, error ->
                        mostrarError("No se pudo cargar la campaña"));
    }

    private void mostrarCampana(Campana campana) {
        tvTitulo.setText(valor(campana.getTitulo(), "Campaña"));
        tvDescripcion.setText(valor(campana.getDescripcion(), "Sin descripción"));
        long meta = Math.max(0, campana.getMetaCent());
        long recaudado = Math.max(0, campana.getRecaudadoCent());
        tvRecaudacion.setText(String.format(Locale.getDefault(), "%.2f € de %.2f €",
                recaudado / 100.0, meta / 100.0));
        int porcentaje = meta == 0 ? 0 : (int) Math.min(100, recaudado * 100.0 / meta);
        pbRecaudacion.setProgress(porcentaje);
        tvPorcentaje.setText(getString(R.string.porcentaje_conseguido, porcentaje));
    }

    private void mostrarDialogoAportacion() {
        EditText importe = new EditText(this);
        importe.setHint("Importe en euros");
        importe.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        importe.setText("5");
        new AlertDialog.Builder(this)
                .setTitle("Aportación simulada")
                .setMessage("No se realizará ningún pago real.")
                .setView(importe)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Confirmar", (dialog, which) -> registrarAportacion(importe.getText().toString()))
                .show();
    }

    private void registrarAportacion(String valor) {
        long centimos;
        try {
            double euros = Double.parseDouble(valor.trim().replace(',', '.'));
            if (!Double.isFinite(euros) || euros <= 0 || euros > 1000000) {
                throw new NumberFormatException();
            }
            centimos = Math.round(euros * 100);
        } catch (NumberFormatException error) {
            Toast.makeText(this, "Introduce un importe válido mayor que cero", Toast.LENGTH_LONG).show();
            return;
        }

        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) {
            Toast.makeText(this, "Inicia sesión para realizar una aportación", Toast.LENGTH_LONG).show();
            return;
        }

        btnDonar.setEnabled(false);
        repository.aportarSimulado(campanaId, centimos, usuario.getUid())
                .addOnSuccessListener(this, unused -> {
                    Toast.makeText(this, "Aportación simulada registrada", Toast.LENGTH_SHORT).show();
                    cargarCampana();
                })
                .addOnFailureListener(this, error -> {
                    btnDonar.setEnabled(true);
                    Toast.makeText(this, "No se pudo registrar la aportación: " + error.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private String valor(String texto, String alternativa) {
        return texto == null || texto.trim().isEmpty() ? alternativa : texto;
    }

    private void mostrarError(String mensaje) {
        tvTitulo.setText(mensaje);
        tvDescripcion.setText("");
        tvRecaudacion.setText("");
        tvPorcentaje.setText("");
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }
}