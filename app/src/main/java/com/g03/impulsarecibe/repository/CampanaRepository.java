package com.g03.impulsarecibe.repository;

import com.g03.impulsarecibe.modelo.Campana;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CampanaRepository {

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;

    public CampanaRepository() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    public Task<List<Campana>> listarActivas() {
        return db.collection("campanas")
                .whereEqualTo("estado", "activa")
                .get()
                .continueWith(task ->
                        task.getResult().toObjects(Campana.class));
    }

    public Task<Campana> obtenerPorId(String id) {
        return db.collection("campanas")
                .document(id)
                .get()
                .continueWith(task ->
                        task.getResult().toObject(Campana.class));
    }

    // Recuperamos únicamente las campañas del usuario conectado.
    public Task<List<Campana>> listarPropias() {

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            return Tasks.forException(new Exception("Debes iniciar sesión"));
        }

        return db.collection("campanas")
                .whereEqualTo("creadorUid", usuario.getUid())
                .get()
                .continueWith(task ->
                        task.getResult().toObjects(Campana.class));
    }

    // Listado utilizado en el panel de administración.
    public Task<List<Campana>> listarTodas() {

        return db.collection("campanas")
                .get()
                .continueWith(task ->
                        task.getResult().toObjects(Campana.class));
    }

    // Guardamos la campaña vinculada al usuario que la crea.
    public Task<DocumentReference> crear(String titulo, String descripcion,
                                          String imagenUrl, long metaCent) {

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            return Tasks.forException(new Exception("Debes iniciar sesión"));
        }

        Map<String, Object> nueva = new HashMap<>();

        nueva.put("creadorUid", usuario.getUid());
        nueva.put("titulo", titulo);
        nueva.put("descripcion", descripcion);
        nueva.put("imagenUrl", imagenUrl);
        nueva.put("metaCent", metaCent);
        nueva.put("recaudadoCent", 0L);
        nueva.put("estado", "activa");
        nueva.put("creadaEn", FieldValue.serverTimestamp());

        return db.collection("campanas").add(nueva);
    }

    // El usuario únicamente puede editar su propia campaña.
    public Task<Void> editarPropia(String id, String titulo, String descripcion,
                                  String imagenUrl, long metaCent) {

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            return Tasks.forException(new Exception("Debes iniciar sesión"));
        }

        return obtenerPorId(id).onSuccessTask(campana -> {

            if (campana == null ||
                    !usuario.getUid().equals(campana.getCreadorUid())) {

                return Tasks.forException(new Exception("No tienes permiso"));
            }

            return actualizar(id, titulo, descripcion, imagenUrl, metaCent);
        });
    }

    // El administrador también puede editar campañas de otros usuarios.
    public Task<Void> editarComoAdmin(String id, String titulo, String descripcion,
                                     String imagenUrl, long metaCent) {

        return actualizar(id, titulo, descripcion, imagenUrl, metaCent);
    }

    // Actualizamos solamente los campos editables.
    private Task<Void> actualizar(String id, String titulo, String descripcion,
                                  String imagenUrl, long metaCent) {

        Map<String, Object> cambios = new HashMap<>();

        cambios.put("titulo", titulo);
        cambios.put("descripcion", descripcion);
        cambios.put("imagenUrl", imagenUrl);
        cambios.put("metaCent", metaCent);

        return db.collection("campanas").document(id).update(cambios);
    }

    // Conservamos el documento para mantener el historial de donaciones.
    public Task<Void> cambiarEstado(String id, String estado) {

        if (!"finalizada".equals(estado) && !"eliminada".equals(estado)) {
            return Tasks.forException(new Exception("Estado incorrecto"));
        }

        return db.collection("campanas").document(id).update("estado", estado);
    }
}
