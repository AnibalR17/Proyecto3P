package com.ara.audiovisual.ui;

import com.ara.audiovisual.modelo.Rol;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.servicio.Servicios;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Solo visible para el administrador: los usuarios se crean aquí, no existe autoregistro. */
public class UsuariosPanel extends PanelBase {
    private static final long serialVersionUID = 1L;

    private final transient Servicios servicios;
    private final transient Usuario usuario;
    private final DefaultTableModel modelo = Util.modelo(
            "Usuario", "Nombre", "Rol", "Activo", "Debe cambiar clave", "Creado por", "Creado el");
    private final JTable tabla = Util.tabla(modelo);
    private transient List<Usuario> actuales = new ArrayList<>();

    public UsuariosPanel(Servicios servicios, Usuario usuario) {
        this.servicios = servicios;
        this.usuario = usuario;
        setLayout(new BorderLayout(6, 6));

        JButton crear = new JButton("Crear usuario");
        crear.addActionListener(e -> crear());
        JButton estado = new JButton("Activar / desactivar");
        estado.addActionListener(e -> alternarEstado());
        JButton reset = new JButton("Restablecer contraseña");
        reset.addActionListener(e -> restablecer());
        JButton actualizar = new JButton("Actualizar");
        actualizar.addActionListener(e -> refrescar());

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT));
        barra.add(crear);
        barra.add(estado);
        barra.add(reset);
        barra.add(actualizar);
        add(barra, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
    }

    @Override
    public void refrescar() {
        try {
            actuales = servicios.usuarios.listar(usuario);
            modelo.setRowCount(0);
            for (Usuario u : actuales) {
                modelo.addRow(new Object[]{u.getUsername(), u.getNombre(), u.getRol(),
                    u.isActivo() ? "Sí" : "No", u.isDebeCambiarClave() ? "Sí" : "No",
                    u.getCreadoPor(), Util.fecha(u.getCreadoEn())});
            }
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        }
    }

    private Usuario seleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            Util.info(this, "Seleccione un usuario de la tabla.");
            return null;
        }
        return actuales.get(tabla.convertRowIndexToModel(fila));
    }

    private void crear() {
        JTextField user = new JTextField(20);
        JTextField nombre = new JTextField(20);
        JComboBox<Rol> rol = new JComboBox<>(Rol.values());
        JPasswordField clave = new JPasswordField(20);
        if (!Util.formulario(this, "Crear usuario",
                new String[]{"Usuario:", "Nombre completo:", "Rol:", "Contraseña temporal:"},
                new JComponent[]{user, nombre, rol, clave})) {
            clave.setText("");
            return;
        }
        char[] pass = clave.getPassword();
        try {
            servicios.usuarios.crear(usuario, user.getText(), nombre.getText(), (Rol) rol.getSelectedItem(), pass);
            Util.info(this, "Usuario creado. Deberá cambiar su contraseña en el primer ingreso.");
            refrescar();
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        } finally {
            Arrays.fill(pass, '\0');
        }
    }

    private void alternarEstado() {
        Usuario u = seleccionado();
        if (u == null) {
            return;
        }
        try {
            servicios.usuarios.cambiarEstado(usuario, u.getId(), !u.isActivo());
            refrescar();
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        }
    }

    private void restablecer() {
        Usuario u = seleccionado();
        if (u == null) {
            return;
        }
        JPasswordField clave = new JPasswordField(20);
        if (!Util.formulario(this, "Restablecer contraseña de " + u.getUsername(),
                new String[]{"Nueva contraseña temporal:"}, new JComponent[]{clave})) {
            return;
        }
        char[] pass = clave.getPassword();
        try {
            servicios.usuarios.restablecerClave(usuario, u.getId(), pass);
            Util.info(this, "Contraseña restablecida. El usuario deberá cambiarla al ingresar.");
            refrescar();
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        } finally {
            Arrays.fill(pass, '\0');
        }
    }
}
