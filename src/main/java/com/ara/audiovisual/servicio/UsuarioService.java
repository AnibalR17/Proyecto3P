package com.ara.audiovisual.servicio;

import com.ara.audiovisual.modelo.Rol;
import com.ara.audiovisual.modelo.TipoAccion;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.persistencia.Repositorio;
import java.util.ArrayList;
import java.util.List;

/** Gestión de usuarios: solo el administrador los crea; no existe autoregistro. */
public class UsuarioService {
    private final Repositorio repo;
    private final AuditoriaService auditoria;

    UsuarioService(Repositorio repo, AuditoriaService auditoria) {
        this.repo = repo;
        this.auditoria = auditoria;
    }

    public Usuario crear(Usuario actor, String username, String nombre, Rol rol, char[] clave) {
        Permisos.exigirAdmin(actor);
        String u = username == null ? "" : username.trim().toLowerCase();
        if (!u.matches("[a-z0-9._-]{3,30}")) {
            throw new ReglaNegocioException("El usuario debe tener de 3 a 30 caracteres (letras, números, punto, guion).");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("El nombre es obligatorio.");
        }
        if (rol == null) {
            throw new ReglaNegocioException("Seleccione un rol.");
        }
        Seguridad.validarClave(clave);
        byte[] sal = Seguridad.nuevaSal();
        byte[] hash = Seguridad.hash(clave, sal);

        return repo.escribir(d -> {
            if (d.usuarios.stream().anyMatch(x -> x.getUsername().equals(u))) {
                throw new ReglaNegocioException("Ya existe un usuario con ese nombre.");
            }
            Usuario nuevo = new Usuario(d.nuevoId(), u, nombre.trim(), rol, sal, hash, actor.getUsername());
            d.usuarios.add(nuevo);
            AuditoriaService.anotar(d, actor.getUsername(), TipoAccion.ESCRITURA,
                    "Creó el usuario " + u + " con rol " + rol);
            return nuevo;
        });
    }

    public List<Usuario> listar(Usuario actor) {
        Permisos.exigirAdmin(actor);
        auditoria.consulta(actor, "Consultó la lista de usuarios");
        return repo.leer(d -> new ArrayList<>(d.usuarios));
    }

    /** Usuarios que pueden figurar como técnico en una salida o devolución (Editor o Administrador activos). */
    public List<Usuario> tecnicos(Usuario actor) {
        Permisos.exigirActivo(actor);
        return repo.leer(d -> d.usuarios.stream()
                .filter(x -> x.isActivo() && x.getRol().puedeEscribir()).toList());
    }

    public void cambiarEstado(Usuario actor, long usuarioId, boolean activo) {
        Permisos.exigirAdmin(actor);
        if (actor.getId() == usuarioId) {
            throw new ReglaNegocioException("No puede desactivar su propio usuario.");
        }
        repo.escribir(d -> {
            Usuario u = buscar(d.usuarios, usuarioId);
            u.setActivo(activo);
            AuditoriaService.anotar(d, actor.getUsername(), TipoAccion.ESCRITURA,
                    (activo ? "Activó" : "Desactivó") + " al usuario " + u.getUsername());
            return null;
        });
    }

    public void restablecerClave(Usuario actor, long usuarioId, char[] nueva) {
        Permisos.exigirAdmin(actor);
        Seguridad.validarClave(nueva);
        byte[] sal = Seguridad.nuevaSal();
        byte[] hash = Seguridad.hash(nueva, sal);
        repo.escribir(d -> {
            Usuario u = buscar(d.usuarios, usuarioId);
            u.setClave(sal, hash);
            u.setDebeCambiarClave(true);
            AuditoriaService.anotar(d, actor.getUsername(), TipoAccion.ESCRITURA,
                    "Restableció la contraseña de " + u.getUsername());
            return null;
        });
    }

    private static Usuario buscar(List<Usuario> lista, long id) {
        return lista.stream().filter(x -> x.getId() == id).findFirst()
                .orElseThrow(() -> new ReglaNegocioException("El usuario ya no existe."));
    }
}
