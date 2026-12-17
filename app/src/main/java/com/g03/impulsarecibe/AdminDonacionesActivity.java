package com.g03.impulsarecibe;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminDonacionesActivity extends AppCompatActivity {

    private TextView tvEstadoDonacionesAdmin;
    private ListView lvDonacionesAdmin;
    private Button btnActualizarDonaciones;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private int numeroConsulta;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_donaciones);

        tvEstadoDonacionesAdmin = findViewById(R.id.tvEstadoDonacionesAdmin);
        lvDonacionesAdmin = findViewById(R.id.lvDonacionesAdmin);
        btnActualizarDonaciones = findViewById(R.id.btnActualizarDonaciones);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnActualizarDonaciones.setOnClickListener(v -> comprobarPermiso());
    }

    @Override
    protected void onResume() {

        super.onResume();
        comprobarPermiso();
    }

    @Override
    protected void onStop() {

        // Vaciamos el listado al salir de esta pantalla.
        numeroConsulta++;
        lvDonacionesAdmin.setAdapter(null);
        super.onStop();
    }

    // Comprobamos la sesión y el rol antes de consultar las donaciones.
    private void comprobarPermiso() {

        final int consulta = ++numeroConsulta;
        lvDonacionesAdmin.setAdapter(null);
        btnActualizarDonaciones.setEnabled(false);
        tvEstadoDonacionesAdmin.setText("Comprobando permisos...");

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String uid = usuario.getUid();

        db.collection("usuarios")
                .document(uid)
                .get(Source.SERVER)
                .addOnSuccessListener(this, documento -> {

                    if (!consultaVigente(uid, consulta)) {
                        return;
                    }

                    if (!"admin".equals(documento.getString("rol"))) {

                        Toast.makeText(this, "No tienes permiso",
                                Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }

                    cargarDonaciones(uid, consulta);
                })
                .addOnFailureListener(this, error -> {
                    if (consultaVigente(uid, consulta)) {
                        mostrarError("No se pudo comprobar el permiso");
                    }
                });
    }

    // Consultamos las donaciones sin filtrar por el UID del administrador.
    private void cargarDonaciones(String uid, int consulta) {

        tvEstadoDonacionesAdmin.setText("Cargando donaciones...");

        db.collection("donaciones")
                .get(Source.SERVER)
                .addOnSuccessListener(this, resultado -> {

                    if (!consultaVigente(uid, consulta)) {
                        return;
                    }

                    List<DocumentSnapshot> donaciones =
                            new ArrayList<>(resultado.getDocuments());

                    if (donaciones.isEmpty()) {
                        mostrarDonaciones(donaciones, new HashMap<>());
                        return;
                    }

                    // Mostramos las aportaciones más recientes primero.
                    donaciones.sort((a, b) ->
                            Long.compare(fechaMillis(b), fechaMillis(a)));

                    cargarTitulos(donaciones, uid, consulta);
                })
                .addOnFailureListener(this, error -> {

                    if (consultaVigente(uid, consulta)) {
                        mostrarError("No se pudieron cargar las donaciones");
                    }
                });
    }

    // Obtenemos los títulos para identificar mejor las campañas.
    private void cargarTitulos(List<DocumentSnapshot> donaciones,
                               String uid, int consulta) {

        db.collection("campanas")
                .get(Source.SERVER)
                .addOnSuccessListener(this, resultado -> {

                    if (!consultaVigente(uid, consulta)) {
                        return;
                    }

                    Map<String, String> titulos = new HashMap<>();

                    for (DocumentSnapshot campana : resultado.getDocuments()) {
                        titulos.put(campana.getId(),
                                texto(campana, "titulo", "Campaña sin título"));
                    }

                    mostrarDonaciones(donaciones, titulos);
                })
                .addOnFailureListener(this, error -> {

                    if (consultaVigente(uid, consulta)) {
                        // Si no se cargan los títulos, conservamos el ID.
                        mostrarDonaciones(donaciones, new HashMap<>());
                    }
                });
    }

    private void mostrarDonaciones(List<DocumentSnapshot> donaciones,
                                  Map<String, String> titulos) {

        ArrayList<String> textos = new ArrayList<>();

        for (DocumentSnapshot donacion : donaciones) {

            String campanaId =
                    texto(donacion, "campanaId", "No disponible");

            String titulo = titulos.get(campanaId);

            if (titulo == null) {
                titulo = texto(donacion, "campanaTitulo", "Campaña");
            }

            String importe = formatearImporte(donacion);
            Object puntos = donacion.get("puntosOtorgados");

            if (!(puntos instanceof Number)) {
                puntos = donacion.get("puntosObtenidos");
            }

            String puntosTexto = puntos instanceof Number
                    ? String.valueOf(((Number) puntos).longValue())
                    : "No disponibles";

            // Usamos identificadores, sin consultar correos ni otros perfiles.
            textos.add(titulo
                    + "\nImporte: " + importe
                    + "\nPuntos: " + puntosTexto
                    + "\nFecha: " + formatearFecha(donacion)
                    + "\nCampaña ID: " + campanaId
                    + "\nDonante UID: "
                    + texto(donacion, "usuarioUid", "No disponible")
                    + "\nOperación: " + donacion.getId());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                R.layout.item_admin_donacion,
                R.id.tvResumenDonacionAdmin, textos);

        lvDonacionesAdmin.setAdapter(adapter);

        tvEstadoDonacionesAdmin.setText(donaciones.isEmpty()
                ? "Todavía no hay donaciones"
                : "Donaciones registradas: " + donaciones.size());

        btnActualizarDonaciones.setEnabled(true);
    }

    // Convertimos los céntimos a euros solo para mostrarlos.
    private String formatearImporte(DocumentSnapshot donacion) {

        Object importeCent = donacion.get("importeCent");

        if (importeCent instanceof Number) {
            return String.format(Locale.forLanguageTag("es-ES"),
                    "%.2f €", ((Number) importeCent).longValue() / 100.0);
        }

        // Compatibilidad con los documentos de prueba anteriores.
        Object importeAnterior = donacion.get("importeEuros");

        if (importeAnterior instanceof Number) {
            return String.format(Locale.forLanguageTag("es-ES"),
                    "%.2f €", ((Number) importeAnterior).doubleValue());
        }

        return "No disponible";
    }

    private long fechaMillis(DocumentSnapshot donacion) {

        Object fecha = donacion.get("fecha");

        if (fecha instanceof Timestamp) {
            return ((Timestamp) fecha).toDate().getTime();
        }

        return Long.MIN_VALUE;
    }

    private String formatearFecha(DocumentSnapshot donacion) {

        Object fecha = donacion.get("fecha");

        if (!(fecha instanceof Timestamp)) {
            return "No disponible";
        }

        SimpleDateFormat formato = new SimpleDateFormat(
                "dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-ES"));

        return formato.format(((Timestamp) fecha).toDate());
    }

    private String texto(DocumentSnapshot documento,
                         String campo, String defecto) {

        Object valor = documento.get(campo);

        return valor instanceof String && !((String) valor).isEmpty()
                ? (String) valor : defecto;
    }

    // Ignoramos respuestas antiguas cuando se cambia de cuenta o pantalla.
    private boolean consultaVigente(String uid, int consulta) {

        FirebaseUser usuario = auth.getCurrentUser();

        return !isFinishing()
                && !isDestroyed()
                && usuario != null
                && uid.equals(usuario.getUid())
                && consulta == numeroConsulta;
    }

    private void mostrarError(String mensaje) {

        lvDonacionesAdmin.setAdapter(null);
        tvEstadoDonacionesAdmin.setText(mensaje);
        btnActualizarDonaciones.setEnabled(true);
    }
}
