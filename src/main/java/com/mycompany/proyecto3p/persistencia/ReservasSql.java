package com.mycompany.proyecto3p.persistencia;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import com.mycompany.proyecto3p.vista.PanelReservas;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import static com.mycompany.proyecto3p.servicio.ServicioSql.*;

public class ReservasSql implements PanelReservas.Datos {
    private final ServicioSql servicio;
    private final Usuario usuario;
    public ReservasSql(ServicioSql servicio, Usuario usuario) { this.servicio = servicio; this.usuario = usuario; }

    @Override public boolean puedeEscribir() { return usuario != null && usuario.getRol().puedeEscribir(); }

    @Override public List<PanelReservas.Item> eventos() {
        return servicio.consultar(usuario, c -> listar(c, "SELECT id,nombre FROM dbo.evento WHERE estado IN ('PENDIENTE','CONFIRMADO') ORDER BY fecha_inicio,nombre", f -> new PanelReservas.Item(f.getInt(1), f.getString(2))));
    }
    @Override public List<PanelReservas.Item> categorias() {
        return servicio.consultar(usuario, c -> listar(c, "SELECT id,nombre FROM dbo.categoria_equipo WHERE activo=1 ORDER BY nombre", f -> new PanelReservas.Item(f.getInt(1), f.getString(2))));
    }
    @Override public String[] rangoEvento(int eventoId) {
        return servicio.consultar(usuario, c -> {
            List<String[]> fechas = listar(c, "SELECT CONVERT(varchar(16),DATEADD(MINUTE,-margen_antes_min,fecha_inicio),120),CONVERT(varchar(16),DATEADD(MINUTE,margen_despues_min,fecha_fin),120) FROM dbo.evento WHERE id=?", f -> new String[]{f.getString(1), f.getString(2)}, eventoId);
            if (fechas.isEmpty()) throw new IllegalArgumentException("El evento ya no existe.");
            return fechas.getFirst();
        });
    }
    @Override public List<PanelReservas.Reserva> reservas() {
        return servicio.consultar(usuario, c -> {
            List<PanelReservas.Reserva> reservas = listar(c, """
                SELECT r.id,r.numero_solicitud,e.id,e.nombre,
                  CONVERT(varchar(16),DATEADD(MINUTE,-e.margen_antes_min,e.fecha_inicio),120),
                  CONVERT(varchar(16),DATEADD(MINUTE,e.margen_despues_min,e.fecha_fin),120),r.estado
                FROM dbo.reserva r JOIN dbo.evento e ON e.id=r.evento_id ORDER BY r.id DESC
                """, f -> new PanelReservas.Reserva(f.getInt(1),f.getString(2),f.getInt(3),f.getString(4),f.getString(5),f.getString(6),f.getString(7)));
            auditar(c,"CONSULTA","reserva",null);
            return reservas;
        });
    }
    @Override public Map<Integer,Integer> detalle(int reservaId) {
        return servicio.consultar(usuario, c -> {
            Map<Integer,Integer> resultado = new LinkedHashMap<>();
            for (int[] fila : listar(c,"SELECT categoria_id,cantidad FROM dbo.reserva_detalle WHERE reserva_id=? ORDER BY id",f -> new int[]{f.getInt(1),f.getInt(2)},reservaId)) resultado.put(fila[0],fila[1]);
            return resultado;
        });
    }
    @Override public void crear(int eventoId, Map<Integer,Integer> detalle) {
        servicio.escribir(usuario, c -> {
            String estado = estadoEvento(c,eventoId);
            exigirEventoAbierto(estado);
            // Guardar completa la cabecera automática, sin duplicar la solicitud del evento.
            var vacias = listar(c,"""
                SELECT r.id FROM dbo.reserva r WHERE r.evento_id=? AND r.estado='PENDIENTE'
                AND NOT EXISTS (SELECT 1 FROM dbo.reserva_detalle d WHERE d.reserva_id=r.id) ORDER BY r.id
                """,f -> f.getInt(1),eventoId);
            int id;
            if (!vacias.isEmpty()) id=vacias.getFirst();
            else {
                if (!listar(c,"SELECT id FROM dbo.reserva WHERE evento_id=? AND estado IN ('PENDIENTE','APROBADA')",f -> f.getInt(1),eventoId).isEmpty())
                    throw new IllegalArgumentException("El evento ya tiene una reserva. Selecciónela en la tabla y use Modificar para asignar sus equipos.");
                id=crearPendiente(c,eventoId,usuario.getId());
            }
            guardarDetalle(c,id,detalle);
            if ("CONFIRMADO".equals(estado)) aprobar(c,id,usuario.getId());
            return null;
        });
    }
    @Override public void modificar(int id, int eventoId, Map<Integer,Integer> detalle) {
        servicio.escribir(usuario, c -> {
            String estado=estadoEvento(c,eventoId);
            exigirEventoAbierto(estado);
            if (ejecutar(c,"UPDATE dbo.reserva SET evento_id=evento_id WHERE id=? AND evento_id=? AND estado='PENDIENTE'",id,eventoId) == 0)
                throw new IllegalArgumentException("Seleccione una reserva pendiente del mismo evento.");
            ejecutar(c,"DELETE dbo.reserva_detalle WHERE reserva_id=?",id);
            guardarDetalle(c,id,detalle);
            if ("CONFIRMADO".equals(estado)) aprobar(c,id,usuario.getId());
            return null;
        });
    }
    private static void guardarDetalle(Connection c, int id, Map<Integer,Integer> detalle) throws SQLException {
        if (detalle.isEmpty()) throw new IllegalArgumentException("Agregue al menos un equipo.");
        for (var fila : detalle.entrySet()) ejecutar(c,"INSERT dbo.reserva_detalle(reserva_id,categoria_id,cantidad) VALUES(?,?,?)",id,fila.getKey(),fila.getValue());
    }
    @Override public void aprobar(int id) {
        servicio.escribir(usuario, c -> {
            aprobar(c,id,usuario.getId());
            return null;
        });
    }

