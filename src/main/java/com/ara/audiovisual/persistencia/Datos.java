package com.ara.audiovisual.persistencia;

import com.ara.audiovisual.modelo.Equipo;
import com.ara.audiovisual.modelo.Movimiento;
import com.ara.audiovisual.modelo.RegistroAuditoria;
import com.ara.audiovisual.modelo.Usuario;
import java.io.Serializable;
import java.util.ArrayList;

/** Contenedor de todos los datos del sistema (lo que se guarda en disco y se respalda). */
public class Datos implements Serializable {
    private static final long serialVersionUID = 1L;

    public final ArrayList<Usuario> usuarios = new ArrayList<>();
    public final ArrayList<Equipo> equipos = new ArrayList<>();
    public final ArrayList<Movimiento> movimientos = new ArrayList<>();
    public final ArrayList<RegistroAuditoria> auditoria = new ArrayList<>();
    private long siguienteId = 1;

    public long nuevoId() {
        return siguienteId++;
    }
}
