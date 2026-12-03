package com.ara.audiovisual.servicio;

import com.ara.audiovisual.modelo.Rol;
import com.ara.audiovisual.modelo.TipoAccion;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.persistencia.Repositorio;
import java.nio.file.Path;

/** Punto único de acceso a todos los servicios. */
public class Servicios {
    public static final String ADMIN_INICIAL = "admin";
    public static final String CLAVE_INICIAL = "Admin1234";

    public final AuditoriaService auditoria;
    public final AuthService auth;
    public final UsuarioService usuarios;
    public final EquipoService equipos;
    public final MovimientoService movimientos;
    public final RespaldoService respaldo;

    public Servicios(Path archivoDatos) {
        Repositorio repo = new Repositorio(archivoDatos);
        this.auditoria = new AuditoriaService(repo);
        this.auth = new AuthService(repo);
        this.usuarios = new UsuarioService(repo, auditoria);
        this.equipos = new EquipoService(repo, auditoria);
        this.movimientos = new MovimientoService(repo, auditoria);
        this.respaldo = new RespaldoService(repo);

        if (repo.estabaVacio()) {
            byte[] sal = Seguridad.nuevaSal();
            byte[] hash = Seguridad.hash(CLAVE_INICIAL.toCharArray(), sal);
            repo.escribir(d -> {
                d.usuarios.add(new Usuario(d.nuevoId(), ADMIN_INICIAL, "Administrador", Rol.ADMINISTRADOR,
                        sal, hash, "sistema"));
                AuditoriaService.anotar(d, "sistema", TipoAccion.ESCRITURA, "Creó el administrador inicial");
                return null;
            });
        }
    }
}
