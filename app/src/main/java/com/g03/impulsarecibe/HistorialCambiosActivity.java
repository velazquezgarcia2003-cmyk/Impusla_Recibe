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
        // Carga el diseño de la pantalla al historial
        setContentView(R.layout.activity_historial_cambios);

        // Busca el estado y la lista
        tvEstadoCambios = findViewById(R.id.tvEstadoCambios);
        rvCambios = findViewById(R.id.rvCambios);
        // Configura la lista para mostrar las tarjetas
        rvCambios.setLayoutManager(new LinearLayoutManager(this));

        // Conexión con Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Si no hay sesión vuelve al inicio
        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Carga los canjes del ususario conectado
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

        // Se conserva el nombre de la colección para leer los registros existentes.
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
                            getString(R.string.cambios_realizados, resultado.size()));
                })
                .addOnFailureListener(this, error -> {
                    // Informa si se pudo cargar los datos
                    tvEstadoCambios.setText(R.string.error_historial_cambios);
                    Toast.makeText(this,
                            getString(R.string.error_cargar_historial, error.getLocalizedMessage()),
                            Toast.LENGTH_LONG).show();
                });
    }

    // Recupera la fecha y la pone legible
    private String formatearFecha(DocumentSnapshot documento) {
        com.google.firebase.Timestamp timestamp = documento.getTimestamp("fecha");
        if (timestamp == null) {
            return getString(R.string.fecha_no_disponible);
        }

        Date fecha = timestamp.toDate();
        SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("es-ES"));
        return formato.format(fecha);
    }

    // Convierte los documentos de canje en una tarjeta
    private class CambiosAdapter extends RecyclerView.Adapter<CambioViewHolder> {

        private final List<DocumentSnapshot> cambios = new ArrayList<>();

        // Añade un elemento al listado y lo muestra
        void agregarCambio(DocumentSnapshot cambio) {
            cambios.add(cambio);
            notifyItemInserted(cambios.size() - 1);
        }

        // Infla la tarjeta cuando se necesita
        @NonNull
        @Override
        public CambioViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View vista = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_cambios, parent, false);
            return new CambioViewHolder(vista);
        }

        // Lee los campos del documento y los muestra
        @SuppressLint("SetTextI18n")
        @Override
        public void onBindViewHolder(@NonNull CambioViewHolder holder, int position) {
            DocumentSnapshot cambio = cambios.get(position);

            String recompensa = cambio.getString("recompensaTitulo");
            Number puntosUsados = cambio.get("puntosUsados", Number.class);
            String estado = cambio.getString("estado");

            holder.tvRecompensa.setText(recompensa == null
                    ? getString(R.string.nombre_de_la_recompensa)
                    : recompensa);
            holder.tvFecha.setText(formatearFecha(cambio));
            holder.tvPuntos.setText(getString(
                    R.string.puntos_usados, puntosUsados == null ? 0 : puntosUsados.intValue()));
            holder.tvEstado.setText(getString(
                    R.string.estado_cambio, estado == null ? getString(R.string.pendiente) : estado));
        }

        // Devuelve cuantos documentos se muestran
        @Override
        public int getItemCount() {
            return cambios.size();
        }
    }

    // Guarda las todas las referencias de Firestore en una tarjeta de canjes
    private static class CambioViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvRecompensa;
        private final TextView tvFecha;
        private final TextView tvPuntos;
        private final TextView tvEstado;

        CambioViewHolder(@NonNull View vista) {
            super(vista);
            tvRecompensa = vista.findViewById(R.id.tvCambioRecompensa);
            tvFecha = vista.findViewById(R.id.tvCambioFecha);
            tvPuntos = vista.findViewById(R.id.tvCambioPuntos);
            tvEstado = vista.findViewById(R.id.tvCambioEstado);
        }
    }
}