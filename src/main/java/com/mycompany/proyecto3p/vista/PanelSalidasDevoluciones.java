package com.mycompany.proyecto3p.vista;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * Registro de salidas y devoluciones de equipos por reserva.
 * Recibe los datos mediante la interfaz Datos. El constructor vacío inicia sin registros;
 * para consultar y modificar información real se debe proporcionar su implementación.
 */
public class PanelSalidasDevoluciones extends JPanel implements PanelActualizable {

    // ===================== lo que el panel necesita de la BD =====================

    public static class Item {
        public final int id;
        public final String nombre;
        public Item(int id, String nombre) { this.id = id; this.nombre = nombre; }
        @Override public String toString() { return (id == 0 ? "" : id + " - ") + nombre; }
    }

    /** Reserva APROBADA (o ya FINALIZADA) con sus movimientos. */
    public static class ReservaMov {
        public int id;                  // reserva.id
        public String numero;           // reserva.numero_solicitud
        public String evento;           // evento.nombre
        public String inicio, fin;      // evento con margen
        public String salida;           // movimiento tipo SALIDA (fecha_hora) o null
        public String devolucion;       // movimiento tipo DEVOLUCION (fecha_hora) o null
        public String estado;           // APROBADA o FINALIZADA
        public ReservaMov(int id, String numero, String evento, String inicio, String fin,
                          String salida, String devolucion, String estado) {
            this.id = id; this.numero = numero; this.evento = evento;
            this.inicio = inicio; this.fin = fin;
            this.salida = salida; this.devolucion = devolucion; this.estado = estado;
        }
    }

    /** Unidad asignada a la reserva (reserva_unidad + equipo_unidad + categoria). */
    public static class Equipo {
        public final String codigo, categoria;
        public Equipo(String codigo, String categoria) { this.codigo = codigo; this.categoria = categoria; }
    }

    public interface Datos {
        /** Técnicos activos asignados al evento de la reserva. */
        List<Item> tecnicos(int reservaId);
        default boolean puedeEscribir() { return false; }
        /** Reservas con estado APROBADA o FINALIZADA, con su salida/devolucion si existen. */
        List<ReservaMov> reservas();
        /** Unidades asignadas a la reserva. */
        List<Equipo> equipos(int reservaId);
        /** INSERT movimiento tipo SALIDA (la BD pone la fecha y hora actual). */
        void registrarSalida(int reservaId, int tecnicoId, String notas) throws Exception;
        /**
         * INSERT movimiento tipo DEVOLUCION (la BD finaliza la reserva sola) y, para cada
         * codigo de codigosDanados, UPDATE equipo_unidad SET estado = 'NO_DISPONIBLE'.
         */
        void registrarDevolucion(int reservaId, int tecnicoId, String notas,
                                 List<String> codigosDanados) throws Exception;
    }


    private final Datos datos;
    private List<ReservaMov> reservas = new ArrayList<>();
    private boolean puedeMarcarDanos;
    private final DefaultTableModel modeloEquipos;
    private final DefaultTableModel modeloReservas;

    public PanelSalidasDevoluciones() { this(new DatosSinConexion()); }
    public PanelSalidasDevoluciones(Datos datos) {
        this.datos=java.util.Objects.requireNonNull(datos);
        initComponents();
        modeloEquipos=new DefaultTableModel(new Object[]{"Código","Equipo","Dañado"},0){
            @Override public Class<?> getColumnClass(int c){return c==2?Boolean.class:String.class;}
            @Override public boolean isCellEditable(int r,int c){return c==2 && puedeMarcarDanos && datos.puedeEscribir();}
        };
        tblEquipos.setModel(modeloEquipos);
        modeloReservas=(DefaultTableModel)tblReservas.getModel();
        tblReservas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblReservas.getSelectionModel().addListSelectionListener(e -> {if(!e.getValueIsAdjusting())cargarSeleccion();});
        btnSalida.setEnabled(datos.puedeEscribir());btnDevolucion.setEnabled(datos.puedeEscribir());
        refrescar();
    }
    @Override public void refrescar() {
        recargar(0);
    }

