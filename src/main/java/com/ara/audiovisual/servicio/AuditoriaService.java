package com.ara.audiovisual.servicio;

import com.ara.audiovisual.modelo.RegistroAuditoria;
import com.ara.audiovisual.modelo.TipoAccion;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.persistencia.Datos;
import com.ara.audiovisual.persistencia.Repositorio;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class AuditoriaService {
    private final Repositorio repo;

    AuditoriaService(Repositorio repo) {
        this.repo = repo;
    }

    
    static void anotar(Datos d, String usuario, TipoAccion tipo, String detalle) {
        d.auditoria.add(new RegistroAuditoria(d.nuevoId(), LocalDateTime.now(), usuario, tipo, detalle));
    }

    
    void consulta(Usuario actor, String detalle) {
        repo.escribir(d -> {
            anotar(d, actor.getUsername(), TipoAccion.CONSULTA, detalle);
            return null;
        });
    }

    
    public List<RegistroAuditoria> listar(Usuario actor) {
        Permisos.exigirAdmin(actor);
        return repo.escribir(d -> {
            anotar(d, actor.getUsername(), TipoAccion.CONSULTA, "Consultó la auditoría");
            List<RegistroAuditoria> copia = new ArrayList<>(d.auditoria);
            Collections.reverse(copia);
            return copia;
        });
    }
}
