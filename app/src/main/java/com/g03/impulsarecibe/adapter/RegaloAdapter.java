package com.g03.impulsarecibe.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.g03.impulsarecibe.R;
import com.g03.impulsarecibe.util.ImagenesSolidarias;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.List;

public class RegaloAdapter extends ArrayAdapter<DocumentSnapshot> {

    private final boolean modoAdmin;

    public RegaloAdapter(Context context, List<DocumentSnapshot> regalos,
                         boolean modoAdmin) {

        super(context, R.layout.item_regalo_visual, regalos);
        this.modoAdmin = modoAdmin;
    }

    // Creamos la fila con la foto, el nombre, los puntos y el stock.
    @NonNull
    @Override
    public View getView(int posicion, View vista, @NonNull ViewGroup padre) {

        if (vista == null) {
            vista = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_regalo_visual, padre, false);
        }

        ImageView ivFoto = vista.findViewById(R.id.ivFotoRegalo);
        TextView tvNombre = vista.findViewById(R.id.tvNombreRegalo);
        TextView tvPuntos = vista.findViewById(R.id.tvPuntosRegalo);
        TextView tvStock = vista.findViewById(R.id.tvStockRegalo);
        TextView tvEstado = vista.findViewById(R.id.tvEstadoRegaloVisual);

        DocumentSnapshot regalo = getItem(posicion);

        if (regalo != null) {

            String nombre = regalo.getString("nombre");
            Long coste = regalo.getLong("costePuntos");
            Long stock = regalo.getLong("stock");

            ivFoto.setImageResource(ImagenesSolidarias.imagenRegalo(nombre));
            tvNombre.setText(nombre == null ? "Regalo solidario" : nombre);

            tvPuntos.setText(coste == null ? "Puntos no disponibles"
                    : coste + " puntos");

            tvStock.setText(stock == null ? "Stock no disponible"
                    : stock > 0 ? "Disponibles: " + stock : "Agotado");

            if (modoAdmin) {

                tvEstado.setVisibility(View.VISIBLE);
                tvEstado.setText(Boolean.TRUE.equals(regalo.getBoolean("activo"))
                        ? "Activo" : "Inactivo");

            } else {

                tvEstado.setVisibility(View.GONE);
            }
        }

        return vista;
    }
}
