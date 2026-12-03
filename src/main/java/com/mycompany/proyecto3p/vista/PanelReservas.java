package com.mycompany.proyecto3p.vista;

import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * Gestión de reservas de equipos.
 * Recibe los datos mediante la interfaz Datos. El constructor vacío inicia sin registros;
 * para consultar y modificar información real se debe proporcionar su implementación.
 */
public class PanelReservas extends JPanel implements PanelActualizable {

    // ===================== lo que el panel necesita de la BD =====================

    /** Elemento de un combo: id de la BD + texto que se ve. */
    public static class Item {
        public final int id;
        public final String nombre;
        public Item(int id, String nombre) { this.id = id; this.nombre = nombre; }
        @Override public String toString() { return nombre; }
    }

    /** Una fila de la tabla reserva (con datos del evento ya unidos). */
    public static class Reserva {
        public int id;                 // reserva.id
        public String numero;          // reserva.numero_solicitud (SOL-2026-00001)
        public int eventoId;
        public String evento;          // evento.nombre
        public String inicio, fin;     // con margen: fecha_inicio - margen_antes / fecha_fin + margen_despues
        public String estado;          // PENDIENTE, APROBADA, CANCELADA, FINALIZADA
        public Reserva(int id, String numero, int eventoId, String evento,
                       String inicio, String fin, String estado) {
            this.id = id; this.numero = numero; this.eventoId = eventoId;
            this.evento = evento; this.inicio = inicio; this.fin = fin; this.estado = estado;
        }
    }

    public interface Datos {
        /** evento con estado PENDIENTE o CONFIRMADO. */
        List<Item> eventos();
        /** categoria_equipo con activo = 1. */
        List<Item> categorias();
        default boolean puedeEscribir() { return false; }
        /** {inicio con margen, fin con margen} del evento. */
        String[] rangoEvento(int eventoId);
        List<Reserva> reservas();
        /** reserva_detalle: categoriaId -> cantidad. */
        Map<Integer, Integer> detalle(int reservaId);
        /** Completa la reserva automática vacía, o crea una pendiente si el evento no tiene una activa. */
        void crear(int eventoId, Map<Integer, Integer> detalle) throws Exception;
        /** Solo si esta PENDIENTE. */
        void modificar(int reservaId, int eventoId, Map<Integer, Integer> detalle) throws Exception;
        /** EXEC sp_aprobar_reserva. El mensaje de la excepcion se muestra al usuario. */
        void aprobar(int reservaId) throws Exception;
        /** UPDATE reserva SET estado = 'CANCELADA'. La BD libera las unidades. */
        void cancelar(int reservaId) throws Exception;
    }


    private final Datos datos;
    private List<Reserva> reservas = new ArrayList<>();
    private final Map<Integer,String> nombreCategoria = new HashMap<>();
    private final Map<Integer,Integer> detalleActual = new LinkedHashMap<>();
    private final DefaultTableModel modeloDetalle;
    private final DefaultTableModel modeloReservas;
    private boolean cargando;

    public PanelReservas() { this(new DatosSinConexion()); }
    public PanelReservas(Datos datos) {
        this.datos=java.util.Objects.requireNonNull(datos);
        initComponents();
        modeloDetalle=(DefaultTableModel)tblDetalle.getModel();
        modeloReservas=(DefaultTableModel)tblReservas.getModel();
        FechasUI.configurar(dtInicio);FechasUI.configurar(dtFin);
        tblDetalle.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblReservas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblReservas.getSelectionModel().addListSelectionListener(e -> {if(!e.getValueIsAdjusting() && !cargando)cargarReservaSeleccionada();});
        for(JButton boton:new JButton[]{btnGuardar,btnAprobar,btnCancelar,btnAgregar,btnQuitar})boton.setEnabled(datos.puedeEscribir());
        recargar();
    }
    @Override public void refrescar() { recargar(); }

