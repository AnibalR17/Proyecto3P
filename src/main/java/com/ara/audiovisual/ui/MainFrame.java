package com.ara.audiovisual.ui;

import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.servicio.Servicios;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JTabbedPane;

public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final transient Servicios servicios;
    private final transient Usuario usuario;
    private boolean sesionCerrada;

    public MainFrame(Servicios servicios, Usuario usuario) {
        super("Gestión de Equipos Audiovisuales");
        this.servicios = servicios;
        this.usuario = usuario;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cerrarSesion(false);
            }
        });

        JLabel quien = new JLabel("  Sesión: " + usuario.getNombre() + "  |  Rol: " + usuario.getRol());
        quien.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Inventario", new EquiposPanel(servicios, usuario));
        tabs.addTab("Salidas y devoluciones", new MovimientosPanel(servicios, usuario));
        if (usuario.getRol().esAdmin()) {
            tabs.addTab("Usuarios", new UsuariosPanel(servicios, usuario));
            tabs.addTab("Auditoría", new AuditoriaPanel(servicios, usuario));
            tabs.addTab("Respaldo", new RespaldoPanel(servicios, usuario));
        }
        tabs.addChangeListener(e -> ((PanelBase) tabs.getSelectedComponent()).refrescar());

        JMenuBar barra = new JMenuBar();
        JMenu menu = new JMenu("Sesión");
        JMenuItem cambiar = new JMenuItem("Cambiar contraseña…");
        cambiar.addActionListener(e -> CambiarClaveDialogo.mostrar(this, servicios, usuario, false));
        JMenuItem salir = new JMenuItem("Cerrar sesión");
        salir.addActionListener(e -> cerrarSesion(true));
        menu.add(cambiar);
        menu.add(salir);
        barra.add(menu);
        setJMenuBar(barra);

        add(quien, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        setMinimumSize(new Dimension(900, 520));
        setSize(1050, 620);
        setLocationRelativeTo(null);

        ((PanelBase) tabs.getSelectedComponent()).refrescar();
    }

    private void cerrarSesion(boolean volverAlLogin) {
        if (!sesionCerrada) {
            sesionCerrada = true;
            servicios.auth.cerrarSesion(usuario);
        }
        dispose();
        if (volverAlLogin) {
            new LoginFrame(servicios).setVisible(true);
        } else {
            System.exit(0);
        }
    }
}
