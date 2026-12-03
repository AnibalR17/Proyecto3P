package com.ara.audiovisual.modelo;

import java.io.Serializable;
import java.time.LocalDateTime;

public class RegistroAuditoria implements Serializable {
    private static final long serialVersionUID = 1L;

    private final long id;
    private final LocalDateTime fechaHora;
    private final String usuario;
    private final TipoAccion tipo;
    private final String detalle;

    public RegistroAuditoria(long id, LocalDateTime fechaHora, String usuario, TipoAccion tipo, String detalle) {
        this.id = id;
        this.fechaHora = fechaHora;
        this.usuario = usuario;
        this.tipo = tipo;
        this.detalle = detalle;
    }

    public long getId() { return id; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public String getUsuario() { return usuario; }
    public TipoAccion getTipo() { return tipo; }
    public String getDetalle() { return detalle; }
}
