package com.g03.impulsarecibe.repository;

import com.g03.impulsarecibe.modelo.Campana;
import com.google.android.gms.tasks.Task;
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
}