    private void recargar() {
        List<Item> eventos=datos.eventos(),equipos=datos.categorias();
        List<Reserva> actuales=datos.reservas();
        cargando=true;
        try {
            cmbEvento.removeAllItems();cmbEvento.addItem(new Item(0,"Seleccione..."));
            for(Item evento:eventos)cmbEvento.addItem(evento);
            cmbEquipo.removeAllItems();nombreCategoria.clear();
            for(Item equipo:equipos){cmbEquipo.addItem(equipo);nombreCategoria.put(equipo.id,equipo.nombre);}
            modeloReservas.setRowCount(0);reservas=actuales;
            for(Reserva r:reservas)modeloReservas.addRow(new Object[]{r.numero,r.evento,r.inicio,r.fin,bonito(r.estado)});
        } finally {cargando=false;}
        limpiar();
    }

    private void mostrarRangoDelEvento() {
        Item ev = (Item) cmbEvento.getSelectedItem();
        if (ev == null || ev.id == 0) {
            dtInicio.setDate(null);
            dtFin.setDate(null);
            return;
        }
        String[] rango = datos.rangoEvento(ev.id);
        dtInicio.setDate(FechasUI.desdeSql(rango[0]));
        dtFin.setDate(FechasUI.desdeSql(rango[1]));
    }

    private void cargarReservaSeleccionada() {
        int fila = tblReservas.getSelectedRow();
        btnGuardar.setEnabled(datos.puedeEscribir() && fila < 0);
        btnModificar.setEnabled(false);
        if (fila < 0 || fila >= reservas.size()) return;
        Reserva r = reservas.get(fila);
        btnModificar.setEnabled(datos.puedeEscribir() && "PENDIENTE".equals(r.estado));
        seleccionarEvento(r.eventoId);
        cmbEvento.setEnabled(false);
        dtInicio.setDate(FechasUI.desdeSql(r.inicio));dtFin.setDate(FechasUI.desdeSql(r.fin));
        detalleActual.clear();
        detalleActual.putAll(datos.detalle(r.id));
        refrescarDetalle();
        txtEstado.setText(bonito(r.estado));
    }

    private void seleccionarEvento(int eventoId) {
        for (int i = 0; i < cmbEvento.getItemCount(); i++) {
            if (cmbEvento.getItemAt(i).id == eventoId) {
                cmbEvento.setSelectedIndex(i);
                return;
            }
        }
        cmbEvento.setSelectedIndex(0);
    }

    private void refrescarDetalle() {
        modeloDetalle.setRowCount(0);
        for (Map.Entry<Integer, Integer> e : detalleActual.entrySet()) {
            modeloDetalle.addRow(new Object[]{nombreCategoria.get(e.getKey()), e.getValue()});
        }
    }

    private static String bonito(String estado) {
        return estado.substring(0, 1) + estado.substring(1).toLowerCase();
    }

    // ============================== acciones ==============================

    private void agregarEquipo() {
        Item cat = (Item) cmbEquipo.getSelectedItem();
        if (cat == null) return;
        int cant = (Integer) spnCantidad.getValue();
        // reserva_detalle es UNIQUE por (reserva, categoria): si ya esta, se suma.
        detalleActual.merge(cat.id, cant, Integer::sum);
        refrescarDetalle();
    }

    private void quitarEquipo() {
        int fila = tblDetalle.getSelectedRow();
        if (fila < 0) { aviso("Seleccione una equipo de la lista."); return; }
        Integer clave = new ArrayList<>(detalleActual.keySet()).get(fila);
        detalleActual.remove(clave);
        refrescarDetalle();
    }

    private Reserva reservaSeleccionada() {
        int fila = tblReservas.getSelectedRow();
        if (fila < 0 || fila >= reservas.size()) {
            aviso("Seleccione una reserva de la tabla.");
            return null;
        }
        return reservas.get(fila);
    }

    private Item eventoElegido() {
        Item ev = (Item) cmbEvento.getSelectedItem();
        if (ev == null || ev.id == 0) { aviso("Seleccione un evento."); return null; }
        return ev;
    }

