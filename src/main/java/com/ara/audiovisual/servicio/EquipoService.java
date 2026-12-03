package com.ara.audiovisual.servicio;

import com.ara.audiovisual.modelo.Equipo;
import com.ara.audiovisual.modelo.EstadoEquipo;
import com.ara.audiovisual.modelo.TipoAccion;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.persistencia.Repositorio;
import java.util.ArrayList;
import java.util.List;

public class EquipoService {
    private final Repositorio repo;
    private final AuditoriaService auditoria;

    EquipoService(Repositorio repo, AuditoriaService auditoria) {
        this.repo = repo;
        this.auditoria = auditoria;
    }

    /** Cualquier rol puede consultar el inventario. */
    public List<Equipo> listar(Usuario actor) {
        Permisos.exigirActivo(actor);
        auditoria.consulta(actor, "Consultó el inventario");
        return repo.leer(d -> new ArrayList<>(d.equipos));
    }

    /** Equipos que pueden salir (disponibles o reservados). Uso interno de los formularios. */
    public List<Equipo> paraSalida(Usuario actor) {
        Permisos.exigirActivo(actor);
        return repo.leer(d -> d.equipos.stream()
                .filter(e -> e.getEstado() == EstadoEquipo.DISPONIBLE || e.getEstado() == EstadoEquipo.RESERVADO)
                .toList());
    }

    public Equipo crear(Usuario actor, String codigo, String nombre, String marca, String modelo, String ubicacion) {
        Permisos.exigirEscritura(actor);
        String cod = validar(codigo, nombre);
        return repo.escribir(d -> {
            if (d.equipos.stream().anyMatch(e -> e.getCodigo().equalsIgnoreCase(cod))) {
                throw new ReglaNegocioException("Ya existe un equipo con el código " + cod + ".");
            }
            Equipo eq = new Equipo(d.nuevoId(), cod, nombre.trim(), limpio(marca), limpio(modelo), limpio(ubicacion));
            d.equipos.add(eq);
            AuditoriaService.anotar(d, actor.getUsername(), TipoAccion.ESCRITURA, "Registró el equipo " + eq);
            return eq;
        });
    }

    public void modificar(Usuario actor, long id, String codigo, String nombre, String marca, String modelo,
                          String ubicacion) {
        Permisos.exigirEscritura(actor);
        String cod = validar(codigo, nombre);
        repo.escribir(d -> {
            Equipo eq = buscar(d.equipos, id);
            if (d.equipos.stream().anyMatch(e -> e.getId() != id && e.getCodigo().equalsIgnoreCase(cod))) {
                throw new ReglaNegocioException("Ya existe otro equipo con el código " + cod + ".");
            }
            eq.actualizar(cod, nombre.trim(), limpio(marca), limpio(modelo), limpio(ubicacion));
            AuditoriaService.anotar(d, actor.getUsername(), TipoAccion.ESCRITURA, "Modificó el equipo " + eq);
            return null;
        });
    }

    /** Cambia entre Disponible, Reservado y Mantenimiento. "Prestado" solo lo fija una salida. */
    public void cambiarEstado(Usuario actor, long id, EstadoEquipo nuevo) {
        Permisos.exigirEscritura(actor);
        if (nuevo == EstadoEquipo.PRESTADO) {
            throw new ReglaNegocioException("El estado Prestado solo se asigna registrando una salida.");
        }
        repo.escribir(d -> {
            Equipo eq = buscar(d.equipos, id);
            if (eq.getEstado() == EstadoEquipo.PRESTADO) {
                throw new ReglaNegocioException("El equipo está prestado; registre primero su devolución.");
            }
            EstadoEquipo anterior = eq.getEstado();
            eq.setEstado(nuevo);
            AuditoriaService.anotar(d, actor.getUsername(), TipoAccion.ESCRITURA,
                    "Cambió el estado de " + eq + " de " + anterior + " a " + nuevo);
            return null;
        });
    }

    private static String validar(String codigo, String nombre) {
        if (codigo == null || codigo.isBlank()) {
            throw new ReglaNegocioException("El código es obligatorio.");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("El nombre es obligatorio.");
        }
        return codigo.trim().toUpperCase();
    }

    private static String limpio(String s) {
        return s == null ? "" : s.trim();
    }

    private static Equipo buscar(List<Equipo> lista, long id) {
        return lista.stream().filter(e -> e.getId() == id).findFirst()
                .orElseThrow(() -> new ReglaNegocioException("El equipo ya no existe."));
    }
}
