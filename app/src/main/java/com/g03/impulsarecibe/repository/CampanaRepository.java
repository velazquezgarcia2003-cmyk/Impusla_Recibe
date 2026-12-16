package com.g03.impulsarecibe.repository;

import com.g03.impulsarecibe.modelo.Campana;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CampanaRepository {

    private final FirebaseFirestore db;

    public CampanaRepository() {
        db = FirebaseFirestore.getInstance();
    }

    public Task<List<Campana>> listarActivas() {
        return db.collection("campanas")
                .whereEqualTo("estado", "activa")
                .get()
                .continueWith(task -> task.getResult().toObjects(Campana.class));
    }

    public Task<Campana> obtenerPorId(String id) {
        return db.collection("campanas")
                .document(id)
                .get()
                .continueWith(task -> task.getResult().toObject(Campana.class));
    }

    /** Registra la aportación y su entrada de historial sin procesar ningún pago real. */
    public Task<Void> aportarSimulado(String campanaId, long importeCent, String usuarioUid) {
        if (importeCent <= 0) {
            throw new IllegalArgumentException("El importe debe ser mayor que cero");
        }
        if (usuarioUid == null || usuarioUid.trim().isEmpty()) {
            throw new IllegalArgumentException("Se necesita un usuario para registrar la aportación");
        }

        DocumentReference referenciaCampana = db.collection("campanas").document(campanaId);
        DocumentReference referenciaDonacion = db.collection("donaciones").document();
        return db.runTransaction(transaccion -> {
            DocumentSnapshot documento = transaccion.get(referenciaCampana);
            if (!documento.exists()) {
                throw new IllegalStateException("La campaña ya no existe");
            }
            if (!"activa".equalsIgnoreCase(documento.getString("estado"))) {
                throw new IllegalStateException("La campaña ya no está activa");
            }

            Long recaudado = documento.getLong("recaudadoCent");
            long total = recaudado == null ? 0 : recaudado;
            transaccion.update(referenciaCampana, "recaudadoCent", total + importeCent);

            Map<String, Object> donacion = new HashMap<>();
            donacion.put("usuarioUid", usuarioUid);
            donacion.put("campanaTitulo", documento.getString("titulo"));
            donacion.put("importeEuros", importeCent / 100.0);
            donacion.put("fecha", FieldValue.serverTimestamp());
            transaccion.set(referenciaDonacion, donacion);
            return null;
        });
    }
}