package com.g03.impulsarecibe.modelo;

import java.util.Date;

public class Usuario {
    private String nombre;
    private String email;
    private String rol;
    private long puntos;
    private Date fechaRegistro;

    public Usuario() {
    }

    // Constructor para crear un usuario nuevo al registrarse
    public Usuario(String nombre, String email, String rol) {
        this.nombre = nombre;
        this.email = email;
        this.rol = rol;
        this.puntos = 0;
        this.fechaRegistro = new Date();
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public long getPuntos() { return puntos; }
    public void setPuntos(long puntos) { this.puntos = puntos; }

    public Date getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(Date fechaRegistro) { this.fechaRegistro = fechaRegistro; }
}