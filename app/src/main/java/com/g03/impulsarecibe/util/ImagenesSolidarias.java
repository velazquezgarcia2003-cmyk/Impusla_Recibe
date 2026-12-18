package com.g03.impulsarecibe.util;

import android.widget.ImageView;

import com.g03.impulsarecibe.R;

import java.text.Normalizer;
import java.util.Locale;

public class ImagenesSolidarias {

    // Seleccionamos una imagen del proyecto según el nombre del regalo.
    public static int imagenRegalo(String nombre) {

        String texto = normalizar(nombre);

        if (texto.contains("bolsa") || texto.contains("tote")) {
            return R.drawable.ir_regalo_bolsa;
        }

        if (texto.contains("taza")) {
            return R.drawable.ir_regalo_taza;
        }

        if (texto.contains("peluche") || texto.contains("osito")
                || texto.contains("oso")) {
            return R.drawable.ir_regalo_peluche;
        }

        if (texto.contains("bufanda")) {
            return R.drawable.ir_regalo_bufanda;
        }

        if (texto.contains("gorra")) {
            return R.drawable.ir_regalo_gorra;
        }

        return R.drawable.ir_regalos_varios;
    }

    // Buscamos primero por título y, si no coincide, por descripción.
    public static int imagenCampana(String titulo, String descripcion) {

        int imagen = buscarCampana(normalizar(titulo));

        if (imagen == 0) {
            imagen = buscarCampana(normalizar(descripcion));
        }

        return imagen == 0 ? R.drawable.ir_logo : imagen;
    }

    private static int buscarCampana(String texto) {

        if (texto.contains("escolar") || texto.contains("colegio")
                || texto.contains("escuela") || texto.contains("educacion")) {
            return R.drawable.ir_campana_escolar;
        }

        if (texto.contains("animal") || texto.contains("mascota")
                || texto.contains("perro") || texto.contains("gato")
                || texto.contains("protectora")) {
            return R.drawable.ir_campana_animales;
        }

        if (texto.contains("famil") || texto.contains("alimento")
                || texto.contains("comida") || texto.contains("banco de alimentos")) {
            return R.drawable.ir_campana_familias;
        }

        return 0;
    }

    public static void mostrarCampana(ImageView vista, String titulo,
                                       String descripcion) {

        int imagen = imagenCampana(titulo, descripcion);

        vista.setScaleType(imagen == R.drawable.ir_logo
                ? ImageView.ScaleType.FIT_CENTER
                : ImageView.ScaleType.CENTER_CROP);

        vista.setImageResource(imagen);
    }

    // Así coinciden los nombres aunque tengan tildes o mayúsculas.
    private static String normalizar(String texto) {

        if (texto == null) {
            return "";
        }

        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }
}
