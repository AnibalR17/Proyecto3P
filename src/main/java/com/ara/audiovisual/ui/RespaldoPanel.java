package com.ara.audiovisual.ui;

import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.servicio.Servicios;
import java.awt.BorderLayout;
import java.nio.file.Path;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Solo visible para el administrador: respaldo manual de toda la información. */
public class RespaldoPanel extends PanelBase {
    private static final long serialVersionUID = 1L;

    private final transient Servicios servicios;
    private final transient Usuario usuario;
    private final JLabel resultado = new JLabel(" ");

    public RespaldoPanel(Servicios servicios, Usuario usuario) {
        this.servicios = servicios;
        this.usuario = usuario;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel texto = new JLabel("<html>El respaldo se genera solo cuando usted lo pide. "
                + "Crea un archivo .zip con usuarios, equipos, movimientos y auditoría.<br>"
                + "Guárdelo en una carpeta distinta a la del sistema (otro disco o una unidad compartida).</html>");
        JButton crear = new JButton("Crear respaldo manual…");
        crear.addActionListener(e -> respaldar());

        JPanel centro = new JPanel(new BorderLayout(10, 10));
        centro.add(texto, BorderLayout.NORTH);
        JPanel boton = new JPanel();
        boton.add(crear);
        centro.add(boton, BorderLayout.CENTER);
        centro.add(resultado, BorderLayout.SOUTH);
        add(centro, BorderLayout.NORTH);
    }

    @Override
    public void refrescar() {
        // Sin datos que recargar.
    }

    private void respaldar() {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Carpeta donde guardar el respaldo");
        selector.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Path zip = servicios.respaldo.respaldar(usuario, selector.getSelectedFile().toPath());
            resultado.setText("Último respaldo: " + zip);
            Util.info(this, "Respaldo creado:\n" + zip);
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        }
    }
}
