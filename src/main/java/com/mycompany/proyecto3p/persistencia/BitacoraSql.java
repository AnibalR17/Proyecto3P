package com.mycompany.proyecto3p.persistencia;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import static com.mycompany.proyecto3p.servicio.ServicioSql.*;

/** Consulta de la bitácora existente. Los registros no se modifican ni se eliminan. */
public class BitacoraSql {
    public static final int LIMITE = 500;
    private final ServicioSql servicio;
    private final Usuario usuario;

    public BitacoraSql(ServicioSql servicio, Usuario usuario) {
        this.servicio = Objects.requireNonNull(servicio);
        this.usuario = Objects.requireNonNull(usuario);
    }

    public record Registro(long id, LocalDateTime fecha, String usuario, String accion,
                           String entidad, String registro, String origen, String ip,
                           String antes, String despues) {}

    public List<Registro> registros() {
        return servicio.consultar(usuario, conexion -> {
            // Se verifica el rol actual en SQL, además de ocultar el botón en la interfaz.
            if (listar(conexion, "SELECT id FROM dbo.usuario WHERE id=? AND activo=1 AND rol='ADMIN'",
                    fila -> fila.getInt(1), usuario.getId()).isEmpty()) {
                throw new IllegalStateException("Solo el administrador puede consultar la bitácora.");
            }
            auditar(conexion, "CONSULTA", "bitacora", null);
            return listar(conexion, """
                SELECT TOP (500) b.id,b.fecha_hora,
                  CASE WHEN b.usuario_id IS NULL THEN N'Sistema'
                    ELSE COALESCE(u.nombre,CONCAT(N'Usuario #',b.usuario_id)) END AS usuario,
                  b.accion,b.entidad,b.entidad_id,b.origen,b.ip,b.datos_antes,b.datos_despues
                FROM dbo.bitacora b LEFT JOIN dbo.usuario u ON u.id=b.usuario_id
                ORDER BY b.fecha_hora DESC,b.id DESC
                """, fila -> new Registro(fila.getLong(1), fila.getTimestamp(2).toLocalDateTime(),
                        fila.getString(3), fila.getString(4), fila.getString(5), fila.getString(6),
                        fila.getString(7), fila.getString(8), fila.getString(9), fila.getString(10)));
        });
    }
}
