package com.ara.audiovisual.modelo;

import java.io.Serializable;
import java.time.LocalDateTime;

public class Usuario implements Serializable {
    private static final long serialVersionUID = 1L;

    private final long id;
    private final String username;
    private String nombre;
    private Rol rol;
    private byte[] sal;
    private byte[] hash;
    private boolean activo = true;
    private boolean debeCambiarClave = true;
    private final String creadoPor;
    private final LocalDateTime creadoEn = LocalDateTime.now();

    public Usuario(long id, String username, String nombre, Rol rol, byte[] sal, byte[] hash, String creadoPor) {
        this.id = id;
        this.username = username;
        this.nombre = nombre;
        this.rol = rol;
        this.sal = sal;
        this.hash = hash;
        this.creadoPor = creadoPor;
    }

    public long getId() { return id; }
    public String getUsername() { return username; }
    public String getNombre() { return nombre; }
    public Rol getRol() { return rol; }
    public byte[] getSal() { return sal; }
    public byte[] getHash() { return hash; }
    public boolean isActivo() { return activo; }
    public boolean isDebeCambiarClave() { return debeCambiarClave; }
    public String getCreadoPor() { return creadoPor; }
    public LocalDateTime getCreadoEn() { return creadoEn; }

    public void setActivo(boolean activo) { this.activo = activo; }
    public void setDebeCambiarClave(boolean v) { this.debeCambiarClave = v; }

    public void setClave(byte[] sal, byte[] hash) {
        this.sal = sal;
        this.hash = hash;
    }

    @Override
    public String toString() {
        return nombre + " (" + username + ")";
    }
}
