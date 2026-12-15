package com.g03.impulsarecibe.modelo;

import java.util.Date;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

public class Campana {

    @DocumentId
    private String id;

    private String creadorUid;
    private String titulo;
    private String descripcion;
    private String imagenUrl;
    private String estado;
    private long metaCent;
    private long recaudadoCent;

    @ServerTimestamp
    private Date creadaEn;
    // Constructo sin parametros
    public Campana() {
    }
    // Constructor con parametros para cuando un usuario quiera crear una camapaña nueva
    public Campana(String creadorUid, String titulo,
                   String descripcion, String imagenUrl,
                   long metaCent) {

        this.creadorUid = creadorUid;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.imagenUrl = imagenUrl;
        this.metaCent = metaCent;

        this.recaudadoCent = 0;
        this.estado = "activa";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCreadorUid() {
        return creadorUid;
    }

    public void setCreadorUid(String creadorUid) {
        this.creadorUid = creadorUid;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getImagenUrl() {
        return imagenUrl;
    }

    public void setImagenUrl(String imagenUrl) {
        this.imagenUrl = imagenUrl;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public long getMetaCent() {
        return metaCent;
    }

    public void setMetaCent(long metaCent) {
        this.metaCent = metaCent;
    }

    public long getRecaudadoCent() {
        return recaudadoCent;
    }

    public void setRecaudadoCent(long recaudadoCent) {
        this.recaudadoCent = recaudadoCent;
    }

    public Date getCreadaEn() {
        return creadaEn;
    }

    public void setCreadaEn(Date creadaEn) {
        this.creadaEn = creadaEn;
    }
}