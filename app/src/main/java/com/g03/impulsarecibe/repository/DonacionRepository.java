package com.g03.impulsarecibe.repository;

import com.g03.impulsarecibe.modelo.Donacion;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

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

        return db.runTransaction(transaction -> {

            // Comprobamos si la donación ya existe
            DocumentSnapshot donacionDoc =
                    transaction.get(donacionRef);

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

            DocumentSnapshot campanaDoc =
                    transaction.get(campanaRef);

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

            Donacion donacion = new Donacion(
                    uid,
                    campanaId,
                    importeCent,
                    puntosOtorgados
            );

            // Guardamos los tres cambios en la misma transacción
            transaction.set(donacionRef, donacion);

            transaction.update(usuarioRef,
                    "puntos", nuevosPuntos);

            transaction.update(campanaRef,
                    "recaudadoCent", nuevoRecaudado);

            return puntosOtorgados;
        });
    }
}