
package com.g03.impulsarecibe.repository;

import android.util.Log;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Map;

public class DonacionRepository {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    public DonacionRepository() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    // Método encargado de registrar una donación
    public Task<Long> donar(String campanaId,
                            long importeCent,
                            String operacionId) {

        FirebaseUser usuario = auth.getCurrentUser();

        // Comprobamos la sesión y el importe
        if (usuario == null) {
            return Tasks.forException(
                    new Exception("Debes iniciar sesión"));
        }

        if (importeCent <= 0) {
            return Tasks.forException(
                    new Exception("El importe debe ser positivo"));
        }

        if (importeCent > 100000000) {
            return Tasks.forException(
                    new Exception("Importe superior al permitido"));
        }

        if (campanaId == null || campanaId.isEmpty()
                || operacionId == null || operacionId.isEmpty()) {

            return Tasks.forException(
                    new Exception("Identificador incorrecto"));
        }

        String uid = usuario.getUid();

        // Otorgamos un punto por cada euro completo
        long puntosOtorgados = importeCent / 100;

        DocumentReference usuarioRef = db.collection("usuarios")
                .document(uid);

        DocumentReference campanaRef = db.collection("campanas")
                .document(campanaId);

        DocumentReference donacionRef = db.collection("donaciones")
                .document(operacionId);

        return db.<Long>runTransaction(transaction -> {

            Log.d("ERROR_DONACION", "1. Comprobando donación");

            // Comprobamos si la donación ya existe
            DocumentSnapshot donacionDoc =
                    transaction.get(donacionRef);

            Log.d("ERROR_DONACION", "2. Donación consultada");

            if (donacionDoc.exists()) {

                Long importeAnterior =
                        donacionDoc.getLong("importeCent");

                Long puntosAnteriores =
                        donacionDoc.getLong("puntosOtorgados");

                if (uid.equals(donacionDoc.getString("usuarioUid"))
                        && campanaId.equals(
                        donacionDoc.getString("campanaId"))
                        && importeAnterior != null
                        && importeAnterior == importeCent
                        && puntosAnteriores != null) {

                    return puntosAnteriores;
                }

                throw new IllegalStateException(
                        "La operación ya existe");
            }

            // Recuperamos los datos del usuario y la campaña
            DocumentSnapshot usuarioDoc =
                    transaction.get(usuarioRef);

            Log.d("ERROR_DONACION", "3. Usuario consultado");

            DocumentSnapshot campanaDoc =
                    transaction.get(campanaRef);

            Log.d("ERROR_DONACION", "4. Campaña consultada");

            if (!usuarioDoc.exists() || !campanaDoc.exists()) {

                throw new IllegalStateException(
                        "No se encontró el usuario o la campaña");
            }

            if (!"activa".equals(campanaDoc.getString("estado"))) {

                throw new IllegalStateException(
                        "La campaña no está activa");
            }

            Long puntosActuales = usuarioDoc.getLong("puntos");

            Long recaudadoActual =
                    campanaDoc.getLong("recaudadoCent");

            if (puntosActuales == null || recaudadoActual == null
                    || puntosActuales < 0 || recaudadoActual < 0) {

                throw new IllegalStateException(
                        "Los datos no son correctos");
            }

            if (Long.MAX_VALUE - puntosActuales < puntosOtorgados
                    || Long.MAX_VALUE - recaudadoActual < importeCent) {

                throw new IllegalStateException(
                        "Se ha superado el importe permitido");
            }

            // Calculamos los nuevos valores
            long nuevosPuntos = puntosActuales + puntosOtorgados;

            long nuevoRecaudado = recaudadoActual + importeCent;

            // Preparamos los datos de la donación
            Map<String, Object> donacion = new HashMap<>();

            donacion.put("usuarioUid", uid);
            donacion.put("campanaId", campanaId);
            donacion.put("importeCent", importeCent);
            donacion.put("puntosOtorgados", puntosOtorgados);

            // Utilizamos la fecha del servidor de Firebase
            donacion.put("fecha", FieldValue.serverTimestamp());

            // Guardamos los tres cambios en la misma transacción
            transaction.set(donacionRef, donacion);

            transaction.update(usuarioRef,
                    "puntos", nuevosPuntos,
                    "ultimaOperacionId", operacionId,
                    "ultimaOperacionTipo", "donacion");

            transaction.update(campanaRef,
                    "recaudadoCent", nuevoRecaudado);

            Log.d("ERROR_DONACION",
                    "5. Cambios preparados para Firebase");

            return puntosOtorgados;

        }).addOnSuccessListener(puntos -> {

            Log.d("ERROR_DONACION",
                    "6. Transacción realizada correctamente");

        }).addOnFailureListener(error -> {

            Log.e("ERROR_DONACION",
                    "Error al realizar la transacción", error);
        });
    }
}
