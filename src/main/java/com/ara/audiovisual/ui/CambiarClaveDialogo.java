package com.ara.audiovisual.ui;

import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.servicio.Servicios;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import java.awt.Component;
import java.util.Arrays;
import javax.swing.JComponent;
import javax.swing.JPasswordField;

public final class CambiarClaveDialogo {
    private CambiarClaveDialogo() { }

    /**
     * Pide la contraseña actual y la nueva. Si es obligatorio, repite hasta que se cambie
     * o el usuario cancele. Devuelve true si la contraseña quedó cambiada.
     */
    public static boolean mostrar(Component padre, Servicios s, Usuario usuario, boolean obligatorio) {
        return mostrar(padre, (actual, nueva) -> s.auth.cambiarClave(usuario, actual, nueva), obligatorio);
    }

    public static boolean mostrar(Component padre, ServicioSql s, Usuario usuario, boolean obligatorio) {
        return mostrar(padre, (actual, nueva) -> s.cambiarClave(usuario, actual, nueva), obligatorio);
    }

    @FunctionalInterface
    private interface CambioClave { void ejecutar(char[] actual, char[] nueva); }

    private static boolean mostrar(Component padre, CambioClave cambio, boolean obligatorio) {
        String titulo = obligatorio ? "Debe cambiar su contraseña" : "Cambiar contraseña";
        while (true) {
            JPasswordField actual = new JPasswordField(18);
            JPasswordField nueva = new JPasswordField(18);
            JPasswordField repetir = new JPasswordField(18);
            boolean ok = Util.formulario(padre, titulo,
                    new String[]{"Contraseña actual:", "Nueva contraseña:", "Repetir nueva:"},
                    new JComponent[]{actual, nueva, repetir});
            if (!ok) {
                return false;
            }
            char[] a = actual.getPassword();
            char[] n = nueva.getPassword();
            char[] r = repetir.getPassword();
            try {
                if (!Arrays.equals(n, r)) {
                    Util.info(padre, "Las contraseñas nuevas no coinciden.");
                    continue;
                }
                cambio.ejecutar(a, n);
                Util.info(padre, "Contraseña actualizada.");
                return true;
            } catch (RuntimeException e) {
                Util.error(padre, e);
            } finally {
                Arrays.fill(a, '\0');
                Arrays.fill(n, '\0');
                Arrays.fill(r, '\0');
            }
        }
    }
}
