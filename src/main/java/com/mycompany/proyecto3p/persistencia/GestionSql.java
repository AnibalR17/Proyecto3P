package com.mycompany.proyecto3p.persistencia;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.List;
import static com.mycompany.proyecto3p.servicio.ServicioSql.*;

/** Consultas y escrituras de los formularios originales de inventario y eventos. */
public class GestionSql {
    private final ServicioSql servicio;
    private final Usuario usuario;
    public GestionSql(ServicioSql servicio, Usuario usuario) { this.servicio = servicio; this.usuario = usuario; }

    public record Unidad(int id, String codigo, String categoria, String marca, String modelo,
                         String estado, String estadoVisible, String ubicacion, String detalles, int equipoId,
                         boolean reservada) {}
    public record Evento(int id, String nombre, LocalDateTime inicio, LocalDateTime fin, String lugar,
                         String responsable, String solicitante, String area, String descripcion, String estado,
                         int margenAntesMin, int margenDespuesMin) {}
    public record AsignacionUnidad(String evento, String solicitud, LocalDateTime inicio,
                                  LocalDateTime fin, String tecnicos) {}

    public void validarTecnicoEvento(Integer eventoId, int tecnicoId) {
        servicio.consultar(usuario, conexion -> {
            TecnicosEventoSql.exigirDisponible(conexion, eventoId, tecnicoId);
            auditar(conexion, "CONSULTA", "evento_tecnico", "tecnico:" + tecnicoId);
            return null;
        });
    }

    public List<TecnicosSql.Tecnico> tecnicosEvento(int eventoId) {
        return servicio.consultar(usuario, conexion -> {
            var tecnicos = TecnicosEventoSql.listarAsignados(conexion, eventoId);
            auditar(conexion, "CONSULTA", "evento_tecnico", Integer.toString(eventoId));
            return tecnicos;
        });
    }

    public List<AsignacionUnidad> asignacionesUnidad(int unidadId) {
        return servicio.consultar(usuario, conexion -> {
            var asignaciones = listar(conexion, """
                SELECT e.nombre,r.numero_solicitud,ru.bloqueo_inicio,ru.bloqueo_fin,
                  STUFF((SELECT N', '+t.nombre FROM dbo.evento_tecnico et
                    JOIN dbo.tecnico t ON t.id=et.tecnico_id WHERE et.evento_id=e.id
                    ORDER BY t.nombre,t.id FOR XML PATH(''),TYPE).value('.','nvarchar(max)'),1,2,N'')
                FROM dbo.reserva_unidad ru JOIN dbo.reserva r ON r.id=ru.reserva_id
                JOIN dbo.evento e ON e.id=r.evento_id WHERE ru.unidad_id=? AND ru.activa=1
                ORDER BY ru.bloqueo_inicio,r.id
                """, f -> new AsignacionUnidad(f.getString(1),f.getString(2),f.getTimestamp(3).toLocalDateTime(),
                        f.getTimestamp(4).toLocalDateTime(),f.getString(5)), unidadId);
            auditar(conexion, "CONSULTA", "evento_tecnico", "unidad:" + unidadId);
            return asignaciones;
        });
    }

    public List<Unidad> inventario() {
        return servicio.consultar(usuario, conexion -> {
            List<Unidad> unidades = listar(conexion, """
                SELECT u.id,u.codigo,c.nombre,u.marca,u.modelo,u.estado,
                  CASE WHEN u.estado='NO_DISPONIBLE' THEN N'No disponible'
                       WHEN b.reservada=1 THEN N'Reservado' ELSE N'Disponible' END,
                  ub.nombre,u.detalles,u.categoria_id,COALESCE(b.reservada,0)
                FROM dbo.equipo_unidad u JOIN dbo.categoria_equipo c ON c.id=u.categoria_id
                OUTER APPLY (SELECT TOP(1) 1 AS reservada FROM dbo.reserva_unidad ru
                             WHERE ru.unidad_id=u.id AND ru.activa=1) b
                LEFT JOIN dbo.ubicacion ub ON ub.id=u.ubicacion_id ORDER BY u.codigo
                """, f -> new Unidad(f.getInt(1), f.getString(2), f.getString(3), f.getString(4), f.getString(5), f.getString(6), f.getString(7), f.getString(8), f.getString(9), f.getInt(10), f.getBoolean(11)));
            auditar(conexion, "CONSULTA", "equipo_unidad", null);
            return unidades;
        });
    }

