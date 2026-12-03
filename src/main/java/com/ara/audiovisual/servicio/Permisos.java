package com.ara.audiovisual.servicio;

import com.ara.audiovisual.modelo.Usuario;

final class Permisos {
    private Permisos() { }

    static void exigirActivo(Usuario actor) {
        if (actor == null || !actor.isActivo()) {
            throw new AccesoDenegadoException("La sesión no es válida o el usuario está desactivado.");
        }
    }

    static void exigirEscritura(Usuario actor) {
        exigirActivo(actor);
        if (!actor.getRol().puedeEscribir()) {
            throw new AccesoDenegadoException("Su rol (" + actor.getRol() + ") no permite modificar información.");
        }
    }

    static void exigirAdmin(Usuario actor) {
        exigirActivo(actor);
        if (!actor.getRol().esAdmin()) {
            throw new AccesoDenegadoException("Solo el administrador puede realizar esta acción.");
        }
    }
}
