package com.mycompany.proyecto3p.persistencia;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import com.mycompany.proyecto3p.vista.PanelSalidasDevoluciones;
import java.util.List;
import static com.mycompany.proyecto3p.servicio.ServicioSql.*;

public class MovimientosSql implements PanelSalidasDevoluciones.Datos {
    private final ServicioSql servicio;
    private final Usuario usuario;
    public MovimientosSql(ServicioSql servicio, Usuario usuario) { this.servicio = servicio; this.usuario = usuario; }

    @Override public boolean puedeEscribir() { return usuario != null && usuario.getRol().puedeEscribir(); }

    @Override public List<PanelSalidasDevoluciones.Item> tecnicos(int reservaId) {
        return servicio.consultar(usuario,c -> {
            var tecnicos=listar(c,"""
                SELECT t.id,t.nombre FROM dbo.reserva r JOIN dbo.evento_tecnico et ON et.evento_id=r.evento_id
                JOIN dbo.tecnico t ON t.id=et.tecnico_id WHERE r.id=? AND t.activo=1 ORDER BY t.nombre,t.id
                """,f -> new PanelSalidasDevoluciones.Item(f.getInt(1),f.getString(2)),reservaId);
            auditar(c,"CONSULTA","evento_tecnico", "reserva:"+reservaId);
            return tecnicos;
        });
    }
    @Override public List<PanelSalidasDevoluciones.ReservaMov> reservas() {
        return servicio.consultar(usuario,c -> {
            var reservas = listar(c,"""
                SELECT r.id,r.numero_solicitud,e.nombre,
                  CONVERT(varchar(16),DATEADD(MINUTE,-e.margen_antes_min,e.fecha_inicio),120),
                  CONVERT(varchar(16),DATEADD(MINUTE,e.margen_despues_min,e.fecha_fin),120),
                  CONVERT(varchar(16),s.fecha_hora,120),CONVERT(varchar(16),d.fecha_hora,120),r.estado
                FROM dbo.reserva r JOIN dbo.evento e ON e.id=r.evento_id
                LEFT JOIN dbo.movimiento s ON s.reserva_id=r.id AND s.tipo='SALIDA'
                LEFT JOIN dbo.movimiento d ON d.reserva_id=r.id AND d.tipo='DEVOLUCION'
                WHERE r.estado IN ('APROBADA','FINALIZADA') ORDER BY r.id DESC
                """,f -> new PanelSalidasDevoluciones.ReservaMov(f.getInt(1),f.getString(2),f.getString(3),f.getString(4),f.getString(5),f.getString(6),f.getString(7),f.getString(8)));
            auditar(c,"CONSULTA","movimiento",null); return reservas;
        });
    }
    @Override public List<PanelSalidasDevoluciones.Equipo> equipos(int id) {
        return servicio.consultar(usuario,c -> listar(c,"SELECT u.codigo,cat.nombre FROM dbo.reserva_unidad ru JOIN dbo.equipo_unidad u ON u.id=ru.unidad_id JOIN dbo.categoria_equipo cat ON cat.id=u.categoria_id WHERE ru.reserva_id=? ORDER BY u.codigo",f -> new PanelSalidasDevoluciones.Equipo(f.getString(1),f.getString(2)),id));
    }
    @Override public void registrarSalida(int id, int tecnico, String notas) { registrar(id,tecnico,notas,null); }
    @Override public void registrarDevolucion(int id,int tecnico,String notas,List<String> danados) { registrar(id,tecnico,notas,danados); }

    private void registrar(int id,int tecnico,String notas,List<String> danados) {
        servicio.escribir(usuario,c -> {
            TecnicosEventoSql.exigirAsignado(c,id,tecnico);
            if (danados != null && !danados.isEmpty() && notas.isBlank()) throw new IllegalArgumentException("Explique los daños en las observaciones.");
            // El trigger finaliza la reserva al insertar DEVOLUCION; los daños van en la misma transacción.
            ejecutar(c,"INSERT dbo.movimiento(reserva_id,tipo,tecnico_id,notas,registrado_por) VALUES(?,?,?,?,?)",id,danados == null ? "SALIDA" : "DEVOLUCION",tecnico,notas,usuario.getId());
            if (danados != null) {
                for (String codigo : danados) {
                    if (ejecutar(c,"UPDATE u SET estado='NO_DISPONIBLE',modificado_por=? FROM dbo.equipo_unidad u JOIN dbo.reserva_unidad ru ON ru.unidad_id=u.id WHERE ru.reserva_id=? AND u.codigo=?",usuario.getId(),id,codigo)==0) throw new IllegalArgumentException("El equipo dañado no pertenece a la reserva.");
                }
            }
            return null;
        });
    }
}
