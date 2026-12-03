package com.mycompany.proyecto3p.persistencia;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import com.mycompany.proyecto3p.vista.PanelCalendario;
import java.time.*;
import java.util.*;
import static com.mycompany.proyecto3p.servicio.ServicioSql.*;

public class CalendarioSql implements PanelCalendario.Datos {
    private final ServicioSql servicio;
    private final Usuario usuario;
    public CalendarioSql(ServicioSql servicio,Usuario usuario) { this.servicio=servicio; this.usuario=usuario; }
    @Override public List<PanelCalendario.Item> categorias() {
        return servicio.consultar(usuario,c -> listar(c,"SELECT id,nombre FROM dbo.categoria_equipo WHERE activo=1 ORDER BY nombre",f -> new PanelCalendario.Item(f.getInt(1),f.getString(2))));
    }
    @Override public Map<LocalDate,int[]> resumenMes(YearMonth mes,int categoriaId) {
        return servicio.consultar(usuario,c -> {
            record Bloque(LocalDateTime inicio,LocalDateTime fin) {}
            record Unidad(int id,boolean noDisponible) {}
            var unidades = listar(c,"SELECT id,estado FROM dbo.equipo_unidad WHERE (?=0 OR categoria_id=?)",f -> new Unidad(f.getInt(1),"NO_DISPONIBLE".equals(f.getString(2))),categoriaId,categoriaId);
            Map<Integer,List<Bloque>> bloques = new HashMap<>();
            for (Object[] fila : listar(c,"SELECT ru.unidad_id,ru.bloqueo_inicio,ru.bloqueo_fin FROM dbo.reserva_unidad ru WHERE ru.activa=1 AND ru.bloqueo_inicio<? AND ru.bloqueo_fin>?",f -> new Object[]{f.getInt(1),f.getTimestamp(2).toLocalDateTime(),f.getTimestamp(3).toLocalDateTime()},mes.plusMonths(1).atDay(1).atStartOfDay(),mes.atDay(1).atStartOfDay())) {
                bloques.computeIfAbsent((Integer)fila[0],k -> new ArrayList<>()).add(new Bloque((LocalDateTime)fila[1],(LocalDateTime)fila[2]));
            }
            Map<LocalDate,int[]> resumen = new LinkedHashMap<>();
            for (int d=1;d<=mes.lengthOfMonth();d++) {
                LocalDate dia=mes.atDay(d); int[] totales=new int[3];
                for (Unidad unidad:unidades) {
                    boolean reservada=bloques.getOrDefault(unidad.id(),List.of()).stream().anyMatch(b -> b.inicio().isBefore(dia.plusDays(1).atStartOfDay()) && b.fin().isAfter(dia.atStartOfDay()));
                    totales[unidad.noDisponible()?2:reservada?1:0]++;
                }
                resumen.put(dia,totales);
            }
            return resumen;
        });
    }
    @Override public List<PanelCalendario.UnidadDia> unidadesDelDia(LocalDate dia,int categoriaId) {
        return servicio.consultar(usuario,c -> listar(c,"""
            SELECT u.codigo,cat.nombre,CASE WHEN u.estado='NO_DISPONIBLE' THEN 'NO_DISPONIBLE'
              WHEN b.nombre IS NOT NULL THEN 'RESERVADO' ELSE 'DISPONIBLE' END,b.nombre
            FROM dbo.equipo_unidad u JOIN dbo.categoria_equipo cat ON cat.id=u.categoria_id
            OUTER APPLY (SELECT TOP(1) e.nombre FROM dbo.reserva_unidad ru JOIN dbo.reserva r ON r.id=ru.reserva_id
              JOIN dbo.evento e ON e.id=r.evento_id WHERE ru.unidad_id=u.id AND ru.activa=1
              AND ru.bloqueo_inicio<? AND ru.bloqueo_fin>? ORDER BY ru.bloqueo_inicio) b
            WHERE (?=0 OR u.categoria_id=?) ORDER BY u.codigo
            """,f -> new PanelCalendario.UnidadDia(f.getString(1),f.getString(2),f.getString(3),f.getString(4)),dia.plusDays(1).atStartOfDay(),dia.atStartOfDay(),categoriaId,categoriaId));
    }
}
