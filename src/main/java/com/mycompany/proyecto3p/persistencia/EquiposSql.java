package com.mycompany.proyecto3p.persistencia;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import java.util.List;
import static com.mycompany.proyecto3p.servicio.ServicioSql.*;

/** Catálogo de tipos de equipo; conserva la tabla categoria_equipo del esquema existente. */
public class EquiposSql {
    private final ServicioSql servicio;
    private final Usuario usuario;
    public EquiposSql(ServicioSql servicio, Usuario usuario) { this.servicio=servicio; this.usuario=usuario; }

    public record Equipo(int id, String nombre, String prefijo, String tipo, boolean activo) {
        @Override public String toString() { return nombre + (activo ? "" : " (inactivo)"); }
    }

    public List<Equipo> listarEquipos(boolean soloActivos) {
        return servicio.consultar(usuario,c -> {
            var equipos=listar(c,"SELECT id,nombre,prefijo,tipo,activo FROM dbo.categoria_equipo WHERE (?=0 OR activo=1) ORDER BY nombre",
                    f -> new Equipo(f.getInt(1),f.getString(2),f.getString(3),f.getString(4),f.getBoolean(5)),soloActivos);
            auditar(c,"CONSULTA","categoria_equipo",null); return equipos;
        });
    }

    public void guardar(Integer id,String nombre,String prefijo,String tipo,boolean activo) {
        nombre=nombre.trim(); prefijo=prefijo.trim().toUpperCase(java.util.Locale.ROOT);
        if(nombre.isEmpty() || nombre.length()>100)throw new IllegalArgumentException("Escriba un nombre de equipo de hasta 100 caracteres.");
        if(!prefijo.matches("[A-Z0-9]{1,10}"))throw new IllegalArgumentException("El prefijo debe tener entre 1 y 10 letras o números.");
        if(!List.of("EQUIPO","MATERIAL_PUBLICITARIO").contains(tipo))throw new IllegalArgumentException("Seleccione un tipo válido.");
        String equipoNombre=nombre,equipoPrefijo=prefijo;
        servicio.escribir(usuario,c -> {
            if(id==null)ejecutar(c,"INSERT dbo.categoria_equipo(nombre,prefijo,tipo,activo) VALUES(?,?,?,?)",equipoNombre,equipoPrefijo,tipo,activo);
            else if(ejecutar(c,"UPDATE dbo.categoria_equipo SET nombre=?,prefijo=?,tipo=?,activo=? WHERE id=?",equipoNombre,equipoPrefijo,tipo,activo,id)==0)
                throw new IllegalArgumentException("El equipo seleccionado ya no existe.");
            return null;
        });
    }
}