    private void recargar(int reseleccionarId) {
        reservas = datos.reservas();
        modeloReservas.setRowCount(0);
        for (ReservaMov r : reservas) {
            modeloReservas.addRow(new Object[]{r.numero, r.evento, r.inicio, r.fin,
                guion(r.salida), guion(r.devolucion), bonito(r.estado)});
        }
        limpiarFormulario();
        if (reseleccionarId > 0) {
            for (int i = 0; i < reservas.size(); i++) {
                if (reservas.get(i).id == reseleccionarId) {
                    tblReservas.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
    }

    private void cargarSeleccion() {
        int fila = tblReservas.getSelectedRow();
        if (fila < 0 || fila >= reservas.size()) return;
        ReservaMov r = reservas.get(fila);
        cmbTecnico.removeAllItems();
        cmbTecnico.addItem(new Item(0,"Seleccione..."));
        for (Item tecnico : datos.tecnicos(r.id)) cmbTecnico.addItem(tecnico);
        cmbTecnico.setToolTipText("Técnicos asignados al evento. Puede administrarlos en Eventos.");
        txtReserva.setText(r.numero);
        txtEvento.setText(r.evento);
        if ("FINALIZADA".equals(r.estado)) {
            txtSituacion.setText("Finalizada (equipo devuelto)");
        } else if (r.salida == null) {
            txtSituacion.setText("Pendiente de salida");
        } else {
            txtSituacion.setText("En uso: salida registrada " + r.salida);
        }
        puedeMarcarDanos = "APROBADA".equals(r.estado) && r.salida != null && r.devolucion == null;
        modeloEquipos.setRowCount(0);
        for (Equipo e : datos.equipos(r.id)) {
            modeloEquipos.addRow(new Object[]{e.codigo, e.categoria, Boolean.FALSE});
        }
        txtNotas.setText("");
    }

    private void limpiarFormulario() {
        tblReservas.clearSelection();
        txtReserva.setText("");
        txtEvento.setText("");
        txtSituacion.setText("");
        cmbTecnico.removeAllItems();
        cmbTecnico.addItem(new Item(0,"Seleccione una reserva"));
        txtNotas.setText("");
        puedeMarcarDanos = false;
        modeloEquipos.setRowCount(0);
    }

    private static String guion(String s) { return s == null ? "-" : s; }

    private static String bonito(String estado) {
        return estado.substring(0, 1) + estado.substring(1).toLowerCase();
    }

    // ============================== acciones ==============================

    private ReservaMov reservaSeleccionada() {
        int fila = tblReservas.getSelectedRow();
        if (fila < 0 || fila >= reservas.size()) {
            aviso("Seleccione una reserva de la tabla.");
            return null;
        }
        return reservas.get(fila);
    }

    private Item tecnicoElegido() {
        Item t = (Item) cmbTecnico.getSelectedItem();
        if (t == null || t.id == 0) { aviso("Seleccione un técnico asignado al evento. Si la lista está vacía, agréguelo desde Eventos."); return null; }
        return t;
    }

    private boolean confirmar(String texto) {
        return JOptionPane.showConfirmDialog(this, texto, "Confirmar",
            JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void registrarSalida() {
        ReservaMov r = reservaSeleccionada();
        if (r == null) return;
        if (!"APROBADA".equals(r.estado)) { aviso("Solo se registran salidas de reservas Aprobadas."); return; }
        if (r.salida != null) { aviso("Esta reserva ya tiene una salida registrada."); return; }
        Item tec = tecnicoElegido();
        if (tec == null) return;
        if (!confirmar("Se registrara la SALIDA de " + modeloEquipos.getRowCount()
                + " equipos con " + tec.nombre + ". No se puede deshacer. Continuar?")) return;
        try {
            datos.registrarSalida(r.id, tec.id, txtNotas.getText().trim());
            recargar(r.id);
        } catch (Exception ex) {
            aviso(ex.getMessage());
        }
    }

    private void registrarDevolucion() {
        ReservaMov r = reservaSeleccionada();
        if (r == null) return;
        if (!"APROBADA".equals(r.estado)) { aviso("Solo se registran devoluciones de reservas Aprobadas."); return; }
        if (r.salida == null) { aviso("Primero debe registrarse la salida."); return; }
        if (r.devolucion != null) { aviso("Esta reserva ya tiene su devolucion registrada."); return; }
        Item tec = tecnicoElegido();
        if (tec == null) return;

        if (tblEquipos.isEditing()) tblEquipos.getCellEditor().stopCellEditing();
        List<String> danados = new ArrayList<>();
        for (int i = 0; i < modeloEquipos.getRowCount(); i++) {
            if (Boolean.TRUE.equals(modeloEquipos.getValueAt(i, 2))) {
                danados.add((String) modeloEquipos.getValueAt(i, 0));
            }
        }
        String notas = txtNotas.getText().trim();
        if (!danados.isEmpty() && notas.isEmpty()) {
            aviso("Hay equipos danados: escriba en las observaciones que paso con ellos.");
            return;
        }
        if (!confirmar("Se registrara la devolucion COMPLETA de " + modeloEquipos.getRowCount()
                + " equipos (" + danados.size() + " danados). La reserva quedara finalizada "
                + "y no se puede deshacer. Continuar?")) return;
        try {
            datos.registrarDevolucion(r.id, tec.id, notas, danados);
            recargar(r.id);
        } catch (Exception ex) {
            aviso(ex.getMessage());
        }
    }

    private void aviso(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Entradas y Salidas", JOptionPane.WARNING_MESSAGE);
    }

    /** No genera registros ni simula escrituras mientras no exista un servicio configurado. */
    private static final class DatosSinConexion implements Datos {
        @Override public List<Item> tecnicos(int reservaId) { return List.of(); }
        @Override public List<ReservaMov> reservas() { return List.of(); }
        @Override public List<Equipo> equipos(int reservaId) { return List.of(); }
        @Override public void registrarSalida(int reservaId, int tecnicoId, String notas) {
            throw new IllegalStateException("El servicio de entradas y salidas no está disponible.");
        }
        @Override public void registrarDevolucion(int reservaId, int tecnicoId, String notas,
                                                List<String> codigosDanados) {
            throw new IllegalStateException("El servicio de entradas y salidas no está disponible.");
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        lblReserva = new javax.swing.JLabel();
        txtReserva = new javax.swing.JTextField();
        lblEvento = new javax.swing.JLabel();
        txtEvento = new javax.swing.JTextField();
        lblSituacion = new javax.swing.JLabel();
        txtSituacion = new javax.swing.JTextField();
        lblTecnico = new javax.swing.JLabel();
        cmbTecnico = new javax.swing.JComboBox<>();
        lblNotas = new javax.swing.JLabel();
        txtNotas = new javax.swing.JTextArea();
        spNotas = new javax.swing.JScrollPane();
        lblEquipos = new javax.swing.JLabel();
        tblEquipos = new javax.swing.JTable();
        spEquipos = new javax.swing.JScrollPane();
        btnSalida = new javax.swing.JButton();
        btnDevolucion = new javax.swing.JButton();
        btnLimpiar = new javax.swing.JButton();
        tblReservas = new javax.swing.JTable();
        spReservas = new javax.swing.JScrollPane();
        lblTitulo = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 247, 251));
        lblReserva.setText("Reserva seleccionada");
        lblReserva.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblReserva.setForeground(new java.awt.Color(31, 41, 55));
        txtReserva.setEditable(false);
        lblEvento.setText("Evento");
        lblEvento.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblEvento.setForeground(new java.awt.Color(31, 41, 55));
        txtEvento.setEditable(false);
        lblSituacion.setText("Situación");
        lblSituacion.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblSituacion.setForeground(new java.awt.Color(31, 41, 55));
        txtSituacion.setEditable(false);
        lblTecnico.setText("Técnico responsable");
        lblTecnico.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblTecnico.setForeground(new java.awt.Color(31, 41, 55));
        lblNotas.setText("Observaciones");
        lblNotas.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblNotas.setForeground(new java.awt.Color(31, 41, 55));
        txtNotas.setEditable(true);
        txtNotas.setColumns(20);
        txtNotas.setRows(4);
        txtNotas.setLineWrap(true);
        txtNotas.setWrapStyleWord(true);
        spNotas.setViewportView(txtNotas);
        lblEquipos.setText("Equipos asignados (marque los dañados)");
        lblEquipos.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblEquipos.setForeground(new java.awt.Color(31, 41, 55));
        tblEquipos.setModel(new javax.swing.table.DefaultTableModel(new Object[0][0], new String[]{"Código", "Equipo", "Dañado"}) {
            Class[] types = new Class[]{java.lang.String.class, java.lang.String.class, java.lang.Boolean.class};
            boolean[] canEdit = new boolean[]{false, false, true};
            @Override public Class getColumnClass(int columnIndex) { return types[columnIndex]; }
            @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return canEdit[columnIndex]; }
        });
        tblEquipos.setRowHeight(24);
        spEquipos.setViewportView(tblEquipos);
        btnSalida.setText("Registrar salida");
        btnSalida.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnSalida.setBackground(new java.awt.Color(29, 78, 216));
        btnSalida.setForeground(new java.awt.Color(255, 255, 255));
        btnSalida.addActionListener(this::btnSalidaActionPerformed);
        btnDevolucion.setText("Registrar devolución");
        btnDevolucion.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnDevolucion.setBackground(new java.awt.Color(29, 78, 216));
        btnDevolucion.setForeground(new java.awt.Color(255, 255, 255));
        btnDevolucion.addActionListener(this::btnDevolucionActionPerformed);
        btnLimpiar.setText("Limpiar");
        btnLimpiar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnLimpiar.setBackground(new java.awt.Color(29, 78, 216));
        btnLimpiar.setForeground(new java.awt.Color(255, 255, 255));
        btnLimpiar.addActionListener(this::btnLimpiarActionPerformed);
        tblReservas.setModel(new javax.swing.table.DefaultTableModel(new Object[0][0], new String[]{"N.º solicitud", "Evento", "Inicio", "Fin", "Salida", "Devolución", "Estado"}) {
            Class[] types = new Class[]{java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class};
            boolean[] canEdit = new boolean[]{false, false, false, false, false, false, false};
            @Override public Class getColumnClass(int columnIndex) { return types[columnIndex]; }
            @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return canEdit[columnIndex]; }
        });
        tblReservas.setRowHeight(24);
        spReservas.setViewportView(tblReservas);
        lblTitulo.setText("Entradas y salidas de equipos");
        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24));
        lblTitulo.setForeground(new java.awt.Color(31, 41, 55));
        lblTitulo.setHorizontalAlignment(0);
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTitulo, 0, 910, 32767)
            .addGroup(layout.createSequentialGroup().addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblReserva, 0, 200, 32767)
            .addComponent(txtReserva, 0, 200, 32767)
            .addComponent(lblEvento, 0, 200, 32767)
            .addComponent(txtEvento, 0, 200, 32767)
            .addComponent(lblSituacion, 0, 200, 32767)
            .addComponent(txtSituacion, 0, 200, 32767)
            .addComponent(lblTecnico, 0, 200, 32767)
            .addComponent(cmbTecnico, 0, 200, 32767)
            .addComponent(lblNotas, 0, 200, 32767)
            .addComponent(spNotas, 0, 280, 32767))
            .addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblEquipos, 0, 200, 32767)
            .addComponent(spEquipos, 0, 330, 32767))
            .addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnSalida, -2, 175, -2)
            .addComponent(btnDevolucion, -2, 175, -2)
            .addComponent(btnLimpiar, -2, 175, -2)))
            .addComponent(spReservas, 0, 910, 32767))
            .addGap(20, 20, 20)));
        layout.setVerticalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addComponent(lblTitulo, -2, -1, -2)
            .addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addComponent(lblReserva, -2, -1, -2)
            .addGap(4, 4, 4)
            .addComponent(txtReserva, -2, 28, -2)
            .addGap(10, 10, 10)
            .addComponent(lblEvento, -2, -1, -2)
            .addGap(4, 4, 4)
            .addComponent(txtEvento, -2, 28, -2)
            .addGap(10, 10, 10)
            .addComponent(lblSituacion, -2, -1, -2)
            .addGap(4, 4, 4)
            .addComponent(txtSituacion, -2, 28, -2)
            .addGap(10, 10, 10)
            .addComponent(lblTecnico, -2, -1, -2)
            .addGap(4, 4, 4)
            .addComponent(cmbTecnico, -2, 30, -2)
            .addGap(10, 10, 10)
            .addComponent(lblNotas, -2, -1, -2)
            .addGap(4, 4, 4)
            .addComponent(spNotas, 50, 65, 32767))
            .addGroup(layout.createSequentialGroup().addComponent(lblEquipos, -2, -1, -2)
            .addGap(6, 6, 6)
            .addComponent(spEquipos, 200, 300, 32767))
            .addGroup(layout.createSequentialGroup().addComponent(btnSalida, -2, 36, -2)
            .addGap(14, 14, 14)
            .addComponent(btnDevolucion, -2, 36, -2)
            .addGap(14, 14, 14)
            .addComponent(btnLimpiar, -2, 36, -2)))
            .addGap(20, 20, 20)
            .addComponent(spReservas, 120, 190, 32767)
            .addGap(20, 20, 20)));
    }// </editor-fold>//GEN-END:initComponents

    private void btnSalidaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSalidaActionPerformed
        registrarSalida();
    }//GEN-LAST:event_btnSalidaActionPerformed

    private void btnDevolucionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDevolucionActionPerformed
        registrarDevolucion();
    }//GEN-LAST:event_btnDevolucionActionPerformed

    private void btnLimpiarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLimpiarActionPerformed
        limpiarFormulario();
    }//GEN-LAST:event_btnLimpiarActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel lblReserva;
    private javax.swing.JTextField txtReserva;
    private javax.swing.JLabel lblEvento;
    private javax.swing.JTextField txtEvento;
    private javax.swing.JLabel lblSituacion;
    private javax.swing.JTextField txtSituacion;
    private javax.swing.JLabel lblTecnico;
    private javax.swing.JComboBox<com.mycompany.proyecto3p.vista.PanelSalidasDevoluciones.Item> cmbTecnico;
    private javax.swing.JLabel lblNotas;
    private javax.swing.JTextArea txtNotas;
    private javax.swing.JScrollPane spNotas;
    private javax.swing.JLabel lblEquipos;
    private javax.swing.JTable tblEquipos;
    private javax.swing.JScrollPane spEquipos;
    private javax.swing.JButton btnSalida;
    private javax.swing.JButton btnDevolucion;
    private javax.swing.JButton btnLimpiar;
    private javax.swing.JTable tblReservas;
    private javax.swing.JScrollPane spReservas;
    private javax.swing.JLabel lblTitulo;
    // End of variables declaration//GEN-END:variables
}