    public void guardarUnidad(Integer id, String categoria, String marca, String modelo, String estado,
                              String ubicacion, String detalles) {
        if (categoria.isBlank()) throw new IllegalArgumentException("Seleccione un equipo existente.");
        int equipoId=servicio.consultar(usuario,c -> {
            var equipos=listar(c,"SELECT id FROM dbo.categoria_equipo WHERE nombre=? AND activo=1",f -> f.getInt(1),categoria.trim());
            if(equipos.isEmpty())throw new IllegalArgumentException("El equipo seleccionado no está activo.");
            return equipos.getFirst();
        });
        guardarUnidad(id,equipoId,marca,modelo,estado,ubicacion,detalles);
    }

    public void guardarUnidad(Integer id, int equipoId, String marca, String modelo, String estado,
                              String ubicacion, String detalles) {
        if (!List.of("DISPONIBLE", "NO_DISPONIBLE").contains(estado)) throw new IllegalArgumentException("Estado de equipo inválido.");
        servicio.escribir(usuario, conexion -> {
            List<Integer> categorias = listar(conexion, "SELECT id FROM dbo.categoria_equipo WITH (UPDLOCK,HOLDLOCK) WHERE id=? AND activo=1", f -> f.getInt(1), equipoId);
            if (categorias.isEmpty()) throw new IllegalArgumentException("El equipo seleccionado no está activo.");
            if (id != null) {
                // El mismo orden de bloqueo que la aprobación: tipo de equipo, después unidad.
                var unidades = listar(conexion, "SELECT id FROM dbo.equipo_unidad WITH (UPDLOCK,HOLDLOCK) WHERE id=?", f -> f.getInt(1), id);
                if (unidades.isEmpty()) throw new IllegalArgumentException("La unidad seleccionada ya no existe.");
                if (!listar(conexion, "SELECT unidad_id FROM dbo.reserva_unidad WHERE unidad_id=? AND activa=1", f -> f.getInt(1), id).isEmpty())
                    throw new IllegalArgumentException("El equipo está reservado. Cancele la reserva o registre su devolución antes de modificarlo.");
            }
            Integer ubicacionId = null;
            if (!ubicacion.isBlank()) {
                List<Integer> ubicaciones = listar(conexion, "SELECT id FROM dbo.ubicacion WITH (UPDLOCK,HOLDLOCK) WHERE nombre=? AND activo=1", f -> f.getInt(1), ubicacion.trim());
                ubicacionId = ubicaciones.isEmpty()
                        ? idInsertado(conexion, "INSERT dbo.ubicacion(nombre) OUTPUT inserted.id INTO @ids VALUES(?)", ubicacion.trim())
                        : ubicaciones.getFirst();
            }
            if (id == null) {
                ejecutar(conexion, "INSERT dbo.equipo_unidad(categoria_id,marca,modelo,estado,ubicacion_id,detalles,creado_por) VALUES(?,?,?,?,?,?,?)", categorias.getFirst(), marca.trim(), modelo.trim(), estado, ubicacionId, detalles.trim(), usuario.getId());
            } else if (ejecutar(conexion, "UPDATE dbo.equipo_unidad SET marca=?,modelo=?,estado=?,ubicacion_id=?,detalles=?,modificado_por=? WHERE id=? AND categoria_id=?", marca.trim(), modelo.trim(), estado, ubicacionId, detalles.trim(), usuario.getId(), id, categorias.getFirst()) == 0) {
                throw new IllegalArgumentException("No se puede cambiar el tipo de equipo de una unidad existente.");
            }
            return null;
        });
    }

    public List<Evento> eventos() {
        return servicio.consultar(usuario, conexion -> {
            List<Evento> eventos = listar(conexion, "SELECT id,nombre,fecha_inicio,fecha_fin,lugar,responsable,solicitante,area_solicitante,descripcion,estado,margen_antes_min,margen_despues_min FROM dbo.evento ORDER BY fecha_inicio DESC,id DESC",
                    f -> new Evento(f.getInt(1), f.getString(2), f.getTimestamp(3).toLocalDateTime(), f.getTimestamp(4).toLocalDateTime(), f.getString(5), f.getString(6), f.getString(7), f.getString(8), f.getString(9), f.getString(10), f.getInt(11), f.getInt(12)));
            auditar(conexion, "CONSULTA", "evento", null);
            return eventos;
        });
    }

