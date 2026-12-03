package com.mycompany.proyecto3p.servicio;

import com.ara.audiovisual.modelo.Rol;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.servicio.Seguridad;
import com.mycompany.proyecto3p.persistencia.ConexionSql;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/** Operaciones contra el esquema ARA existente; no utiliza datos.bin ni crea tablas. */
public class ServicioSql {
    public static final String ADMIN_INICIAL = "admin";
    public static final String EMAIL_ADMIN = "admin@empresa.com";
    public static final String CLAVE_INICIAL = "Admin1234";
    private static final String FORMATO_HASH = "PBKDF2-SHA256";
    private final ConexionSql conexiones;

    public ServicioSql() { this(new ConexionSql()); }
    public ServicioSql(ConexionSql conexiones) { this.conexiones = conexiones; }

    @FunctionalInterface public interface Operacion<T> { T ejecutar(Connection conexion) throws SQLException; }
    @FunctionalInterface public interface Fila<T> { T leer(ResultSet fila) throws SQLException; }

    public <T> T consultar(Usuario usuario, Operacion<T> operacion) {
        try (Connection conexion = conexiones.abrir(usuario == null ? null : Math.toIntExact(usuario.getId()))) {
            if (usuario != null) exigirActivo(conexion, usuario, false);
            return operacion.ejecutar(conexion);
        } catch (SQLException ex) { throw error(ex); }
    }

    public <T> T escribir(Usuario usuario, Operacion<T> operacion) {
        try (Connection conexion = conexiones.abrir(usuario == null ? null : Math.toIntExact(usuario.getId()))) {
            conexion.setAutoCommit(false);
            try {
                if (usuario != null) exigirActivo(conexion, usuario, true);
                T resultado = operacion.ejecutar(conexion);
                conexion.commit();
                return resultado;
            } catch (SQLException | RuntimeException ex) {
                try { conexion.rollback(); } catch (SQLException fallo) { ex.addSuppressed(fallo); }
                throw ex;
            }
        } catch (SQLException ex) { throw error(ex); }
    }

    public static PreparedStatement preparar(Connection conexion, String sql, Object... argumentos) throws SQLException {
        PreparedStatement sentencia = conexion.prepareStatement(sql);
        sentencia.setQueryTimeout(15);
        for (int i = 0; i < argumentos.length; i++) {
            Object valor = argumentos[i];
            sentencia.setObject(i + 1, valor instanceof LocalDateTime fecha ? Timestamp.valueOf(fecha) : valor);
        }
        return sentencia;
    }

    public static int ejecutar(Connection conexion, String sql, Object... argumentos) throws SQLException {
        try (PreparedStatement sentencia = preparar(conexion, sql, argumentos)) { return sentencia.executeUpdate(); }
    }

    public static <T> List<T> listar(Connection conexion, String sql, Fila<T> transformar, Object... argumentos) throws SQLException {
        try (PreparedStatement sentencia = preparar(conexion, sql, argumentos); ResultSet filas = sentencia.executeQuery()) {
            List<T> resultado = new ArrayList<>();
            while (filas.next()) resultado.add(transformar.leer(filas));
            return resultado;
        }
    }

    public static int idInsertado(Connection conexion, String sql, Object... argumentos) throws SQLException {
        // OUTPUT INTO permite obtener el ID aun cuando existen triggers en la tabla.
        String consulta = "DECLARE @ids TABLE(id int); " + sql + "; SELECT id FROM @ids;";
        try (PreparedStatement sentencia = preparar(conexion, consulta, argumentos)) {
            boolean resultado = sentencia.execute();
            while (true) {
                if (resultado) {
                    try (ResultSet filas = sentencia.getResultSet()) { if (filas.next()) return filas.getInt(1); }
                } else if (sentencia.getUpdateCount() == -1) break;
                resultado = sentencia.getMoreResults();
            }
        }
        throw new SQLException("No se pudo obtener el identificador del registro.");
    }

    public void inicializar() {
        consultar(null, conexion -> {
            for (String tabla : List.of("usuario", "categoria_equipo", "ubicacion", "equipo_unidad", "evento", "reserva", "reserva_detalle", "reserva_unidad", "movimiento", "tecnico", "informe", "bitacora")) {
                if (listar(conexion, "SELECT OBJECT_ID(?, 'U')", f -> f.getObject(1), "dbo." + tabla).getFirst() == null)
                    throw new SQLException("No existe la tabla dbo." + tabla + " en la base configurada.");
            }
            return null;
        });
        crearAdministradorSemilla();
    }

    /** Conserva las credenciales existentes. Solo completa la semilla pendiente del script SQL. */
    public void crearAdministradorSemilla() {
        escribir(null, conexion -> {
            List<Integer> usuarios = listar(conexion, "SELECT id FROM dbo.usuario WITH (UPDLOCK,HOLDLOCK)", f -> f.getInt(1));
            if (usuarios.isEmpty()) {
                ejecutar(conexion, "INSERT dbo.usuario(nombre,email,password_hash,rol) VALUES(N'Administrador',?,?,'ADMIN')", EMAIL_ADMIN, nuevoHash(CLAVE_INICIAL.toCharArray(), true));
            } else {
                List<Integer> pendientes = listar(conexion, "SELECT id FROM dbo.usuario WHERE email=? AND rol='ADMIN' AND password_hash=N'REEMPLAZAR_HASH'", f -> f.getInt(1), EMAIL_ADMIN);
                if (!pendientes.isEmpty()) ejecutar(conexion, "UPDATE dbo.usuario SET password_hash=? WHERE id=? AND password_hash=N'REEMPLAZAR_HASH'", nuevoHash(CLAVE_INICIAL.toCharArray(), true), pendientes.getFirst());
            }
            return null;
        });
    }

