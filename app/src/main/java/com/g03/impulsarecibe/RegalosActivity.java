package com.g03.impulsarecibe;

import android.os.Bundle;
import android.content.Intent;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.g03.impulsarecibe.repository.CanjeRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class RegalosActivity extends AppCompatActivity {

    private ListView lvRegalos;
    private TextView tvEstadoRegalos;
    private Button btnReintentarCanje;

    private CanjeRepository repository;
    private List<DocumentSnapshot> regalos;

    private String operacionId;
    private String regaloPendiente;
    private long costePendiente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_regalos);

        // Comprobamos si el usuario tiene la sesión iniciada
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {

            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        lvRegalos = findViewById(R.id.lvRegalos);
        tvEstadoRegalos = findViewById(R.id.tvEstadoRegalos);
        btnReintentarCanje = findViewById(R.id.btnReintentarCanje);

        repository = new CanjeRepository();

        // Recuperamos el canje pendiente si se gira la pantalla
        if (savedInstanceState != null) {

            operacionId =
                    savedInstanceState.getString("operacionId");

            regaloPendiente =
                    savedInstanceState.getString("regaloPendiente");

            costePendiente =
                    savedInstanceState.getLong("costePendiente");
        }

        // Detectamos el regalo seleccionado
        lvRegalos.setOnItemClickListener((parent, view, position, id) -> {

            if (operacionId == null && regalos != null) {

                confirmarCanje(regalos.get(position));
            }
        });

        btnReintentarCanje.setOnClickListener(v -> realizarCanje());

        cargarRegalos();
    }

    // Recuperamos y mostramos los regalos de Firebase
    private void cargarRegalos() {

        lvRegalos.setEnabled(false);

        btnReintentarCanje.setVisibility(
                operacionId == null ? View.GONE : View.VISIBLE);

        repository.listarActivos()

                .addOnSuccessListener(this, resultado -> {

                    regalos = resultado;

                    ArrayList<String> nombres = new ArrayList<>();

                    for (DocumentSnapshot regalo : regalos) {

                        nombres.add(
                                regalo.getString("nombre")
                                        + "\n"
                                        + regalo.getLong("costePuntos")
                                        + " puntos | Stock: "
                                        + regalo.getLong("stock"));
                    }

                    ArrayAdapter<String> adapter =
                            new ArrayAdapter<>(
                                    this,
                                    android.R.layout.simple_list_item_1,
                                    nombres);

                    lvRegalos.setAdapter(adapter);

                    tvEstadoRegalos.setText(regalos.isEmpty()
                            ? "No hay regalos disponibles"
                            : "Selecciona un regalo");

                    lvRegalos.setEnabled(operacionId == null);
                })

                .addOnFailureListener(this, error ->
                        tvEstadoRegalos.setText(
                                "Error al cargar los regalos"));
    }

    // Mostramos una ventana para confirmar el canje
    private void confirmarCanje(DocumentSnapshot regalo) {

        Long coste = regalo.getLong("costePuntos");
        Long stock = regalo.getLong("stock");

        if (stock == null || stock <= 0
                || coste == null || coste <= 0) {

            Toast.makeText(this,
                    "Regalo no disponible",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        new AlertDialog.Builder(this)

                .setTitle(regalo.getString("nombre"))

                .setMessage("¿Quieres canjear "
                        + coste + " puntos por este regalo?")

                .setNegativeButton("Cancelar", null)

                .setPositiveButton("Canjear", (dialog, which) -> {

                    regaloPendiente = regalo.getId();
                    costePendiente = coste;

                    operacionId = UUID.randomUUID().toString();

                    realizarCanje();
                })

                .show();
    }

    // Enviamos los datos al repositorio para realizar el canje
    private void realizarCanje() {

        if (operacionId == null) {
            return;
        }

        lvRegalos.setEnabled(false);
        btnReintentarCanje.setVisibility(View.GONE);

        tvEstadoRegalos.setText("Realizando canje...");

        repository.canjear(
                        regaloPendiente,
                        costePendiente,
                        operacionId)

                .addOnSuccessListener(this, puntos -> {

                    operacionId = null;
                    regaloPendiente = null;
                    costePendiente = 0;

                    Toast.makeText(this,
                            "Canje realizado. Has gastado "
                                    + puntos + " puntos",
                            Toast.LENGTH_LONG).show();

                    cargarRegalos();
                })

                .addOnFailureListener(this, error -> {

                    // Si el canje no cumple las condiciones,
                    // permitimos seleccionar otro regalo
                    if (error instanceof FirebaseFirestoreException
                            && ((FirebaseFirestoreException) error)
                            .getCode() == FirebaseFirestoreException
                            .Code.FAILED_PRECONDITION) {

                        operacionId = null;
                        regaloPendiente = null;
                        costePendiente = 0;

                        cargarRegalos();

                    } else {

                        // Conservamos el identificador para reintentar
                        tvEstadoRegalos.setText(
                                "No se pudo confirmar el canje");

                        btnReintentarCanje.setVisibility(View.VISIBLE);
                    }

                    new AlertDialog.Builder(this)
                            .setTitle("No se pudo realizar el canje")
                            .setMessage(error.getMessage())
                            .setPositiveButton("Aceptar", null)
                            .show();
                });
    }

    // Guardamos los datos de un canje pendiente
    @Override
    protected void onSaveInstanceState(Bundle outState) {

        super.onSaveInstanceState(outState);

        outState.putString("operacionId", operacionId);
        outState.putString("regaloPendiente", regaloPendiente);
        outState.putLong("costePendiente", costePendiente);
    }
}