package com.g03.impulsarecibe.modelo;

import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;

public class Donacion {

    // Datos que guardaremos en Firestore
    private String usuarioUid;
    private String campanaId;
    private long importeCent;
    private long puntosOtorgados;

    @ServerTimestamp
    private Date fecha;

    // Constructor vacío para Firebase
    public Donacion() {
    }

    // Constructor para registrar una donación nueva. Separado en parrafos para ver mejor codigo
    public Donacion(String usuarioUid, String campanaId,
                    long importeCent, long puntosOtorgados) {

        this.usuarioUid = usuarioUid;
        this.campanaId = campanaId;
        this.importeCent = importeCent;
        this.puntosOtorgados = puntosOtorgados;
    }

    public String getUsuarioUid() {
        return usuarioUid;
    }

    public void setUsuarioUid(String usuarioUid) {
        this.usuarioUid = usuarioUid;
    }

    public String getCampanaId() {
        return campanaId;
    }

    public void setCampanaId(String campanaId) {
        this.campanaId = campanaId;
    }

    public long getImporteCent() {
        return importeCent;
    }

    public void setImporteCent(long importeCent) {
        this.importeCent = importeCent;
    }

    public long getPuntosOtorgados() {
        return puntosOtorgados;
    }

    public void setPuntosOtorgados(long puntosOtorgados) {
        this.puntosOtorgados = puntosOtorgados;
    }

    public Date getFecha() {
        return fecha;
    }

    public void setFecha(Date fecha) {
        this.fecha = fecha;
    }
}