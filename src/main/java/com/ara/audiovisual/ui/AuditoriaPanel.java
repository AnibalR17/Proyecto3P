package com.ara.audiovisual.ui;

import com.ara.audiovisual.modelo.RegistroAuditoria;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.servicio.Servicios;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;

/** Solo visible para el administrador: quién hizo qué (escrituras y consultas). */
public class AuditoriaPanel extends PanelBase {
    private static final long serialVersionUID = 1L;

    private final transient Servicios servicios;
    private final transient Usuario usuario;
    private final DefaultTableModel modelo = Util.modelo("Fecha", "Usuario", "Tipo", "Detalle");

    public AuditoriaPanel(Servicios servicios, Usuario usuario) {
        this.servicios = servicios;
        this.usuario = usuario;
        setLayout(new BorderLayout(6, 6));

        JButton actualizar = new JButton("Actualizar");
        actualizar.addActionListener(e -> refrescar());
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT));
        barra.add(actualizar);
        add(barra, BorderLayout.NORTH);
        add(new JScrollPane(Util.tabla(modelo)), BorderLayout.CENTER);
    }

    @Override
    public void refrescar() {
        try {
            List<RegistroAuditoria> lista = servicios.auditoria.listar(usuario);
            modelo.setRowCount(0);
            for (RegistroAuditoria r : lista) {
                modelo.addRow(new Object[]{Util.fecha(r.getFechaHora()), r.getUsuario(), r.getTipo(), r.getDetalle()});
            }
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        }
    }
}
