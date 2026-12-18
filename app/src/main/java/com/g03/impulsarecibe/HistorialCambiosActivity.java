package com.g03.impulsarecibe;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.g03.impulsarecibe.util.ImagenesSolidarias;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistorialCambiosActivity extends AppCompatActivity {

    // Elementos de la pantalla que muestran el estado y la lista de canjes
    private TextView tvEstadoCambios;
    private RecyclerView rvCambios;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    // Prepara la pantalla, la sesión y empieza a cargar los canjes
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_historial_cambios);

        tvEstadoCambios = findViewById(R.id.tvEstadoCambios);
        rvCambios = findViewById(R.id.rvCambios);

        rvCambios.setLayoutManager(new LinearLayoutManager(this));

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (auth.getCurrentUser() == null) {

            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        cargarCambios();
    }

    // Busca en Firestore los canjes del usuario actual
    @SuppressLint("SetTextI18n")
    private void cargarCambios() {

        if (auth.getCurrentUser() == null) {

            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String usuarioUid = auth.getCurrentUser().getUid();

        tvEstadoCambios.setText(R.string.cargando_cambios);

        db.collection("canjes")
                .whereEqualTo("usuarioUid", usuarioUid)
                .get()

                .addOnSuccessListener(this, resultado -> {

                    if (resultado.isEmpty()) {

                        tvEstadoCambios.setText(R.string.sin_cambios);
                        rvCambios.setAdapter(null);
                        return;
                    }

                    CambiosAdapter adapter = new CambiosAdapter();

                    rvCambios.setAdapter(adapter);

                    for (DocumentSnapshot documento : resultado.getDocuments()) {

                        adapter.agregarCambio(documento);
                    }

                    tvEstadoCambios.setText(
                            getString(R.string.cambios_realizados,
                                    resultado.size()));
                })

                .addOnFailureListener(this, error -> {

                    tvEstadoCambios.setText(
                            R.string.error_historial_cambios);

                    Toast.makeText(this,
                            error.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // Recupera la fecha y la pone legible
    private String formatearFecha(DocumentSnapshot documento) {

        Object valor = documento.get("fecha");

        if (!(valor instanceof Timestamp)) {

            return getString(R.string.fecha_no_disponible);
        }

        Date fecha = ((Timestamp) valor).toDate();

        SimpleDateFormat formato = new SimpleDateFormat(
                "dd/MM/yyyy", Locale.forLanguageTag("es-ES"));

        return formato.format(fecha);
    }

    // Convierte los documentos de canje en una tarjeta
    private class CambiosAdapter
            extends RecyclerView.Adapter<CambioViewHolder> {

        private final List<DocumentSnapshot> cambios = new ArrayList<>();

        void agregarCambio(DocumentSnapshot cambio) {

            cambios.add(cambio);
            notifyItemInserted(cambios.size() - 1);
        }

        @NonNull
        @Override
        public CambioViewHolder onCreateViewHolder(
                @NonNull ViewGroup parent, int viewType) {

            View vista = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_cambios, parent, false);

            return new CambioViewHolder(vista);
        }

        @SuppressLint("SetTextI18n")
        @Override
        public void onBindViewHolder(
                @NonNull CambioViewHolder holder, int position) {

            DocumentSnapshot cambio = cambios.get(position);

            holder.canjeId = cambio.getId();

            // Recuperamos los campos definidos en nuestra base de datos
            String regaloId = cambio.getString("regaloId");

            Object puntos = cambio.get("puntosGastados");

            // Compatibilidad con los registros anteriores
            if (puntos == null) {
                puntos = cambio.get("puntosUsados");
            }

            String recompensa = cambio.getString("recompensaTitulo");

            holder.ivRegalo.setImageResource(
                    ImagenesSolidarias.imagenRegalo(recompensa));

            holder.tvRecompensa.setText(recompensa == null
                    ? "Regalo solidario" : recompensa);

            holder.tvFecha.setText(formatearFecha(cambio));

            if (puntos instanceof Number) {

                holder.tvPuntos.setText("Puntos usados: "
                        + ((Number) puntos).longValue());

            } else {

                holder.tvPuntos.setText("Puntos no disponibles");
            }

            String estado = cambio.getString("estado");

            holder.tvEstado.setText(estado == null
                    ? "Canje registrado" : "Estado: " + estado);

            // Buscamos el nombre del regalo mediante su identificador
            if (regaloId != null && !regaloId.isEmpty()) {

                db.collection("regalos")
                        .document(regaloId)
                        .get()

                        .addOnSuccessListener(
                                HistorialCambiosActivity.this, documento -> {

                                    if (cambio.getId().equals(holder.canjeId)
                                            && documento.exists()) {

                                        String nombre = documento.getString("nombre");

                                        if (nombre != null) {
                                            holder.tvRecompensa.setText(nombre);
                                            holder.ivRegalo.setImageResource(
                                                    ImagenesSolidarias.imagenRegalo(nombre));
                                        }
                                    }
                                });
            }
        }

        @Override
        public int getItemCount() {

            return cambios.size();
        }
    }

    private static class CambioViewHolder
            extends RecyclerView.ViewHolder {

        private final ImageView ivRegalo;
        private final TextView tvRecompensa;
        private final TextView tvFecha;
        private final TextView tvPuntos;
        private final TextView tvEstado;

        private String canjeId;

        CambioViewHolder(@NonNull View vista) {

            super(vista);

            ivRegalo = vista.findViewById(R.id.ivCambioRegalo);
            tvRecompensa = vista.findViewById(R.id.tvCambioRecompensa);
            tvFecha = vista.findViewById(R.id.tvCambioFecha);
            tvPuntos = vista.findViewById(R.id.tvCambioPuntos);
            tvEstado = vista.findViewById(R.id.tvCambioEstado);
        }
    }
}