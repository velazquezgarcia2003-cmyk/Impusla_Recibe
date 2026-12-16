
package com.g03.impulsarecibe.repository;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.HashMap;
import java.util.Map;
import java.util.List;

public class CanjeRepository {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    public CanjeRepository() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    // Recuperamos los regalos activos
    public Task<List<DocumentSnapshot>> listarActivos() {

        return db.collection("regalos")
                .whereEqualTo("activo", true)
                .get()
                .continueWith(task ->
                        task.getResult().getDocuments());
    }

    // Método encargado de realizar el canje
    public Task<Long> canjear(String regaloId,
                              long costeConfirmado,
                              String operacionId) {

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {

            return Tasks.forException(
                    new Exception("Debes iniciar sesión"));
        }

        if (regaloId == null || regaloId.isEmpty()
                || operacionId == null || operacionId.isEmpty()
                || costeConfirmado <= 0) {

            return Tasks.forException(
                    new Exception("Operación incorrecta"));
        }

        String uid = usuario.getUid();

        DocumentReference usuarioRef = db.collection("usuarios")
                .document(uid);

        DocumentReference regaloRef = db.collection("regalos")
                .document(regaloId);

        DocumentReference canjeRef = db.collection("canjes")
                .document(operacionId);

        return db.runTransaction(transaction -> {

            // Comprobamos si el canje ya se ha registrado
            DocumentSnapshot canjeDoc = transaction.get(canjeRef);

            if (canjeDoc.exists()) {

                Long puntosGastados =
                        canjeDoc.getLong("puntosGastados");

                if (uid.equals(canjeDoc.getString("usuarioUid"))
                        && regaloId.equals(
                        canjeDoc.getString("regaloId"))
                        && puntosGastados != null
                        && puntosGastados == costeConfirmado) {

                    return puntosGastados;
                }

                throw errorCanje("La operación ya existe");
            }

            // Recuperamos los datos del usuario y del regalo
            DocumentSnapshot usuarioDoc =
                    transaction.get(usuarioRef);

            DocumentSnapshot regaloDoc =
                    transaction.get(regaloRef);

            if (!usuarioDoc.exists() || !regaloDoc.exists()) {

                throw errorCanje(
                        "No se encontró el usuario o el regalo");
            }

            Long puntos = usuarioDoc.getLong("puntos");
            Long coste = regaloDoc.getLong("costePuntos");
            Long stock = regaloDoc.getLong("stock");

            Boolean activo = regaloDoc.getBoolean("activo");

            // Comprobamos si el regalo está disponible
            if (!Boolean.TRUE.equals(activo)
                    || stock == null || stock <= 0) {

                throw errorCanje("Regalo no disponible");
            }

            if (coste == null || coste <= 0
                    || coste != costeConfirmado) {

                throw errorCanje(
                        "El coste del regalo ha cambiado");
            }

            // Comprobamos si tenemos puntos suficientes
            if (puntos == null || puntos < coste) {

                throw errorCanje(
                        "No tienes suficientes puntos");
            }

            // Guardamos los datos del canje
            Map<String, Object> canje = new HashMap<>();

            canje.put("usuarioUid", uid);
            canje.put("regaloId", regaloId);
            canje.put("puntosGastados", coste);
            canje.put("fecha", FieldValue.serverTimestamp());

            // Realizamos los tres cambios en la misma transacción
            transaction.set(canjeRef, canje);

            // Relacionamos el descuento de puntos con el canje
            transaction.update(usuarioRef,
                    "puntos", puntos - coste,
                    "ultimaOperacionId", operacionId,
                    "ultimaOperacionTipo", "canje");

            transaction.update(regaloRef,
                    "stock", stock - 1);

            return coste;
        });
    }

    // Identificamos los errores de validación del canje
    private FirebaseFirestoreException errorCanje(String mensaje) {

        return new FirebaseFirestoreException(
                mensaje,
                FirebaseFirestoreException.Code.FAILED_PRECONDITION);
    }
}