    public Usuario iniciarSesion(String nombre, char[] clave) {
        String email = nombre == null ? "" : nombre.trim();
        if (ADMIN_INICIAL.equalsIgnoreCase(email)) email = EMAIL_ADMIN;
        String identificador = email;
        Usuario encontrado = consultar(null, conexion -> {
            List<Usuario> usuarios = listar(conexion, "SELECT id,nombre,email,password_hash,rol,activo FROM dbo.usuario WHERE email=?", ServicioSql::usuario, identificador);
            return usuarios.isEmpty() ? null : usuarios.getFirst();
        });
        boolean valido = encontrado != null && encontrado.isActivo() && Seguridad.verificar(clave, encontrado.getSal(), encontrado.getHash());
        if (encontrado == null) Seguridad.hash(clave, new byte[16]);
        consultar(valido ? encontrado : null, conexion -> {
            auditar(conexion, "LOGIN", "usuario", valido ? Long.toString(encontrado.getId()) : null);
            return null;
        });
        if (!valido) throw new IllegalArgumentException("Usuario o contraseña incorrectos.");
        return encontrado;
    }

    public void cambiarClave(Usuario usuario, char[] actual, char[] nueva) {
        Seguridad.validarClave(nueva);
        if (Arrays.equals(actual, nueva)) throw new IllegalArgumentException("La nueva contraseña debe ser diferente.");
        String hash = nuevoHash(nueva, false);
        consultar(usuario, conexion -> {
            conexion.setAutoCommit(false);
            try {
                Usuario vigente = listar(conexion, "SELECT id,nombre,email,password_hash,rol,activo FROM dbo.usuario WITH (UPDLOCK,HOLDLOCK) WHERE id=?", ServicioSql::usuario, usuario.getId()).getFirst();
                if (!Seguridad.verificar(actual, vigente.getSal(), vigente.getHash())) throw new IllegalArgumentException("La contraseña actual no es correcta.");
                ejecutar(conexion, "UPDATE dbo.usuario SET password_hash=? WHERE id=?", hash, usuario.getId());
                conexion.commit();
                Usuario actualizado = desdeHash(usuario.getId(), usuario.getUsername(), usuario.getNombre(), usuario.getRol(), true, hash);
                usuario.setClave(actualizado.getSal(), actualizado.getHash());
                usuario.setDebeCambiarClave(false);
            } catch (SQLException | RuntimeException ex) { conexion.rollback(); throw ex; }
            return null;
        });
    }

    public void cerrarSesion(Usuario usuario) {
        consultar(usuario, conexion -> { auditar(conexion, "CONSULTA", "cierre_sesion", Long.toString(usuario.getId())); return null; });
    }

    public static void auditar(Connection conexion, String accion, String entidad, String id) throws SQLException {
        try (PreparedStatement sentencia = preparar(conexion, "EXEC dbo.sp_bitacora @p_accion=?,@p_entidad=?,@p_id=?,@p_origen='APP'", accion, entidad, id)) { sentencia.execute(); }
    }

    private static void exigirActivo(Connection conexion, Usuario usuario, boolean escritura) throws SQLException {
        List<String> roles = listar(conexion, "SELECT rol FROM dbo.usuario WHERE id=? AND activo=1", f -> f.getString(1), usuario.getId());
        if (roles.isEmpty()) throw new IllegalStateException("La sesión no es válida o el usuario está inactivo.");
        if (escritura && "LECTOR".equals(roles.getFirst())) throw new IllegalStateException("Su rol solo permite consultar información.");
    }

    private static Usuario usuario(ResultSet fila) throws SQLException {
        Rol rol = switch (fila.getString("rol")) { case "ADMIN" -> Rol.ADMINISTRADOR; case "EDITOR" -> Rol.EDITOR; default -> Rol.LECTOR; };
        return desdeHash(fila.getInt("id"), fila.getString("email"), fila.getString("nombre"), rol, fila.getBoolean("activo"), fila.getString("password_hash"));
    }

    private static Usuario desdeHash(long id, String email, String nombre, Rol rol, boolean activo, String valor) {
        String[] partes = valor.split("\\$");
        byte[] sal = new byte[16], hash = new byte[0];
        boolean semilla = false;
        try {
            if (partes.length == 4 && (FORMATO_HASH.equals(partes[0]) || (FORMATO_HASH + "-SEED").equals(partes[0])) && "210000".equals(partes[1])) {
                sal = Base64.getDecoder().decode(partes[2]); hash = Base64.getDecoder().decode(partes[3]); semilla = partes[0].endsWith("-SEED");
            }
        } catch (IllegalArgumentException ex) { hash = new byte[0]; }
        Usuario usuario = new Usuario(id, email, nombre, rol, sal, hash, "SQL Server");
        usuario.setActivo(activo); usuario.setDebeCambiarClave(semilla);
        return usuario;
    }

    private static String nuevoHash(char[] clave, boolean semilla) {
        byte[] sal = Seguridad.nuevaSal();
        return FORMATO_HASH + (semilla ? "-SEED" : "") + "$210000$" + Base64.getEncoder().encodeToString(sal) + "$" + Base64.getEncoder().encodeToString(Seguridad.hash(clave, sal));
    }

    private static IllegalStateException error(SQLException ex) {
        return new IllegalStateException("SQL Server: " + ex.getMessage(), ex);
    }
}
