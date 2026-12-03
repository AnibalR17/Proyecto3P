package com.mycompany.proyecto3p.persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Conexiones físicas: cada operación identifica al actor y cierra su conexión. */
public class ConexionSql {
    public Connection abrir(Integer usuarioId) throws SQLException {
        Connection conexion = new ClaseConexion().conectar();
        try {
            try (PreparedStatement sentencia = conexion.prepareStatement("EXEC sys.sp_set_session_context @key=N'usuario_id', @value=?; EXEC sys.sp_set_session_context @key=N'ip', @value=N'127.0.0.1'; SET XACT_ABORT ON;")) {
                sentencia.setObject(1, usuarioId, java.sql.Types.INTEGER);
                sentencia.setQueryTimeout(10);
                sentencia.execute();
            }
            return conexion;
        } catch (SQLException ex) {
            conexion.close();
            throw ex;
        }
    }

}
