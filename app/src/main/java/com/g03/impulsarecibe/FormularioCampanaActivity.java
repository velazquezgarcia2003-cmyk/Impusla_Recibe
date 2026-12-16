package com.g03.impulsarecibe;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.g03.impulsarecibe.modelo.Campana;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;


public class FormularioCampanaActivity extends AppCompatActivity {

    // Campos del formulario y botón para guardar.
    private EditText etTituloCampana;
    private EditText etDescripcionCampana;
    private EditText etMetaEuros;
    private EditText etImagenUrl;
    private Button btnGuardarCampana;

    // Conexiones con la sesión y Firestore.
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    // Si hay valor se está editando una campaña existente.
    private String campanaId;

    // Prepara los controles, verifica que sea admin y carga la campaña si es edición
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario_campana);

        etTituloCampana = findViewById(R.id.etTituloCampana);
        etDescripcionCampana = findViewById(R.id.etDescripcionCampana);
        etMetaEuros = findViewById(R.id.etMetaEuros);
        etImagenUrl = findViewById(R.id.etImagenUrl);
        btnGuardarCampana = findViewById(R.id.btnGuardarCampana);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Recupera el ID enviado por AdminActivity al editar.
        campanaId = getIntent().getStringExtra("campanaId");

        btnGuardarCampana.setEnabled(false);
        comprobarPermisoAdmin();
    }

    // Comprueba en Firestore que tiene rol de admin, si no lo cierra
    @SuppressLint("SetTextI18n")
    private void comprobarPermisoAdmin() {
        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        db.collection("usuarios")
                .document(uid)
                .get()
                .addOnSuccessListener(documento -> {
                    String rol = documento.getString("rol");

                    // Comprueba el rol
                    if (!"admin".equalsIgnoreCase(rol)) {
                        Toast.makeText(this, "No tienes permiso para gestionar campañas",
                                Toast.LENGTH_LONG
                        ).show();
                        finish();
                        return;
                    }

                    btnGuardarCampana.setEnabled(true);
                    btnGuardarCampana.setOnClickListener(v -> guardarCampana());

                    if (campanaId != null) {
                        cargarCampanaParaEditar();
                    } else {
                        btnGuardarCampana.setText("Crear campaña");
                    }
                })
                .addOnFailureListener(error -> {
                    Toast.makeText(this, "No se pudo comprobar el permiso de administración",
                            Toast.LENGTH_LONG
                    ).show();
                    finish();
                });
    }

    // Valída los campos y crea o edita la campaña
    private void guardarCampana() {

        String titulo = etTituloCampana.getText().toString().trim();
        String descripcion = etDescripcionCampana.getText().toString().trim();
        String textoMeta = etMetaEuros.getText().toString().trim().replace(',', '.');
        String imagenUrl = etImagenUrl.getText().toString().trim();

        if (titulo.isEmpty()) { etTituloCampana.setError("Escribe un título");
            return;
        }

        if (descripcion.isEmpty()) { etDescripcionCampana.setError("Escribe una descripción");
            return;
        }

        if (textoMeta.isEmpty()) { etMetaEuros.setError("Escribe el objetivo en euros");
            return;
        }

        final long metaCent;
        try {
            // Convierte euros a céntimos y redondea a dos decimales.
            metaCent = new BigDecimal(textoMeta)
                    .movePointRight(2)
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact();
            if (metaCent <= 0) { etMetaEuros.setError("El objetivo debe ser mayor que cero");
                return;
            }
        } catch (NumberFormatException | ArithmeticException error) {
            etMetaEuros.setError("Escribe un importe válido");
            return;
        }

        btnGuardarCampana.setEnabled(false);

        if (campanaId == null) {
            crearCampana(titulo, descripcion, imagenUrl, metaCent);
        } else {
            actualizarCampana(titulo, descripcion, imagenUrl, metaCent);
        }
    }

    // Crea una nueva campaña
    private void crearCampana(
            String titulo,
            String descripcion,
            String imagenUrl,
            long metaCent
    )
    {
        assert auth.getCurrentUser() != null;
        String uid = auth.getCurrentUser().getUid();

        Campana nueva = new Campana(
                uid,
                titulo,
                descripcion,
                imagenUrl,
                metaCent
        );

        db.collection("campanas")
                .add(nueva)
                .addOnSuccessListener(documento -> {
                    Toast.makeText(this, "Campaña creada",
                            Toast.LENGTH_SHORT
                    ).show();
                    finish();
                })
                .addOnFailureListener(error -> {
                    btnGuardarCampana.setEnabled(true);
                    Toast.makeText(this, "No se pudo crear: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // Comprueba los datos de la campaña en Firestore y los muestra para editarlos
    @SuppressLint("SetTextI18n")
    private void cargarCampanaParaEditar() {
        btnGuardarCampana.setText("Guardar cambios");

        db.collection("campanas")
                .document(campanaId)
                .get()
                .addOnSuccessListener(documento -> {
                    if (!documento.exists()) {
                        Toast.makeText(this, "No se encontró la campaña",
                                Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }

                    etTituloCampana.setText(documento.getString("titulo"));
                    etDescripcionCampana.setText(documento.getString("descripcion"));
                    etImagenUrl.setText(documento.getString("imagenUrl"));

                    // La base de datos guarda el dinero en céntimos y el formulario lo muestra en euros.
                    Number metaGuardada = documento.get("metaCent", Number.class);
                    if (metaGuardada != null) {
                        etMetaEuros.setText(BigDecimal.valueOf(metaGuardada.longValue(), 2)
                                        .setScale(2, RoundingMode.UNNECESSARY)
                                        .toPlainString()
                        );
                    }
                })
                .addOnFailureListener(error -> {
                    Toast.makeText(this, "No se pudo cargar la campaña: " + error.getMessage(),
                            Toast.LENGTH_LONG).show();
                    finish();
                });
    }

    // Actualiza solo los datos editables, se conservan la recaudación y el estado
    private void actualizarCampana(
            String titulo,
            String descripcion,
            String imagenUrl,
            long metaCent
    ) {
        Map<String, Object> cambios = new HashMap<>();
        cambios.put("titulo", titulo);
        cambios.put("descripcion", descripcion);
        cambios.put("imagenUrl", imagenUrl);
        cambios.put("metaCent", metaCent);

        db.collection("campanas")
                .document(campanaId)
                .update(cambios)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Cambios guardados",
                            Toast.LENGTH_SHORT
                    ).show();
                    finish();
                })
                .addOnFailureListener(error -> {
                    btnGuardarCampana.setEnabled(true);
                    Toast.makeText(this, "No se pudieron guardar los cambios: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }


}
