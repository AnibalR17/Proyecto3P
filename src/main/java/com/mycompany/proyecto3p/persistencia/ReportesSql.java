package com.mycompany.proyecto3p.persistencia;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import com.mycompany.proyecto3p.vista.PanelReportes;
import java.util.List;
import static com.mycompany.proyecto3p.servicio.ServicioSql.*;

public class ReportesSql implements PanelReportes.Datos {
    private final ServicioSql servicio;
    private final Usuario usuario;
    public ReportesSql(ServicioSql servicio, Usuario usuario) { this.servicio=servicio; this.usuario=usuario; }
    @Override public boolean puedeEscribir() { return usuario != null && usuario.getRol().puedeEscribir(); }

    @Override public List<PanelReportes.Item> tecnicos() {
        return servicio.consultar(usuario,c -> listar(c,"SELECT id,nombre FROM dbo.tecnico WHERE activo=1 ORDER BY nombre",
                f -> new PanelReportes.Item(f.getInt(1),f.getString(2))));
    }

    @Override public void asignarTecnico(int informeId,int tecnicoId) {
        servicio.escribir(usuario,c -> {
            if(listar(c,"SELECT id FROM dbo.tecnico WITH (UPDLOCK,HOLDLOCK) WHERE id=? AND activo=1",f -> f.getInt(1),tecnicoId).isEmpty())
                throw new IllegalArgumentException("Seleccione un técnico activo.");
            var eventos=listar(c,"SELECT e.id FROM dbo.informe i JOIN dbo.reserva r ON r.id=i.reserva_id JOIN dbo.evento e WITH (UPDLOCK,HOLDLOCK) ON e.id=r.evento_id WHERE i.id=?",
                    f -> f.getInt(1),informeId);
            if(eventos.isEmpty())throw new IllegalArgumentException("El reporte seleccionado ya no existe.");
            int eventoId=eventos.getFirst();
            ejecutar(c,"DELETE dbo.evento_tecnico WHERE evento_id=?",eventoId);
            ejecutar(c,"INSERT dbo.evento_tecnico(evento_id,tecnico_id) VALUES(?,?)",eventoId,tecnicoId);
            return null;
        });
    }
    @Override public List<PanelReportes.Informe> informes() {
        return servicio.consultar(usuario,c -> {
            var informes = listar(c,"""
                SELECT i.id,r.numero_solicitud,e.nombre,CONVERT(varchar(16),i.generado_en,120),i.estado,i.ruta_pdf,CONVERT(varchar(36),i.token_qr),
                  e.id,COALESCE(t.id,0),t.nombre
                FROM dbo.informe i JOIN dbo.reserva r ON r.id=i.reserva_id JOIN dbo.evento e ON e.id=r.evento_id
                OUTER APPLY (SELECT TOP(1) te.id,te.nombre FROM dbo.evento_tecnico et JOIN dbo.tecnico te ON te.id=et.tecnico_id
                  WHERE et.evento_id=e.id ORDER BY te.id) t
                ORDER BY i.generado_en DESC,i.id DESC
                """,f -> new PanelReportes.Informe(f.getInt(1),f.getString(2),f.getString(3),f.getString(4),f.getString(5),f.getString(6),f.getString(7),f.getInt(8),f.getInt(9),f.getString(10)));
            auditar(c,"CONSULTA","informe",null); return informes;
        });
    }
}
