package com.g03.impulsarecibe;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Date;
import java.util.Locale;

public class HistorialDonacionesActivity extends AppCompatActivity {

    // Elementos de la pantalla que muestra el estado y la lista.
    private TextView tvEstadoDonaciones;
    private RecyclerView rvDonaciones;

    // Conexiones con la sesión y la base de datos.
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_historial_donaciones);

        tvEstadoDonaciones = findViewById(R.id.tvEstadoDonaciones);
        rvDonaciones = findViewById(R.id.rvDonaciones);

        rvDonaciones.setLayoutManager(new LinearLayoutManager(this));

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (auth.getCurrentUser() == null) {

            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        cargarDonaciones();
    }

    // Busca las donaciones que coinciden con el usuario conectado.
    @SuppressLint("SetTextI18n")
    private void cargarDonaciones() {

        if (auth.getCurrentUser() == null) {
            finish();
            return;
        }

        String usuarioUid = auth.getCurrentUser().getUid();

        tvEstadoDonaciones.setText("Cargando donaciones...");

        db.collection("donaciones")
                .whereEqualTo("usuarioUid", usuarioUid)
                .get()

                .addOnSuccessListener(this, resultado -> {

                    if (resultado.isEmpty()) {

                        tvEstadoDonaciones.setText(
                                "Todavía no tienes donaciones");

                        rvDonaciones.setAdapter(null);
                        return;
                    }

                    tvEstadoDonaciones.setText(
                            "Donaciones realizadas: " + resultado.size());

                    DonacionesAdapter adapter = new DonacionesAdapter();

                    rvDonaciones.setAdapter(adapter);

                    for (DocumentSnapshot documento : resultado.getDocuments()) {

                        adapter.agregar(documento);
                    }
                })

                .addOnFailureListener(this, error -> {

                    tvEstadoDonaciones.setText(
                            "No se pudo cargar el historial");

                    Toast.makeText(this,
                            "Error: " + error.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // Convierte el campo fecha de Firestore en una fecha legible.
    private String formatearFecha(DocumentSnapshot documento) {

        Object valor = documento.get("fecha");

        if (!(valor instanceof Timestamp)) {

            return "Fecha no disponible";
        }

        Date fecha = ((Timestamp) valor).toDate();

        SimpleDateFormat formato = new SimpleDateFormat(
                "dd/MM/yyyy", Locale.forLanguageTag("es-ES"));

        return formato.format(fecha);
    }

    // Transforma las donaciones de Firestore en una fila visual
    private class DonacionesAdapter
            extends RecyclerView.Adapter<DonacionViewHolder> {

        private final List<DocumentSnapshot> donaciones =
                new ArrayList<>();

        void agregar(DocumentSnapshot donacion) {

            donaciones.add(donacion);

            notifyItemInserted(donaciones.size() - 1);
        }

        @NonNull
        @Override
        public DonacionViewHolder onCreateViewHolder(
                @NonNull ViewGroup parent, int viewType) {

            View vista = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_donacion, parent, false);

            return new DonacionViewHolder(vista);
        }

        @SuppressLint("SetTextI18n")
        @Override
        public void onBindViewHolder(
                @NonNull DonacionViewHolder holder, int position) {

            DocumentSnapshot donacion = donaciones.get(position);

            holder.donacionId = donacion.getId();

            // Recuperamos los campos del nuevo modelo de donaciones
            String campanaId = donacion.getString("campanaId");

            Object importeCent = donacion.get("importeCent");

            Object puntos = donacion.get("puntosOtorgados");

            String titulo = donacion.getString("campanaTitulo");

            holder.tvCampana.setText(titulo == null
                    ? "Campaña solidaria" : titulo);

            holder.tvFecha.setText(formatearFecha(donacion));

            // Convertimos los céntimos a euros
            if (importeCent instanceof Number) {

                double euros =
                        ((Number) importeCent).longValue() / 100.0;

                holder.tvImporte.setText(String.format(
                        Locale.forLanguageTag("es-ES"),
                        "Importe: %.2f €", euros));

            } else {

                // Permitimos consultar las donaciones antiguas
                Object importeAnterior = donacion.get("importeEuros");

                if (importeAnterior instanceof Number) {

                    holder.tvImporte.setText(String.format(
                            Locale.forLanguageTag("es-ES"),
                            "Importe: %.2f €",
                            ((Number) importeAnterior).doubleValue()));

                } else {

                    holder.tvImporte.setText("Importe no disponible");
                }
            }

            if (puntos == null) {

                puntos = donacion.get("puntosObtenidos");
            }

            if (puntos instanceof Number) {

                holder.tvPuntos.setText("Puntos obtenidos: "
                        + ((Number) puntos).longValue());

            } else {

                holder.tvPuntos.setText("Puntos no asignados");
            }

            // Recuperamos el título de la campaña mediante su ID
            if (campanaId != null && !campanaId.isEmpty()) {

                db.collection("campanas")
                        .document(campanaId)
                        .get()

                        .addOnSuccessListener(
                                HistorialDonacionesActivity.this, documento -> {

                                    if (donacion.getId().equals(holder.donacionId)
                                            && documento.exists()) {

                                        String nombre = documento.getString("titulo");

                                        if (nombre != null) {

                                            holder.tvCampana.setText(nombre);
                                        }
                                    }
                                });
            }
        }

        @Override
        public int getItemCount() {

            return donaciones.size();
        }
    }

    private static class DonacionViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvCampana;
        TextView tvFecha;
        TextView tvImporte;
        TextView tvPuntos;

        private String donacionId;

        DonacionViewHolder(View vista) {

            super(vista);

            tvCampana = vista.findViewById(R.id.tvDonacionCampana);
            tvFecha = vista.findViewById(R.id.tvDonacionFecha);
            tvImporte = vista.findViewById(R.id.tvDonacionImporte);
            tvPuntos = vista.findViewById(R.id.tvDonacionPuntos);
        }
    }
}