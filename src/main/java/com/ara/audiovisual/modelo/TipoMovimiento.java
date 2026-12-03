package com.ara.audiovisual.modelo;

public enum TipoMovimiento {
    SALIDA("Salida"),
    DEVOLUCION("Devolución");

    private final String etiqueta;

    TipoMovimiento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
