package com.ara.audiovisual.ui;

import com.ara.audiovisual.modelo.Equipo;
import com.ara.audiovisual.modelo.EstadoEquipo;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.servicio.Servicios;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class EquiposPanel extends PanelBase {
    private static final long serialVersionUID = 1L;

    private final transient Servicios servicios;
    private final transient Usuario usuario;
    private final DefaultTableModel modelo = Util.modelo("Código", "Nombre", "Marca", "Modelo", "Ubicación", "Estado");
    private final JTable tabla = Util.tabla(modelo);
    private transient List<Equipo> actuales = new ArrayList<>();

    public EquiposPanel(Servicios servicios, Usuario usuario) {
        this.servicios = servicios;
        this.usuario = usuario;
        setLayout(new BorderLayout(6, 6));

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (usuario.getRol().puedeEscribir()) {
            JButton nuevo = new JButton("Registrar equipo");
            nuevo.addActionListener(e -> editar(null));
            JButton editar = new JButton("Modificar");
            editar.addActionListener(e -> modificar());
            JButton estado = new JButton("Cambiar estado");
            estado.addActionListener(e -> cambiarEstado(seleccionado()));
            barra.add(nuevo);
            barra.add(editar);
            barra.add(estado);
        }
        JButton actualizar = new JButton("Actualizar");
        actualizar.addActionListener(e -> refrescar());
        barra.add(actualizar);

        add(barra, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
    }

    @Override
    public void refrescar() {
        try {
            actuales = servicios.equipos.listar(usuario);
            modelo.setRowCount(0);
            for (Equipo e : actuales) {
                modelo.addRow(new Object[]{e.getCodigo(), e.getNombre(), e.getMarca(), e.getModelo(),
                    e.getUbicacion(), e.getEstado()});
            }
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        }
    }

    private Equipo seleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            Util.info(this, "Seleccione un equipo de la tabla.");
            return null;
        }
        return actuales.get(tabla.convertRowIndexToModel(fila));
    }

    private void modificar() {
        Equipo base = seleccionado();
        if (base != null) {
            editar(base);
        }
    }

    /** Si base es null se registra un equipo nuevo; si no, se modifica el indicado. */
    private void editar(Equipo base) {
        boolean nuevo = base == null;
        JTextField codigo = new JTextField(nuevo ? "" : base.getCodigo(), 20);
        JTextField nombre = new JTextField(nuevo ? "" : base.getNombre(), 20);
        JTextField marca = new JTextField(nuevo ? "" : base.getMarca(), 20);
        JTextField modeloTxt = new JTextField(nuevo ? "" : base.getModelo(), 20);
        JTextField ubicacion = new JTextField(nuevo ? "" : base.getUbicacion(), 20);
        boolean ok = Util.formulario(this, nuevo ? "Registrar equipo" : "Modificar equipo",
                new String[]{"Código:", "Nombre:", "Marca:", "Modelo:", "Ubicación:"},
                new JComponent[]{codigo, nombre, marca, modeloTxt, ubicacion});
        if (!ok) {
            return;
        }
        try {
            if (nuevo) {
                servicios.equipos.crear(usuario, codigo.getText(), nombre.getText(), marca.getText(),
                        modeloTxt.getText(), ubicacion.getText());
            } else {
                servicios.equipos.modificar(usuario, base.getId(), codigo.getText(), nombre.getText(),
                        marca.getText(), modeloTxt.getText(), ubicacion.getText());
            }
            refrescar();
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        }
    }

    private void cambiarEstado(Equipo equipo) {
        if (equipo == null) {
            return;
        }
        JComboBox<EstadoEquipo> combo = new JComboBox<>(new EstadoEquipo[]{
            EstadoEquipo.DISPONIBLE, EstadoEquipo.RESERVADO, EstadoEquipo.MANTENIMIENTO});
        combo.setSelectedItem(equipo.getEstado());
        if (!Util.formulario(this, "Cambiar estado", new String[]{"Equipo:", "Nuevo estado:"},
                new JComponent[]{new javax.swing.JLabel(equipo.toString()), combo})) {
            return;
        }
        try {
            servicios.equipos.cambiarEstado(usuario, equipo.getId(), (EstadoEquipo) combo.getSelectedItem());
            refrescar();
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        }
    }
}
