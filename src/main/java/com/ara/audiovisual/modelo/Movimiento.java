package com.ara.audiovisual.modelo;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Salida o devolución de un equipo, siempre ligada a un técnico. */
public class Movimiento implements Serializable {
    private static final long serialVersionUID = 1L;

    private final long id;
    private final TipoMovimiento tipo;
    private final long equipoId;
    private final String equipoDescripcion;
    private final long tecnicoId;
    private final String tecnicoNombre;
    private final String responsable;
    private final String evento;
    private final String observaciones;
    private final boolean danado;
    private final long salidaRelacionada;
    private final String registradoPor;
    private final LocalDateTime fechaHora = LocalDateTime.now();
    /** Solo para salidas: true cuando ya fue devuelto. */
    private boolean cerrada;

    public Movimiento(long id, TipoMovimiento tipo, Equipo equipo, Usuario tecnico, String responsable,
                      String evento, String observaciones, boolean danado, long salidaRelacionada,
                      String registradoPor) {
        this.id = id;
        this.tipo = tipo;
        this.equipoId = equipo.getId();
        this.equipoDescripcion = equipo.toString();
        this.tecnicoId = tecnico.getId();
        this.tecnicoNombre = tecnico.getNombre();
        this.responsable = responsable;
        this.evento = evento;
        this.observaciones = observaciones;
        this.danado = danado;
        this.salidaRelacionada = salidaRelacionada;
        this.registradoPor = registradoPor;
    }

    public long getId() { return id; }
    public TipoMovimiento getTipo() { return tipo; }
    public long getEquipoId() { return equipoId; }
    public String getEquipoDescripcion() { return equipoDescripcion; }
    public long getTecnicoId() { return tecnicoId; }
    public String getTecnicoNombre() { return tecnicoNombre; }
    public String getResponsable() { return responsable; }
    public String getEvento() { return evento; }
    public String getObservaciones() { return observaciones; }
    public boolean isDanado() { return danado; }
    public long getSalidaRelacionada() { return salidaRelacionada; }
    public String getRegistradoPor() { return registradoPor; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public boolean isCerrada() { return cerrada; }
    public void setCerrada(boolean cerrada) { this.cerrada = cerrada; }
}
