package com.ara.audiovisual.modelo;

/** Roles definidos en el documento: Lector, Editor y Administrador. */
public enum Rol {
    LECTOR("Lector", false, false),
    EDITOR("Editor", true, false),
    ADMINISTRADOR("Administrador", true, true);

    private final String etiqueta;
    private final boolean escritura;
    private final boolean admin;

    Rol(String etiqueta, boolean escritura, boolean admin) {
        this.etiqueta = etiqueta;
        this.escritura = escritura;
        this.admin = admin;
    }

    public boolean puedeEscribir() {
        return escritura;
    }

    public boolean esAdmin() {
        return admin;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
