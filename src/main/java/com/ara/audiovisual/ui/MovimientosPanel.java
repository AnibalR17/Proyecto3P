package com.ara.audiovisual.ui;

import com.ara.audiovisual.modelo.Equipo;
import com.ara.audiovisual.modelo.Movimiento;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.servicio.Servicios;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class MovimientosPanel extends PanelBase {
    private static final long serialVersionUID = 1L;

    private final transient Servicios servicios;
    private final transient Usuario usuario;
    private final DefaultTableModel modelo = Util.modelo(
            "Fecha", "Tipo", "Equipo", "Técnico", "Responsable", "Evento", "Dañado", "Observaciones");

    public MovimientosPanel(Servicios servicios, Usuario usuario) {
        this.servicios = servicios;
        this.usuario = usuario;
        setLayout(new BorderLayout(6, 6));

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (usuario.getRol().puedeEscribir()) {
            JButton salida = new JButton("Registrar salida");
            salida.addActionListener(e -> registrarSalida());
            JButton devolucion = new JButton("Registrar devolución");
            devolucion.addActionListener(e -> registrarDevolucion());
            barra.add(salida);
            barra.add(devolucion);
        }
        JButton actualizar = new JButton("Actualizar");
        actualizar.addActionListener(e -> refrescar());
        barra.add(actualizar);

        add(barra, BorderLayout.NORTH);
        add(new JScrollPane(Util.tabla(modelo)), BorderLayout.CENTER);
    }

    @Override
    public void refrescar() {
        try {
            List<Movimiento> lista = servicios.movimientos.listar(usuario);
            modelo.setRowCount(0);
            for (Movimiento m : lista) {
                modelo.addRow(new Object[]{Util.fecha(m.getFechaHora()), m.getTipo(), m.getEquipoDescripcion(),
                    m.getTecnicoNombre(), m.getResponsable(), m.getEvento(), m.isDanado() ? "Sí" : "No",
                    m.getObservaciones()});
            }
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        }
    }

    private JComboBox<Usuario> comboTecnicos() {
        List<Usuario> tecnicos = servicios.usuarios.tecnicos(usuario);
        JComboBox<Usuario> combo = new JComboBox<>(tecnicos.toArray(new Usuario[0]));
        tecnicos.stream().filter(t -> t.getId() == usuario.getId()).findFirst().ifPresent(combo::setSelectedItem);
        return combo;
    }

    private void registrarSalida() {
        try {
            List<Equipo> equipos = servicios.equipos.paraSalida(usuario);
            if (equipos.isEmpty()) {
                Util.info(this, "No hay equipos disponibles ni reservados para registrar una salida.");
                return;
            }
            JComboBox<Equipo> equipo = new JComboBox<>(equipos.toArray(new Equipo[0]));
            JComboBox<Usuario> tecnico = comboTecnicos();
            JTextField responsable = new JTextField(22);
            JTextField evento = new JTextField(22);
            JTextField observaciones = new JTextField(22);
            if (!Util.formulario(this, "Registrar salida",
                    new String[]{"Equipo:", "Técnico:", "Responsable que recibe:", "Evento:", "Observaciones:"},
                    new JComponent[]{equipo, tecnico, responsable, evento, observaciones})) {
                return;
            }
            servicios.movimientos.registrarSalida(usuario,
                    ((Equipo) equipo.getSelectedItem()).getId(),
                    ((Usuario) tecnico.getSelectedItem()).getId(),
                    responsable.getText(), evento.getText(), observaciones.getText());
            refrescar();
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        }
    }

    private void registrarDevolucion() {
        try {
            List<Movimiento> abiertas = servicios.movimientos.salidasAbiertas(usuario);
            if (abiertas.isEmpty()) {
                Util.info(this, "No hay equipos pendientes de devolución.");
                return;
            }
            JComboBox<Etiqueta> salida = new JComboBox<>(abiertas.stream().map(Etiqueta::new).toArray(Etiqueta[]::new));
            JComboBox<Usuario> tecnico = comboTecnicos();
            JCheckBox danado = new JCheckBox("El equipo regresa dañado");
            JTextField observaciones = new JTextField(22);
            if (!Util.formulario(this, "Registrar devolución",
                    new String[]{"Equipo prestado:", "Técnico que recibe:", "Estado:", "Observaciones:"},
                    new JComponent[]{salida, tecnico, danado, observaciones})) {
                return;
            }
            servicios.movimientos.registrarDevolucion(usuario,
                    ((Etiqueta) salida.getSelectedItem()).salida.getId(),
                    ((Usuario) tecnico.getSelectedItem()).getId(),
                    danado.isSelected(), observaciones.getText());
            refrescar();
        } catch (RuntimeException ex) {
            Util.error(this, ex);
        }
    }

    /** Texto que se muestra para cada salida pendiente en el combo. */
    private static final class Etiqueta {
        final Movimiento salida;

        Etiqueta(Movimiento salida) {
            this.salida = salida;
        }

        @Override
        public String toString() {
            return salida.getEquipoDescripcion() + "  —  " + salida.getResponsable()
                    + " (" + salida.getEvento() + ")";
        }
    }
}
