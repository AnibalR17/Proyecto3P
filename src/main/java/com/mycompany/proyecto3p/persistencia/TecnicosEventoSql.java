package com.mycompany.proyecto3p.persistencia;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import static com.mycompany.proyecto3p.servicio.ServicioSql.*;

/** Equipo técnico del evento, compartido por eventos, informes y movimientos. */
final class TecnicosEventoSql {
    private TecnicosEventoSql() {}

    static List<TecnicosSql.Tecnico> listarAsignados(Connection conexion, int eventoId) throws SQLException {
        return listar(conexion, """
            SELECT t.id,t.nombre,t.telefono,t.email,t.activo FROM dbo.evento_tecnico et
            JOIN dbo.tecnico t ON t.id=et.tecnico_id WHERE et.evento_id=? ORDER BY t.nombre,t.id
            """, f -> new TecnicosSql.Tecnico(f.getInt(1),f.getString(2),f.getString(3),f.getString(4),f.getBoolean(5)), eventoId);
    }

    static void exigirDisponible(Connection conexion, Integer eventoId, int tecnicoId) throws SQLException {
        var ocupaciones = listar(conexion, """
            SELECT TOP(1) CONCAT(e.nombre,N' (ID ',e.id,N')')
            FROM dbo.evento_tecnico et JOIN dbo.evento e ON e.id=et.evento_id
            WHERE et.tecnico_id=? AND e.id<>? AND e.estado IN ('PENDIENTE','CONFIRMADO')
            ORDER BY e.id
            """, f -> f.getString(1), tecnicoId, eventoId == null ? 0 : eventoId);
        if (!ocupaciones.isEmpty())
            throw new IllegalArgumentException("El técnico ya está asignado al evento «" + ocupaciones.getFirst()
                    + "». Quite esa asignación o finalice/cancele el evento antes de agregarlo a otro.");
    }

    static void guardar(Connection conexion, int eventoId, Collection<Integer> tecnicos) throws SQLException {
        String estado = ReservasSql.estadoEvento(conexion, eventoId);
        var actuales = new LinkedHashSet<>(listarAsignados(conexion, eventoId).stream().map(TecnicosSql.Tecnico::id).toList());
        var elegidos = new LinkedHashSet<>(tecnicos);
        if (elegidos.stream().anyMatch(id -> id == null || id <= 0))
            throw new IllegalArgumentException("Seleccione técnicos válidos.");
        if (actuales.equals(elegidos)) return;
        if (List.of("FINALIZADO", "CANCELADO").contains(estado))
            throw new IllegalArgumentException("No se pueden cambiar los técnicos de un evento finalizado o cancelado.");
        for (Integer tecnicoId : elegidos.stream().sorted().toList()) {
            if (!actuales.contains(tecnicoId)) {
                if (listar(conexion, "SELECT id FROM dbo.tecnico WITH (UPDLOCK,HOLDLOCK) WHERE id=? AND activo=1",
                        f -> f.getInt(1), tecnicoId).isEmpty())
                    throw new IllegalArgumentException("Solo se pueden agregar técnicos activos al evento.");
                // El bloqueo del técnico dura toda la transacción y serializa las asignaciones concurrentes.
                exigirDisponible(conexion, eventoId, tecnicoId);
                ejecutar(conexion, "INSERT dbo.evento_tecnico(evento_id,tecnico_id) VALUES(?,?)", eventoId, tecnicoId);
            }
        }
        for (Integer tecnicoId : actuales) {
            if (!elegidos.contains(tecnicoId)) {
                if (!listar(conexion, """
                        SELECT m.id FROM dbo.movimiento m JOIN dbo.reserva r ON r.id=m.reserva_id
                        WHERE r.evento_id=? AND m.tecnico_id=?
                        """, f -> f.getInt(1), eventoId, tecnicoId).isEmpty())
                    throw new IllegalArgumentException("No se puede quitar un técnico con salidas o devoluciones registradas en el evento.");
                ejecutar(conexion, "DELETE dbo.evento_tecnico WHERE evento_id=? AND tecnico_id=?", eventoId, tecnicoId);
            }
        }
    }

    static void agregar(Connection conexion, int eventoId, int tecnicoId) throws SQLException {
        ReservasSql.estadoEvento(conexion, eventoId);
        var ids = new LinkedHashSet<>(listarAsignados(conexion, eventoId).stream().map(TecnicosSql.Tecnico::id).toList());
        ids.add(tecnicoId);
        guardar(conexion, eventoId, ids);
    }

    static void exigirAsignado(Connection conexion, int reservaId, int tecnicoId) throws SQLException {
        var eventos = listar(conexion, "SELECT evento_id FROM dbo.reserva WHERE id=?", f -> f.getInt(1), reservaId);
        if (eventos.isEmpty()) throw new IllegalArgumentException("La reserva seleccionada ya no existe.");
        int eventoId = eventos.getFirst();
        ReservasSql.estadoEvento(conexion, eventoId);
        if (listar(conexion, """
                SELECT t.id FROM dbo.evento_tecnico et JOIN dbo.tecnico t WITH (UPDLOCK,HOLDLOCK) ON t.id=et.tecnico_id
                WHERE et.evento_id=? AND t.id=? AND t.activo=1
                """, f -> f.getInt(1), eventoId, tecnicoId).isEmpty())
            throw new IllegalArgumentException("Seleccione un técnico activo asignado al evento. Revise la asignación en Eventos.");
    }
}