    static String estadoEvento(Connection c,int eventoId) throws SQLException {
        var estados=listar(c,"SELECT estado FROM dbo.evento WITH (UPDLOCK,HOLDLOCK) WHERE id=?",f -> f.getString(1),eventoId);
        if (estados.isEmpty()) throw new IllegalArgumentException("El evento seleccionado ya no existe.");
        return estados.getFirst();
    }

    private static void exigirEventoAbierto(String estado) {
        if (!List.of("PENDIENTE","CONFIRMADO").contains(estado))
            throw new IllegalArgumentException("No se pueden asignar equipos a un evento cancelado o finalizado.");
    }

    static int crearPendiente(Connection c,int eventoId,long usuarioId) throws SQLException {
        return idInsertado(c,"INSERT dbo.reserva(evento_id,creado_por) OUTPUT inserted.id INTO @ids VALUES(?,?)",eventoId,usuarioId);
    }

    static void confirmarEvento(Connection c,int eventoId,long usuarioId) throws SQLException {
        var pendientes=listar(c,"SELECT id FROM dbo.reserva WHERE evento_id=? AND estado='PENDIENTE' ORDER BY id",f -> f.getInt(1),eventoId);
        for (int id:pendientes) {
            if (listar(c,"SELECT id FROM dbo.reserva_detalle WHERE reserva_id=?",f -> f.getInt(1),id).isEmpty())
                throw new IllegalArgumentException("Asigne los equipos a la reserva del evento en Reservas antes de confirmarlo.");
        }
        if (pendientes.isEmpty() && listar(c,"SELECT id FROM dbo.reserva WHERE evento_id=? AND estado='APROBADA'",f -> f.getInt(1),eventoId).isEmpty())
            throw new IllegalArgumentException("El evento necesita una reserva con equipos. Guárdelo como Pendiente y asigne los equipos en Reservas.");
        for (int id:pendientes) aprobar(c,id,usuarioId);
    }

    private static void aprobar(Connection c,int id,long usuarioId) throws SQLException {
        try (var sentencia=preparar(c,"EXEC dbo.sp_aprobar_reserva @p_reserva_id=?,@p_usuario_id=?",id,usuarioId)) { sentencia.execute(); }
    }
    @Override public void cancelar(int id) {
        servicio.escribir(usuario,c -> {
            if (ejecutar(c,"UPDATE dbo.reserva SET estado='CANCELADA' WHERE id=? AND estado IN ('PENDIENTE','APROBADA')",id)==0) throw new IllegalArgumentException("La reserva ya no se puede cancelar.");
            return null;
        });
    }
}
