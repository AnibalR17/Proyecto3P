package com.ara.audiovisual.servicio;

import com.ara.audiovisual.modelo.Equipo;
import com.ara.audiovisual.modelo.EstadoEquipo;
import com.ara.audiovisual.modelo.Movimiento;
import com.ara.audiovisual.modelo.TipoAccion;
import com.ara.audiovisual.modelo.TipoMovimiento;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.persistencia.Repositorio;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Salidas y devoluciones de equipos; cada una queda ligada a un técnico. */
public class MovimientoService {
    private final Repositorio repo;
    private final AuditoriaService auditoria;

    MovimientoService(Repositorio repo, AuditoriaService auditoria) {
        this.repo = repo;
        this.auditoria = auditoria;
    }

    public List<Movimiento> listar(Usuario actor) {
        Permisos.exigirActivo(actor);
        auditoria.consulta(actor, "Consultó salidas y devoluciones");
        return repo.leer(d -> {
            List<Movimiento> copia = new ArrayList<>(d.movimientos);
            Collections.reverse(copia);
            return copia;
        });
    }

    /** Salidas que aún no se han devuelto. Uso interno del formulario de devolución. */
    public List<Movimiento> salidasAbiertas(Usuario actor) {
        Permisos.exigirActivo(actor);
        return repo.leer(d -> d.movimientos.stream()
                .filter(m -> m.getTipo() == TipoMovimiento.SALIDA && !m.isCerrada()).toList());
    }

    public Movimiento registrarSalida(Usuario actor, long equipoId, long tecnicoId, String responsable,
                                      String evento, String observaciones) {
        Permisos.exigirEscritura(actor);
        if (responsable == null || responsable.isBlank()) {
            throw new ReglaNegocioException("Indique quién recibe el equipo (responsable).");
        }
        if (evento == null || evento.isBlank()) {
            throw new ReglaNegocioException("Indique el evento al que se destina el equipo.");
        }
        return repo.escribir(d -> {
            Equipo eq = buscarEquipo(d.equipos, equipoId);
            Usuario tecnico = buscarTecnico(d.usuarios, tecnicoId);
            if (eq.getEstado() != EstadoEquipo.DISPONIBLE && eq.getEstado() != EstadoEquipo.RESERVADO) {
                throw new ReglaNegocioException("El equipo " + eq + " no puede salir: estado " + eq.getEstado() + ".");
            }
            Movimiento m = new Movimiento(d.nuevoId(), TipoMovimiento.SALIDA, eq, tecnico, responsable.trim(),
                    evento.trim(), limpio(observaciones), false, 0, actor.getUsername());
            d.movimientos.add(m);
            eq.setEstado(EstadoEquipo.PRESTADO);
            AuditoriaService.anotar(d, actor.getUsername(), TipoAccion.ESCRITURA,
                    "Registró salida de " + eq + " (técnico " + tecnico.getUsername() + ", evento " + evento.trim() + ")");
            return m;
        });
    }

    /** Registra la devolución de una salida abierta. Si vuelve dañado, el equipo pasa a Mantenimiento. */
    public Movimiento registrarDevolucion(Usuario actor, long salidaId, long tecnicoId, boolean danado,
                                          String observaciones) {
        Permisos.exigirEscritura(actor);
        if (danado && (observaciones == null || observaciones.isBlank())) {
            throw new ReglaNegocioException("Describa el daño en las observaciones.");
        }
        return repo.escribir(d -> {
            Movimiento salida = d.movimientos.stream()
                    .filter(m -> m.getId() == salidaId && m.getTipo() == TipoMovimiento.SALIDA)
                    .findFirst().orElseThrow(() -> new ReglaNegocioException("La salida no existe."));
            if (salida.isCerrada()) {
                throw new ReglaNegocioException("Esa salida ya fue devuelta.");
            }
            Equipo eq = buscarEquipo(d.equipos, salida.getEquipoId());
            Usuario tecnico = buscarTecnico(d.usuarios, tecnicoId);
            Movimiento dev = new Movimiento(d.nuevoId(), TipoMovimiento.DEVOLUCION, eq, tecnico,
                    salida.getResponsable(), salida.getEvento(), limpio(observaciones), danado,
                    salida.getId(), actor.getUsername());
            d.movimientos.add(dev);
            salida.setCerrada(true);
            eq.setEstado(danado ? EstadoEquipo.MANTENIMIENTO : EstadoEquipo.DISPONIBLE);
            AuditoriaService.anotar(d, actor.getUsername(), TipoAccion.ESCRITURA,
                    "Registró devolución de " + eq + (danado ? " con daño" : "")
                            + " (técnico " + tecnico.getUsername() + ")");
            return dev;
        });
    }

    private static String limpio(String s) {
        return s == null ? "" : s.trim();
    }

    private static Equipo buscarEquipo(List<Equipo> lista, long id) {
        return lista.stream().filter(e -> e.getId() == id).findFirst()
                .orElseThrow(() -> new ReglaNegocioException("El equipo ya no existe."));
    }

    private static Usuario buscarTecnico(List<Usuario> lista, long id) {
        Usuario u = lista.stream().filter(x -> x.getId() == id).findFirst()
                .orElseThrow(() -> new ReglaNegocioException("Seleccione un técnico válido."));
        if (!u.isActivo() || !u.getRol().puedeEscribir()) {
            throw new ReglaNegocioException("El técnico seleccionado no está activo o no tiene rol Editor/Administrador.");
        }
        return u;
    }
}
