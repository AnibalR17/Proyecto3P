package com.mycompany.proyecto3p.persistencia;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ClaseConexion {

    public Connection conectar() {
        Connection conn = null;

        try {
            String url = "jdbc:sqlserver://localhost:1433;databaseName=ara_inventario;encrypt=true;trustServerCertificate=true;loginTimeout=5";

            // Vacíos: autenticación de Windows. Para autenticación SQL,
            // escribir aquí el usuario y la contraseña de SQL Server.
            String user = "";
            String password = "";

            if (user.isBlank()) {
                conn = DriverManager.getConnection(url + ";integratedSecurity=true");
            } else {
                conn = DriverManager.getConnection(url, user, password);
            }

            System.out.println("Conexion exitosa");
        } catch (SQLException e) {
            System.out.println("Error de conexion: " + e.getMessage());
            throw new IllegalStateException("Error de conexion: " + e.getMessage(), e);
        }

        return conn;
    }
}
