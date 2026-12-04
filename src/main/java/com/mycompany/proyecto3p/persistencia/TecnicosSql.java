package com.mycompany.proyecto3p.persistencia;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import java.util.List;
import static com.mycompany.proyecto3p.servicio.ServicioSql.*;

public class TecnicosSql {
    private final ServicioSql servicio;
    private final Usuario usuario;
    public TecnicosSql(ServicioSql servicio,Usuario usuario) { this.servicio=servicio; this.usuario=usuario; }

    public record Tecnico(int id,String nombre,String telefono,String email,boolean activo) {
        @Override public String toString() { return (id == 0 ? "" : id + " - ") + nombre + (activo ? "" : " (inactivo)"); }
    }

    public List<Tecnico> listarTecnicos(boolean soloActivos) {
        return servicio.consultar(usuario,c -> {
            var tecnicos=listar(c,"SELECT id,nombre,telefono,email,activo FROM dbo.tecnico WHERE (?=0 OR activo=1) ORDER BY nombre",
                    f -> new Tecnico(f.getInt(1),f.getString(2),f.getString(3),f.getString(4),f.getBoolean(5)),soloActivos);
            auditar(c,"CONSULTA","tecnico",null); return tecnicos;
        });
    }

    public void guardar(Integer id,String nombre,String telefono,String email,boolean activo) {
        nombre=nombre.trim(); telefono=telefono.trim(); email=email.trim();
        if(nombre.isEmpty() || nombre.length()>100)throw new IllegalArgumentException("Escriba el nombre del técnico (máximo 100 caracteres).");
        if(telefono.length()>30 || email.length()>150)throw new IllegalArgumentException("Revise la longitud del teléfono o correo.");
        if(!email.isEmpty() && !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))throw new IllegalArgumentException("Escriba un correo válido o deje el campo vacío.");
        String tecnicoNombre=nombre,tecnicoTelefono=telefono,tecnicoEmail=email;
        servicio.escribir(usuario,c -> {
            if(id==null)ejecutar(c,"INSERT dbo.tecnico(nombre,telefono,email,activo) VALUES(?,?,?,?)",tecnicoNombre,tecnicoTelefono,tecnicoEmail,activo);
            else if(ejecutar(c,"UPDATE dbo.tecnico SET nombre=?,telefono=?,email=?,activo=? WHERE id=?",tecnicoNombre,tecnicoTelefono,tecnicoEmail,activo,id)==0)
                throw new IllegalArgumentException("El técnico seleccionado ya no existe.");
            return null;
        });
    }
}
