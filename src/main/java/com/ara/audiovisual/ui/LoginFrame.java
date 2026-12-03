package com.ara.audiovisual.ui;

import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.servicio.Servicios;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

public class LoginFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final transient Servicios servicios;
    private final JTextField usuario = new JTextField(18);
    private final JPasswordField clave = new JPasswordField(18);

    public LoginFrame(Servicios servicios) {
        super("Gestión de Equipos Audiovisuales - Iniciar sesión");
        this.servicios = servicios;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel titulo = new JLabel("Inventario y Reservas de Equipos Audiovisuales", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 15f));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Usuario:"), c);
        c.gridx = 1; form.add(usuario, c);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("Contraseña:"), c);
        c.gridx = 1; form.add(clave, c);

        JButton entrar = new JButton("Ingresar");
        entrar.addActionListener(e -> ingresar());
        getRootPane().setDefaultButton(entrar);

        JPanel botones = new JPanel();
        botones.add(entrar);

        JPanel raiz = new JPanel(new BorderLayout(10, 10));
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        raiz.add(titulo, BorderLayout.NORTH);
        raiz.add(form, BorderLayout.CENTER);
        raiz.add(botones, BorderLayout.SOUTH);
        setContentPane(raiz);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void ingresar() {
        char[] pass = clave.getPassword();
        try {
            Usuario u = servicios.auth.iniciarSesion(usuario.getText(), pass);
            if (u.isDebeCambiarClave() && !CambiarClaveDialogo.mostrar(this, servicios, u, true)) {
                servicios.auth.cerrarSesion(u);
                clave.setText("");
                return;
            }
            new MainFrame(servicios, u).setVisible(true);
            dispose();
        } catch (RuntimeException e) {
            Util.error(this, e);
            clave.setText("");
            clave.requestFocusInWindow();
        } finally {
            Arrays.fill(pass, '\0');
        }
    }
}
