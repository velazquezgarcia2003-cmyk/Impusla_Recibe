package com.g03.impulsarecibe.repository;

import com.g03.impulsarecibe.modelo.Campana;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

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

    /** Registra una aportación de demostración en céntimos, sin procesar ningún pago. */
    public Task<Void> aportarSimulado(String campanaId, long importeCent) {
        if (importeCent <= 0) {
            throw new IllegalArgumentException("El importe debe ser mayor que cero");
        }
        com.google.firebase.firestore.DocumentReference referencia =
                db.collection("campanas").document(campanaId);
        return db.runTransaction(transaccion -> {
            DocumentSnapshot documento = transaccion.get(referencia);
            if (!documento.exists()) {
                throw new IllegalStateException("La campaña ya no existe");
            }
            if (!"activa".equalsIgnoreCase(documento.getString("estado"))) {
                throw new IllegalStateException("La campaña ya no está activa");
            }
            Long recaudado = documento.getLong("recaudadoCent");
            long total = recaudado == null ? 0 : recaudado;
            transaccion.update(referencia, "recaudadoCent", total + importeCent);
            return null;
        });
    }
}