package com.g03.impulsarecibe.adapter;

// Importamos las clases necesarias de Android
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ImageView;

// Importamos las clases necesarias para trabajar con RecyclerView
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

// Importamos los recursos y nuestra clase Campana
import com.g03.impulsarecibe.R;
import com.g03.impulsarecibe.modelo.Campana;
import com.g03.impulsarecibe.util.ImagenesSolidarias;

// Importamos las clases para trabajar con listas
// y dar formato a los importes
import java.util.List;
import java.util.Locale;


public class CampanaAdapter extends
        RecyclerView.Adapter<CampanaAdapter.CampanaViewHolder> {

    private List<Campana> campanas;
    // Interfaz para avisar cuando el usuario pulsa una campaña
    public interface OnCampanaClickListener {

        void onCampanaClick(Campana campana);
    }
    private OnCampanaClickListener listener;

    public CampanaAdapter(List<Campana> campanas) {
        this(campanas, null);
    }

    public CampanaAdapter(List<Campana> campanas, OnCampanaClickListener listener) {
        this.campanas = campanas;
        this.listener = listener;
    }

    // Método que Android ejecuta cuando necesita crear
    // una nueva fila para mostrar una campaña
    @NonNull
    @Override
    public CampanaViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View vista = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_campana, parent, false);

        // Creamos un ViewHolder para guardar las referencias
        // a los elementos visuales de esta fila
        return new CampanaViewHolder(vista);
    }

    // Método que coloca los datos de una campaña
    // en los elementos visuales de su fila
    @Override
    public void onBindViewHolder(
            @NonNull CampanaViewHolder holder, int position) {

        // Recuperamos la campaña de la posición correspondiente
        Campana campana = campanas.get(position);

        // Mostramos el título y la descripción
        holder.tvTitulo.setText(campana.getTitulo());
        holder.tvDescripcion.setText(campana.getDescripcion());

        ImagenesSolidarias.mostrarCampana(holder.ivCampana,
                campana.getTitulo(), campana.getDescripcion());


        // PENDIENTE REVISION !!!!!!
        String recaudacion = String.format(
                new Locale("es", "ES"),
                "%.2f € de %.2f €",
                campana.getRecaudadoCent() / 100.0,
                campana.getMetaCent() / 100.0
        );


        // Mostramos también el estado de cada campaña.
        holder.tvRecaudacion.setText(recaudacion + " · " + campana.getEstado());


        // Detectamos cuándo el usuario pulsa sobre la fila
        holder.itemView.setOnClickListener(v -> {

            // Enviamos la campaña seleccionada a la Activity
            if (listener != null) {
                listener.onCampanaClick(campana);
            }
        });
    }

    // Indicamos a RecyclerView cuántas campañas contiene nuestra lista

    @Override
    public int getItemCount() {
        return campanas.size();
    }

    // Clase interna que guarda los elementos visuales de cada fila de la lista
    public static class CampanaViewHolder
            extends RecyclerView.ViewHolder {

        ImageView ivCampana;
        TextView tvTitulo;
        TextView tvDescripcion;
        TextView tvRecaudacion;

        // Constructor que recibe la vista de una campaña
        public CampanaViewHolder(@NonNull View itemView) {

            super(itemView);

            // Vinculo los elementos visuales con sus identificadores del archivo item_campana.xml

            ivCampana = itemView.findViewById(R.id.ivCampanaFoto);

            tvTitulo = itemView.findViewById(
                    R.id.tvTituloCampana);

            tvDescripcion = itemView.findViewById(
                    R.id.tvDescripcionCampana);

            tvRecaudacion = itemView.findViewById(
                    R.id.tvRecaudacion);
        }
    }
}