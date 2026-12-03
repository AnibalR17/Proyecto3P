package com.ara.audiovisual.servicio;

/** Error de validación o regla de negocio; el mensaje se muestra tal cual al usuario. */
public class ReglaNegocioException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