    public void guardarEvento(Integer id, Evento evento, List<Integer> tecnicos) {
        if (evento.nombre().isBlank() || evento.lugar().isBlank() || evento.responsable().isBlank()
                || evento.solicitante().isBlank() || evento.area().isBlank()) throw new IllegalArgumentException("Complete nombre, lugar, responsable, solicitante y área.");
        if (!evento.fin().isAfter(evento.inicio())) throw new IllegalArgumentException("El fin del evento debe ser posterior al inicio.");
        if (evento.margenAntesMin() < 0 || evento.margenDespuesMin() < 0)
            throw new IllegalArgumentException("Los márgenes de reserva deben ser cero o positivos.");
        if (id == null && !"PENDIENTE".equals(evento.estado()))
            throw new IllegalArgumentException("Cree el evento como Pendiente, asigne los equipos en Reservas y después confírmelo.");
        servicio.escribir(usuario, conexion -> {
            int eventoId;
            Object[] valores = {evento.nombre().trim(), evento.inicio(), evento.fin(), evento.lugar().trim(), evento.responsable().trim(), evento.solicitante().trim(), evento.area().trim(), evento.descripcion().trim(), evento.margenAntesMin(), evento.margenDespuesMin(), evento.estado(), usuario.getId()};
            if (id == null) {
                eventoId = idInsertado(conexion, "INSERT dbo.evento(nombre,fecha_inicio,fecha_fin,lugar,responsable,solicitante,area_solicitante,descripcion,margen_antes_min,margen_despues_min,estado,creado_por) OUTPUT inserted.id INTO @ids VALUES(?,?,?,?,?,?,?,?,?,?,?,?)", valores);
                ReservasSql.crearPendiente(conexion, eventoId, usuario.getId());
            } else {
                eventoId = id;
                ReservasSql.estadoEvento(conexion, eventoId);
                if ("PENDIENTE".equals(evento.estado()) && !listar(conexion,
                        "SELECT id FROM dbo.reserva WHERE evento_id=? AND estado='APROBADA'", f -> f.getInt(1), eventoId).isEmpty())
                    throw new IllegalArgumentException("Cancele las reservas aprobadas antes de volver el evento a Pendiente.");
                Object[] modificacion = java.util.Arrays.copyOf(valores, 13); modificacion[12] = id;
                if (ejecutar(conexion, "UPDATE dbo.evento SET nombre=?,fecha_inicio=?,fecha_fin=?,lugar=?,responsable=?,solicitante=?,area_solicitante=?,descripcion=?,margen_antes_min=?,margen_despues_min=?,estado=?,modificado_por=? WHERE id=?", modificacion) == 0)
                    throw new IllegalArgumentException("El evento seleccionado ya no existe.");
                if ("PENDIENTE".equals(evento.estado()) && listar(conexion,
                        "SELECT id FROM dbo.reserva WHERE evento_id=? AND estado IN ('PENDIENTE','APROBADA')", f -> f.getInt(1), eventoId).isEmpty())
                    ReservasSql.crearPendiente(conexion, eventoId, usuario.getId());
            }
            TecnicosEventoSql.guardar(conexion, eventoId, tecnicos);
            if ("CONFIRMADO".equals(evento.estado())) ReservasSql.confirmarEvento(conexion, eventoId, usuario.getId());
            return null;
        });
    }

    public long[] resumen() {
        return servicio.consultar(usuario, conexion -> {
            long[] total = new long[4];
            for (Object[] fila : listar(conexion, """
                    SELECT estado_visible,COUNT_BIG(*) FROM (
                      SELECT CASE WHEN u.estado='NO_DISPONIBLE' THEN N'No disponible'
                                  WHEN b.reservada=1 THEN N'Reservado' ELSE N'Disponible' END AS estado_visible
                      FROM dbo.equipo_unidad u
                      OUTER APPLY (SELECT TOP(1) 1 AS reservada FROM dbo.reserva_unidad ru
                                   WHERE ru.unidad_id=u.id AND ru.activa=1) b
                    ) estados GROUP BY estado_visible
                    """, f -> new Object[]{f.getString(1), f.getLong(2)})) {
                int indice = switch ((String) fila[0]) { case "Disponible" -> 0; case "Reservado" -> 1; default -> 2; };
                total[indice] = (Long) fila[1];
            }
            total[3] = listar(conexion, "SELECT COUNT_BIG(*) FROM dbo.evento WHERE estado IN ('PENDIENTE','CONFIRMADO') AND fecha_fin>=SYSDATETIME()", f -> f.getLong(1)).getFirst();
            auditar(conexion, "CONSULTA", "dashboard", null);
            return total;
        });
    }

    public List<Object[]> proximos() {
        return servicio.consultar(usuario, conexion -> listar(conexion, """
            SELECT TOP (30) nombre,CONVERT(varchar(10),fecha_inicio,23),
              CONCAT(CONVERT(varchar(5),fecha_inicio,108),' - ',CONVERT(varchar(5),fecha_fin,108)),estado
            FROM dbo.evento WHERE estado IN ('PENDIENTE','CONFIRMADO') AND fecha_fin>=SYSDATETIME()
            ORDER BY fecha_inicio,id
            """, f -> new Object[]{f.getString(1),f.getString(2),f.getString(3),f.getString(4)}));
    }
}
