package com.ara.audiovisual.modelo;

public enum EstadoEquipo {
    DISPONIBLE("Disponible"),
    RESERVADO("Reservado"),
    MANTENIMIENTO("Mantenimiento"),
    PRESTADO("Prestado");

    private final String etiqueta;

    EstadoEquipo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
