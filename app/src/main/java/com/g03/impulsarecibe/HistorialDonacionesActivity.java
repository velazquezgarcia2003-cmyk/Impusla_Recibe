package com.g03.impulsarecibe;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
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
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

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

        // Carga el diseño activity_historial_donaciones.xml.
        setContentView(R.layout.activity_historial_donaciones);

        // Busca en el XML los elementos que esta pantalla necesita.
        tvEstadoDonaciones = findViewById(R.id.tvEstadoDonaciones);
        rvDonaciones = findViewById(R.id.rvDonaciones);

        // Prepara RecyclerView para presentar los registros verticalmente.
        rvDonaciones.setLayoutManager(new LinearLayoutManager(this));

        // Obtiene Firebase Authentication y Firestore.
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Sin una sesión vuelve a la pantalla de inicio de sesión.
        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        // Carga solo las donaciones de la persona conectada.
        cargarDonaciones();

    }

    // Busca en Firestore los documentos de la colección donaciones que coinciden con el usuario conectado.
    @SuppressLint("SetTextI18n")
    private void cargarDonaciones() {
        assert auth.getCurrentUser() != null;
        String usuarioUid = auth.getCurrentUser().getUid();

        tvEstadoDonaciones.setText("Cargando donaciones...");

        db.collection("donaciones")
                .whereEqualTo("usuarioUid", usuarioUid)
                .get()
                .addOnSuccessListener(resultado -> {
                    if (resultado.isEmpty()) {
                        tvEstadoDonaciones.setText(
                                "Todavía no tienes donaciones");
                        rvDonaciones.setAdapter(null);
                        return;
                    }

                    tvEstadoDonaciones.setText(
                            "Donaciones realizadas: " + resultado.size());

                    // Coloca cada documento de Firestore en una tarjeta.
                    DonacionesAdapter adapter = new DonacionesAdapter();
                    rvDonaciones.setAdapter(adapter);

                    for (DocumentSnapshot documento : resultado.getDocuments()) {
                        adapter.agregar(documento);
                    }
                })
                .addOnFailureListener(error -> {
                    // Informa si Firestore no pudo devolver los datos.
                    tvEstadoDonaciones.setText(
                            "No se pudo cargar el historial");
                    Toast.makeText(
                            this,
                            "Error: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    //Convierte el campo 'fecha' de Firestore en una fecha legible.
private String formatearFecha(DocumentSnapshot documento){

        Date fecha = null;

        //Si no hay fecha se devuelve 'Fecha no disponible'
        if (documento.getTimestamp("fecha") != null) {
            fecha = Objects.requireNonNull(documento.getTimestamp("fecha")).toDate();
        }

        if (fecha == null) {
            return "Fecha no disponible";
        }

        // Devuelve la fecha en formato conocido.
        SimpleDateFormat formato =
            new SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("es-ES"));
        return formato.format(fecha);

    }

    // Transforma las donaciones de Firestore en una fila visual
    private class DonacionesAdapter
            extends RecyclerView.Adapter<DonacionViewHolder> {

        private final java.util.List<DocumentSnapshot> donaciones =
                new java.util.ArrayList<>();

        // Añade una donación a la lista y refresca su representación.
        void agregar(DocumentSnapshot donacion) {
            donaciones.add(donacion);
            notifyItemInserted(donaciones.size() - 1);
        }

        // Crea una tarjeta nueva a partir del XML item_donacion.xml.
        @NonNull
        @Override
        public DonacionViewHolder onCreateViewHolder(
                android.view.ViewGroup parent, int viewType) {
            View vista = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_donacion, parent, false);
            return new DonacionViewHolder(vista);
        }

        // Lee los campos acordados y los muestra en la tarjeta.
        @SuppressLint("SetTextI18n")
        @Override
        public void onBindViewHolder(
                DonacionViewHolder holder, int position) {
            DocumentSnapshot donacion = donaciones.get(position);

            //Coger datos donación en Firestore
            String titulo = donacion.getString("campanaTitulo");
            Number importeEuros = donacion.get("importeEuros", Number.class);
            Long puntos = donacion.getLong("puntosObtenidos");

            holder.tvCampana.setText( // muestra el título
                    titulo != null ? titulo : "Campaña");

            holder.tvFecha.setText(formatearFecha(donacion)); // muestra la fecha

            holder.tvImporte.setText(String.format( // muestra el importe en euros aportado
                    Locale.forLanguageTag("es-ES"),
                    "Importe: %.2f €",
                    importeEuros != null ? importeEuros.doubleValue() : 0.0
            ));

            holder.tvPuntos.setText(puntos == null
                    ? "Puntos no asignados"
                    : "Puntos obtenidos: " + puntos);
        }

        // Informa a RecyclerView de cuántas tarjetas debe mostrar.
        @Override
        public int getItemCount() {
            return donaciones.size();
        }
    }

    // Guardar todas las referencias en una tarjeta para que sea más fácil de consultar.
    private static class DonacionViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvCampana;
        TextView tvFecha;
        TextView tvImporte;
        TextView tvPuntos;

        DonacionViewHolder(View vista) {
            super(vista);

            tvCampana = vista.findViewById(R.id.tvDonacionCampana);
            tvFecha = vista.findViewById(R.id.tvDonacionFecha);
            tvImporte = vista.findViewById(R.id.tvDonacionImporte);
            tvPuntos = vista.findViewById(R.id.tvDonacionPuntos);
        }
    }
}
