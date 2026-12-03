package com.ara.audiovisual.modelo;

import java.io.Serializable;

public class Equipo implements Serializable {
    private static final long serialVersionUID = 1L;

    private final long id;
    private String codigo;
    private String nombre;
    private String marca;
    private String modelo;
    private String ubicacion;
    private EstadoEquipo estado = EstadoEquipo.DISPONIBLE;

    public Equipo(long id, String codigo, String nombre, String marca, String modelo, String ubicacion) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.marca = marca;
        this.modelo = modelo;
        this.ubicacion = ubicacion;
    }

    public long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getMarca() { return marca; }
    public String getModelo() { return modelo; }
    public String getUbicacion() { return ubicacion; }
    public EstadoEquipo getEstado() { return estado; }

    public void actualizar(String codigo, String nombre, String marca, String modelo, String ubicacion) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.marca = marca;
        this.modelo = modelo;
        this.ubicacion = ubicacion;
    }

    public void setEstado(EstadoEquipo estado) { this.estado = estado; }

    @Override
    public String toString() {
        return codigo + " - " + nombre;
    }
}
