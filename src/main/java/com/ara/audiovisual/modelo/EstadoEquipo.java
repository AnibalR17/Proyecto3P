package com.ara.audiovisual.modelo;

public enum EstadoEquipo {
    DISPONIBLE("Disponible"),
    RESERVADO("Reservado"),
    MANTENIMIENTO("Mantenimiento"),
    /** Se asigna solo al registrar una salida; vuelve al registrar la devolución. */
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
