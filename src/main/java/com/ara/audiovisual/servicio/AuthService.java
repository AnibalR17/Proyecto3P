package com.ara.audiovisual.servicio;

import com.ara.audiovisual.modelo.TipoAccion;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.persistencia.Repositorio;

public class AuthService {
    private static final byte[] SAL_FALSA = new byte[16];
    private final Repositorio repo;

    AuthService(Repositorio repo) {
        this.repo = repo;
    }

    /** Devuelve el usuario si las credenciales son válidas; si no, lanza un error genérico. */
    public Usuario iniciarSesion(String username, char[] clave) {
        String u = username == null ? "" : username.trim().toLowerCase();
        Usuario usuario = repo.leer(d -> d.usuarios.stream()
                .filter(x -> x.getUsername().equals(u)).findFirst().orElse(null));

        boolean ok;
        if (usuario == null) {
            Seguridad.hash(clave, SAL_FALSA); // igualar tiempos de respuesta
            ok = false;
        } else {
            ok = usuario.isActivo() && Seguridad.verificar(clave, usuario.getSal(), usuario.getHash());
        }

        repo.escribir(d -> {
            AuditoriaService.anotar(d, u.isEmpty() ? "(vacío)" : u, TipoAccion.SESION,
                    ok ? "Inicio de sesión" : "Intento de inicio de sesión fallido");
            return null;
        });
        if (!ok) {
            throw new ReglaNegocioException("Usuario o contraseña incorrectos.");
        }
        return usuario;
    }

    public void cerrarSesion(Usuario actor) {
        repo.escribir(d -> {
            AuditoriaService.anotar(d, actor.getUsername(), TipoAccion.SESION, "Cierre de sesión");
            return null;
        });
    }

    public void cambiarClave(Usuario actor, char[] actual, char[] nueva) {
        Permisos.exigirActivo(actor);
        if (!Seguridad.verificar(actual, actor.getSal(), actor.getHash())) {
            throw new ReglaNegocioException("La contraseña actual no es correcta.");
        }
        Seguridad.validarClave(nueva);
        if (java.util.Arrays.equals(actual, nueva)) {
            throw new ReglaNegocioException("La nueva contraseña debe ser distinta de la actual.");
        }
        byte[] sal = Seguridad.nuevaSal();
        byte[] hash = Seguridad.hash(nueva, sal);
        repo.escribir(d -> {
            actor.setClave(sal, hash);
            actor.setDebeCambiarClave(false);
            AuditoriaService.anotar(d, actor.getUsername(), TipoAccion.ESCRITURA, "Cambió su contraseña");
            return null;
        });
    }
}
