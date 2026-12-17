package com.g03.impulsarecibe.repository;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RegaloRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    // Recuperamos todos los regalos para el panel de administración.
    public Task<List<DocumentSnapshot>> listarTodos() {

        return db.collection("regalos")
                .get()
                .continueWith(task ->
                        task.getResult().getDocuments());
    }

    // Guardamos un nuevo regalo en el catálogo.
    public Task<DocumentReference> crear(String nombre, String imagenUrl,
                                         long coste, long stock, boolean activo) {

        Map<String, Object> regalo = new HashMap<>();

        regalo.put("nombre", nombre);
        regalo.put("imagenUrl", imagenUrl);
        regalo.put("costePuntos", coste);
        regalo.put("stock", stock);
        regalo.put("activo", activo);

        return db.collection("regalos").add(regalo);
    }

    // Modificamos el regalo sin perder los canjes registrados.
    public Task<Void> actualizar(String id, String nombre, String imagenUrl,
                                 long coste, long stockAnterior,
                                 long stockNuevo, boolean activo) {

        DocumentReference regaloRef = db.collection("regalos").document(id);

        return db.<Void>runTransaction(transaction -> {

            DocumentSnapshot documento = transaction.get(regaloRef);

            if (!documento.exists()) {

                throw new FirebaseFirestoreException(
                        "El regalo no existe",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }

            Map<String, Object> cambios = new HashMap<>();

            cambios.put("nombre", nombre);
            cambios.put("imagenUrl", imagenUrl);
            cambios.put("costePuntos", coste);
            cambios.put("activo", activo);

            // Si ha cambiado el stock durante la edición,
            // no sobreescribimos el descuento de un canje.
            if (stockNuevo != stockAnterior) {

                Long stockActual = documento.getLong("stock");

                if (stockActual == null || stockActual != stockAnterior) {

                    throw new FirebaseFirestoreException(
                            "El stock ha cambiado. Abre otra vez el regalo.",
                            FirebaseFirestoreException.Code.FAILED_PRECONDITION);
                }

                cambios.put("stock", stockNuevo);
            }

            transaction.update(regaloRef, cambios);

            return null;
        });
    }
}