    private boolean hayDetalle() {
        if (detalleActual.isEmpty()) { aviso("Agregue al menos una equipo."); return false; }
        return true;
    }

    private void guardar() {
        Item ev = eventoElegido();
        if (ev == null || !hayDetalle()) return;
        try {
            datos.crear(ev.id, new LinkedHashMap<>(detalleActual));
            limpiar();
            recargar();
        } catch (Exception ex) {
            aviso(ex.getMessage());
        }
    }

    private void modificar() {
        Reserva r = reservaSeleccionada();
        if (r == null) return;
        if (!"PENDIENTE".equals(r.estado)) { aviso("Solo se pueden modificar reservas Pendientes."); return; }
        Item ev = eventoElegido();
        if (ev == null || !hayDetalle()) return;
        try {
            datos.modificar(r.id, ev.id, new LinkedHashMap<>(detalleActual));
            recargar();
        } catch (Exception ex) {
            aviso(ex.getMessage());
        }
    }

    private void aprobar() {
        Reserva r = reservaSeleccionada();
        if (r == null) return;
        if (!"PENDIENTE".equals(r.estado)) { aviso("Solo se pueden aprobar reservas Pendientes."); return; }
        try {
            datos.aprobar(r.id);
            recargar();
            JOptionPane.showMessageDialog(this, "Reserva " + r.numero + " aprobada.",
                "Reservas", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            // Ej.: "No hay unidades suficientes para la equipo ..." (error 51027 de la BD)
            aviso(ex.getMessage());
        }
    }

    private void cancelar() {
        Reserva r = reservaSeleccionada();
        if (r == null) return;
        if (!"PENDIENTE".equals(r.estado) && !"APROBADA".equals(r.estado)) {
            aviso("Esa reserva ya esta " + bonito(r.estado) + ".");
            return;
        }
        int resp = JOptionPane.showConfirmDialog(this,
            "Se cancelara " + r.numero + " y se liberaran sus unidades. Continuar?",
            "Cancelar reserva", JOptionPane.YES_NO_OPTION);
        if (resp != JOptionPane.YES_OPTION) return;
        try {
            datos.cancelar(r.id);
            recargar();
        } catch (Exception ex) {
            aviso(ex.getMessage());
        }
    }

    private void limpiar() {
        tblReservas.clearSelection();
        btnGuardar.setEnabled(datos.puedeEscribir());
        btnModificar.setEnabled(false);
        cmbEvento.setEnabled(datos.puedeEscribir());
        cmbEvento.setSelectedIndex(0);
        detalleActual.clear();
        refrescarDetalle();
        spnCantidad.setValue(1);
        txtEstado.setText("");
    }

    private void aviso(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Reservas", JOptionPane.WARNING_MESSAGE);
    }

    /** No genera registros ni simula escrituras mientras no exista un servicio configurado. */
    private static final class DatosSinConexion implements Datos {
        @Override public List<Item> eventos() { return List.of(); }
        @Override public List<Item> categorias() { return List.of(); }
        @Override public String[] rangoEvento(int eventoId) { return new String[]{"", ""}; }
        @Override public List<Reserva> reservas() { return List.of(); }
        @Override public Map<Integer, Integer> detalle(int reservaId) { return Map.of(); }
        @Override public void crear(int eventoId, Map<Integer, Integer> detalle) {
            throw new IllegalStateException("El servicio de reservas no está disponible.");
        }
        @Override public void modificar(int reservaId, int eventoId, Map<Integer, Integer> detalle) {
            throw new IllegalStateException("El servicio de reservas no está disponible.");
        }
        @Override public void aprobar(int reservaId) {
            throw new IllegalStateException("El servicio de reservas no está disponible.");
        }
        @Override public void cancelar(int reservaId) {
            throw new IllegalStateException("El servicio de reservas no está disponible.");
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        lblEvento = new javax.swing.JLabel();
        cmbEvento = new javax.swing.JComboBox<>();
        lblInicio = new javax.swing.JLabel();
        dtInicio = new com.toedter.calendar.JDateChooser();
        lblFin = new javax.swing.JLabel();
        dtFin = new com.toedter.calendar.JDateChooser();
        lblEstado = new javax.swing.JLabel();
        txtEstado = new javax.swing.JTextField();
        lblEquipo = new javax.swing.JLabel();
        cmbEquipo = new javax.swing.JComboBox<>();
        lblCantidad = new javax.swing.JLabel();
        spnCantidad = new javax.swing.JSpinner();
        btnAgregar = new javax.swing.JButton();
        btnQuitar = new javax.swing.JButton();
        tblDetalle = new javax.swing.JTable();
        spDetalle = new javax.swing.JScrollPane();
        btnGuardar = new javax.swing.JButton();
        btnModificar = new javax.swing.JButton();
        btnAprobar = new javax.swing.JButton();
        btnCancelar = new javax.swing.JButton();
        btnLimpiar = new javax.swing.JButton();
        tblReservas = new javax.swing.JTable();
        spReservas = new javax.swing.JScrollPane();
        lblTitulo = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 247, 251));
        lblEvento.setText("Evento");
        lblEvento.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblEvento.setForeground(new java.awt.Color(31, 41, 55));
        cmbEvento.addActionListener(this::cmbEventoActionPerformed);
        lblInicio.setText("Inicio del evento (con margen)");
        lblInicio.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblInicio.setForeground(new java.awt.Color(31, 41, 55));
        dtInicio.setDateFormatString("dd/MM/yyyy HH:mm");
        dtInicio.setEnabled(false);
        lblFin.setText("Fin del evento (con margen)");
        lblFin.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblFin.setForeground(new java.awt.Color(31, 41, 55));
        dtFin.setDateFormatString("dd/MM/yyyy HH:mm");
        dtFin.setEnabled(false);
        lblEstado.setText("Estado");
        lblEstado.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblEstado.setForeground(new java.awt.Color(31, 41, 55));
        txtEstado.setEditable(false);
        lblEquipo.setText("Equipo");
        lblEquipo.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblEquipo.setForeground(new java.awt.Color(31, 41, 55));
        lblCantidad.setText("Cantidad");
        lblCantidad.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblCantidad.setForeground(new java.awt.Color(31, 41, 55));
        spnCantidad.setModel(new javax.swing.SpinnerNumberModel(1, 1, 100, 1));
        btnAgregar.setText("Agregar equipo");
        btnAgregar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnAgregar.setBackground(new java.awt.Color(29, 78, 216));
        btnAgregar.setForeground(new java.awt.Color(255, 255, 255));
        btnAgregar.addActionListener(this::btnAgregarActionPerformed);
        btnQuitar.setText("Quitar equipo");
        btnQuitar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnQuitar.setBackground(new java.awt.Color(29, 78, 216));
        btnQuitar.setForeground(new java.awt.Color(255, 255, 255));
        btnQuitar.addActionListener(this::btnQuitarActionPerformed);
        tblDetalle.setModel(new javax.swing.table.DefaultTableModel(new Object[0][0], new String[]{"Equipo", "Cantidad"}) {
            Class[] types = new Class[]{java.lang.String.class, java.lang.Integer.class};
            boolean[] canEdit = new boolean[]{false, false};
            @Override public Class getColumnClass(int columnIndex) { return types[columnIndex]; }
            @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return canEdit[columnIndex]; }
        });
        tblDetalle.setRowHeight(24);
        spDetalle.setViewportView(tblDetalle);
        btnGuardar.setText("Guardar");
        btnGuardar.setToolTipText("Completa la reserva creada automáticamente para el evento.");
        btnGuardar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnGuardar.setBackground(new java.awt.Color(29, 78, 216));
        btnGuardar.setForeground(new java.awt.Color(255, 255, 255));
        btnGuardar.addActionListener(this::btnGuardarActionPerformed);
        btnModificar.setText("Modificar");
        btnModificar.setEnabled(false);
        btnModificar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnModificar.setBackground(new java.awt.Color(29, 78, 216));
        btnModificar.setForeground(new java.awt.Color(255, 255, 255));
        btnModificar.addActionListener(this::btnModificarActionPerformed);
        btnAprobar.setText("Aprobar");
        btnAprobar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnAprobar.setBackground(new java.awt.Color(29, 78, 216));
        btnAprobar.setForeground(new java.awt.Color(255, 255, 255));
        btnAprobar.addActionListener(this::btnAprobarActionPerformed);
        btnCancelar.setText("Cancelar reserva");
        btnCancelar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnCancelar.setBackground(new java.awt.Color(29, 78, 216));
        btnCancelar.setForeground(new java.awt.Color(255, 255, 255));
        btnCancelar.addActionListener(this::btnCancelarActionPerformed);
        btnLimpiar.setText("Limpiar");
        btnLimpiar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnLimpiar.setBackground(new java.awt.Color(29, 78, 216));
        btnLimpiar.setForeground(new java.awt.Color(255, 255, 255));
        btnLimpiar.addActionListener(this::btnLimpiarActionPerformed);
        tblReservas.setModel(new javax.swing.table.DefaultTableModel(new Object[0][0], new String[]{"N.º solicitud", "Evento", "Inicio", "Fin", "Estado"}) {
            Class[] types = new Class[]{java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class};
            boolean[] canEdit = new boolean[]{false, false, false, false, false};
            @Override public Class getColumnClass(int columnIndex) { return types[columnIndex]; }
            @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return canEdit[columnIndex]; }
        });
        tblReservas.setRowHeight(24);
        spReservas.setViewportView(tblReservas);
        lblTitulo.setText("Reservas de equipos");
        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24));
        lblTitulo.setForeground(new java.awt.Color(31, 41, 55));
        lblTitulo.setHorizontalAlignment(0);
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTitulo, 0, 910, 32767)
            .addGroup(layout.createSequentialGroup().addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblEvento, 0, 200, 32767)
            .addComponent(cmbEvento, 0, 200, 32767)
            .addComponent(lblInicio, 0, 200, 32767)
            .addComponent(dtInicio, 0, 200, 32767)
            .addComponent(lblFin, 0, 200, 32767)
            .addComponent(dtFin, 0, 200, 32767)
            .addComponent(lblEstado, 0, 200, 32767)
            .addComponent(txtEstado, 0, 200, 32767))
            .addGap(22, 22, 22)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblEquipo, 0, 200, 32767)
            .addComponent(cmbEquipo, 0, 200, 32767)
            .addComponent(lblCantidad, 0, 200, 32767)
            .addComponent(spnCantidad, 0, 200, 32767)
            .addGroup(layout.createSequentialGroup().addComponent(btnAgregar, 0, 130, 32767)
            .addGap(10, 10, 10)
            .addComponent(btnQuitar, 0, 130, 32767))
            .addComponent(spDetalle, 0, 290, 32767))
            .addGap(22, 22, 22)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnGuardar, -2, 150, -2)
            .addComponent(btnModificar, -2, 150, -2)
            .addComponent(btnAprobar, -2, 150, -2)
            .addComponent(btnCancelar, -2, 150, -2)
            .addComponent(btnLimpiar, -2, 150, -2)))
            .addComponent(spReservas, 0, 910, 32767))
            .addGap(20, 20, 20)));
        layout.setVerticalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addComponent(lblTitulo, -2, -1, -2)
            .addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addComponent(lblEvento, -2, -1, -2)
            .addGap(5, 5, 5)
            .addComponent(cmbEvento, -2, 30, -2)
            .addGap(12, 12, 12)
            .addComponent(lblInicio, -2, -1, -2)
            .addGap(5, 5, 5)
            .addComponent(dtInicio, -2, 30, -2)
            .addGap(12, 12, 12)
            .addComponent(lblFin, -2, -1, -2)
            .addGap(5, 5, 5)
            .addComponent(dtFin, -2, 30, -2)
            .addGap(12, 12, 12)
            .addComponent(lblEstado, -2, -1, -2)
            .addGap(5, 5, 5)
            .addComponent(txtEstado, -2, 30, -2))
            .addGroup(layout.createSequentialGroup().addComponent(lblEquipo, -2, -1, -2)
            .addGap(5, 5, 5)
            .addComponent(cmbEquipo, -2, 30, -2)
            .addGap(12, 12, 12)
            .addComponent(lblCantidad, -2, -1, -2)
            .addGap(5, 5, 5)
            .addComponent(spnCantidad, -2, 30, -2)
            .addGap(12, 12, 12)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE).addComponent(btnAgregar, -2, 32, -2)
            .addComponent(btnQuitar, -2, 32, -2))
            .addGap(10, 10, 10)
            .addComponent(spDetalle, 70, 100, 32767))
            .addGroup(layout.createSequentialGroup().addComponent(btnGuardar, -2, 36, -2)
            .addGap(12, 12, 12)
            .addComponent(btnModificar, -2, 36, -2)
            .addGap(12, 12, 12)
            .addComponent(btnAprobar, -2, 36, -2)
            .addGap(12, 12, 12)
            .addComponent(btnCancelar, -2, 36, -2)
            .addGap(12, 12, 12)
            .addComponent(btnLimpiar, -2, 36, -2)))
            .addGap(20, 20, 20)
            .addComponent(spReservas, 120, 190, 32767)
            .addGap(20, 20, 20)));
    }// </editor-fold>//GEN-END:initComponents

    private void cmbEventoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbEventoActionPerformed
        if(!cargando)mostrarRangoDelEvento();
    }//GEN-LAST:event_cmbEventoActionPerformed

    private void btnAgregarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAgregarActionPerformed
        agregarEquipo();
    }//GEN-LAST:event_btnAgregarActionPerformed

    private void btnQuitarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnQuitarActionPerformed
        quitarEquipo();
    }//GEN-LAST:event_btnQuitarActionPerformed

    private void btnGuardarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGuardarActionPerformed
        guardar();
    }//GEN-LAST:event_btnGuardarActionPerformed

    private void btnModificarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnModificarActionPerformed
        modificar();
    }//GEN-LAST:event_btnModificarActionPerformed

    private void btnAprobarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAprobarActionPerformed
        aprobar();
    }//GEN-LAST:event_btnAprobarActionPerformed

    private void btnCancelarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelarActionPerformed
        cancelar();
    }//GEN-LAST:event_btnCancelarActionPerformed

    private void btnLimpiarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLimpiarActionPerformed
        limpiar();
    }//GEN-LAST:event_btnLimpiarActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel lblEvento;
    private javax.swing.JComboBox<com.mycompany.proyecto3p.vista.PanelReservas.Item> cmbEvento;
    private javax.swing.JLabel lblInicio;
    private com.toedter.calendar.JDateChooser dtInicio;
    private javax.swing.JLabel lblFin;
    private com.toedter.calendar.JDateChooser dtFin;
    private javax.swing.JLabel lblEstado;
    private javax.swing.JTextField txtEstado;
    private javax.swing.JLabel lblEquipo;
    private javax.swing.JComboBox<com.mycompany.proyecto3p.vista.PanelReservas.Item> cmbEquipo;
    private javax.swing.JLabel lblCantidad;
    private javax.swing.JSpinner spnCantidad;
    private javax.swing.JButton btnAgregar;
    private javax.swing.JButton btnQuitar;
    private javax.swing.JTable tblDetalle;
    private javax.swing.JScrollPane spDetalle;
    private javax.swing.JButton btnGuardar;
    private javax.swing.JButton btnModificar;
    private javax.swing.JButton btnAprobar;
    private javax.swing.JButton btnCancelar;
    private javax.swing.JButton btnLimpiar;
    private javax.swing.JTable tblReservas;
    private javax.swing.JScrollPane spReservas;
    private javax.swing.JLabel lblTitulo;
    // End of variables declaration//GEN-END:variables
}
