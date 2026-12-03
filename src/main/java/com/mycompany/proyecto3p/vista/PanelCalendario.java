package com.mycompany.proyecto3p.vista;

import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Disponibilidad de equipos por fecha y tipo de equipo.
 * Recibe los datos mediante la interfaz Datos. El constructor vacío inicia sin registros;
 * para consultar y modificar información real se debe proporcionar su implementación.
 */
public class PanelCalendario extends JPanel implements PanelActualizable {

    // ===================== lo que el panel necesita de la BD =====================

    public static class Item {
        public final int id;
        public final String nombre;
        public Item(int id, String nombre) { this.id = id; this.nombre = nombre; }
        @Override public String toString() { return nombre; }
    }

    /** Estado de una unidad en un dia concreto. */
    public static class UnidadDia {
        public final String codigo, categoria;
        public final String estado;    // DISPONIBLE, RESERVADO o NO_DISPONIBLE
        public final String evento;    // evento que la tiene reservada, o null
        public UnidadDia(String codigo, String categoria, String estado, String evento) {
            this.codigo = codigo; this.categoria = categoria; this.estado = estado; this.evento = evento;
        }
    }

    public interface Datos {
        /** categoria_equipo con activo = 1. */
        List<Item> categorias();

        /**
         * Resumen por dia del mes: dia -> {libres, reservadas, noDisponibles}, contando unidades.
         * categoriaId 0 = todas. Una unidad esta "reservada" ese dia si tiene una fila activa de
         * reserva_unidad cuyo [bloqueo_inicio, bloqueo_fin) se traslapa con el dia; "no disponible"
         * si equipo_unidad.estado = 'NO_DISPONIBLE'; si no, "libre".
         */
        Map<LocalDate, int[]> resumenMes(YearMonth mes, int categoriaId);

        /** Lo mismo, pero unidad por unidad, para un dia. categoriaId 0 = todas. */
        List<UnidadDia> unidadesDelDia(LocalDate dia, int categoriaId);
    }


    private final Datos datos;
    private YearMonth mes;
    private LocalDate diaSeleccionado;
    private Map<LocalDate,int[]> resumen=Map.of();
    private final DefaultTableModel modeloDetalle;
    private boolean cargando;
    public PanelCalendario() { this(new DatosSinConexion()); }
    public PanelCalendario(Datos datos) {
        this.datos=java.util.Objects.requireNonNull(datos);initComponents();
        calendario.setLocale(FechasUI.ESPANOL);
        modeloDetalle=(DefaultTableModel)tblDetalle.getModel();
        tblDetalle.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        calendario.addPropertyChangeListener(e -> {
            if(!cargando && ("calendar".equals(e.getPropertyName()) || "date".equals(e.getPropertyName())))seleccionarFecha();
        });
        refrescar();
    }
    @Override public void refrescar() {
        List<Item> equipos=datos.categorias();
        Item anterior=(Item)cmbEquipo.getSelectedItem();
        cargando=true;
        try {
            cmbEquipo.removeAllItems();cmbEquipo.addItem(new Item(0,"Todos los equipos"));
            for(Item equipo:equipos){cmbEquipo.addItem(equipo);if(anterior!=null && equipo.id==anterior.id)cmbEquipo.setSelectedItem(equipo);}
        } finally {cargando=false;}
        mes=null;seleccionarFecha();
    }
    private int equipoElegido() {Item equipo=(Item)cmbEquipo.getSelectedItem();return equipo==null?0:equipo.id;}
    private void seleccionarFecha() {
        diaSeleccionado=FechasUI.fechaLocal(calendario.getDate());
        YearMonth nuevo=YearMonth.from(diaSeleccionado);
        if(!nuevo.equals(mes)){resumen=datos.resumenMes(nuevo,equipoElegido());mes=nuevo;}
        modeloDetalle.setRowCount(0);
        for(UnidadDia unidad:datos.unidadesDelDia(diaSeleccionado,equipoElegido())) {
            String estado="DISPONIBLE".equals(unidad.estado)?"Disponible":"RESERVADO".equals(unidad.estado)?"Reservado":"No disponible";
            modeloDetalle.addRow(new Object[]{unidad.codigo,unidad.categoria,estado,unidad.evento==null?"-":unidad.evento});
        }
        int[] total=resumen.getOrDefault(diaSeleccionado,new int[3]);
        lblDetalle.setText(diaSeleccionado.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))+": "+total[0]+" disponibles, "+total[1]+" reservados, "+total[2]+" no disponibles.");
        pintarDias();
        SwingUtilities.invokeLater(this::pintarDias);
    }
    private void pintarDias() {
        if(mes==null)return;
        for(Component componente:calendario.getDayChooser().getDayPanel().getComponents()) {
            if(componente instanceof JButton boton && boton.getText().matches("[0-9]{1,2}")) {
                int dia=Integer.parseInt(boton.getText());if(dia<1 || dia>mes.lengthOfMonth())continue;
                int[] r=resumen.getOrDefault(mes.atDay(dia),new int[3]);int total=r[0]+r[1]+r[2];
                Color color=total==0?new Color(225,225,225):r[0]==0?new Color(240,128,128):r[1]+r[2]==0?new Color(134,214,150):new Color(250,222,110);
                boton.setBackground(color);boton.setOpaque(true);boton.setContentAreaFilled(true);
                boton.setToolTipText(r[0]+" unidades disponibles de "+total);
            }
        }
    }
    private void actualizar() {try{refrescar();}catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Calendario",JOptionPane.WARNING_MESSAGE);}}
    /** Consultas vacías hasta que se proporcione una implementación de Datos. */
    private static final class DatosSinConexion implements Datos {
        @Override public List<Item> categorias() { return List.of(); }
        @Override public Map<LocalDate, int[]> resumenMes(YearMonth mes, int categoriaId) {
            return Map.of();
        }
        @Override public List<UnidadDia> unidadesDelDia(LocalDate dia, int categoriaId) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        lblEquipo = new javax.swing.JLabel();
        cmbEquipo = new javax.swing.JComboBox<>();
        btnHoy = new javax.swing.JButton();
        btnActualizar = new javax.swing.JButton();
        lblLeyenda = new javax.swing.JLabel();
        calendario = new com.toedter.calendar.JCalendar();
        lblDetalle = new javax.swing.JLabel();
        tblDetalle = new javax.swing.JTable();
        spDetalle = new javax.swing.JScrollPane();
        lblTitulo = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 247, 251));
        lblEquipo.setText("Equipo");
        lblEquipo.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblEquipo.setForeground(new java.awt.Color(31, 41, 55));
        cmbEquipo.addActionListener(this::cmbEquipoActionPerformed);
        btnHoy.setText("Hoy");
        btnHoy.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnHoy.setBackground(new java.awt.Color(29, 78, 216));
        btnHoy.setForeground(new java.awt.Color(255, 255, 255));
        btnHoy.addActionListener(this::btnHoyActionPerformed);
        btnActualizar.setText("Actualizar");
        btnActualizar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnActualizar.setBackground(new java.awt.Color(29, 78, 216));
        btnActualizar.setForeground(new java.awt.Color(255, 255, 255));
        btnActualizar.addActionListener(this::btnActualizarActionPerformed);
        lblLeyenda.setText("Verde: disponible   ·   Amarillo: disponibilidad parcial   ·   Rojo: sin unidades libres   ·   Gris: sin equipos");
        lblLeyenda.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblLeyenda.setForeground(new java.awt.Color(31, 41, 55));
        lblDetalle.setText("Seleccione una fecha para ver los equipos.");
        lblDetalle.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblDetalle.setForeground(new java.awt.Color(31, 41, 55));
        tblDetalle.setModel(new javax.swing.table.DefaultTableModel(new Object[0][0], new String[]{"Código", "Equipo", "Estado", "Evento"}) {
            Class[] types = new Class[]{java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class};
            boolean[] canEdit = new boolean[]{false, false, false, false};
            @Override public Class getColumnClass(int columnIndex) { return types[columnIndex]; }
            @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return canEdit[columnIndex]; }
        });
        tblDetalle.setRowHeight(24);
        spDetalle.setViewportView(tblDetalle);
        lblTitulo.setText("Disponibilidad de equipos");
        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24));
        lblTitulo.setForeground(new java.awt.Color(31, 41, 55));
        lblTitulo.setHorizontalAlignment(0);
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTitulo, 0, 910, 32767)
            .addGroup(layout.createSequentialGroup().addComponent(lblEquipo, -2, -1, -2)
            .addGap(10, 10, 10)
            .addComponent(cmbEquipo, 0, 400, 32767)
            .addGap(20, 20, 20)
            .addComponent(btnHoy, -2, 90, -2)
            .addGap(12, 12, 12)
            .addComponent(btnActualizar, -2, 120, -2))
            .addComponent(lblLeyenda, 0, 200, 32767)
            .addComponent(calendario, 0, 910, 32767)
            .addComponent(lblDetalle, 0, 200, 32767)
            .addComponent(spDetalle, 0, 910, 32767))
            .addGap(20, 20, 20)));
        layout.setVerticalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addComponent(lblTitulo, -2, -1, -2)
            .addGap(16, 16, 16)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE).addComponent(lblEquipo, -2, -1, -2)
            .addComponent(cmbEquipo, -2, 30, -2)
            .addComponent(btnHoy, -2, 32, -2)
            .addComponent(btnActualizar, -2, 32, -2))
            .addGap(12, 12, 12)
            .addComponent(lblLeyenda, -2, -1, -2)
            .addGap(12, 12, 12)
            .addComponent(calendario, 200, 270, 32767)
            .addGap(12, 12, 12)
            .addComponent(lblDetalle, -2, -1, -2)
            .addGap(6, 6, 6)
            .addComponent(spDetalle, 100, 150, 32767)
            .addGap(20, 20, 20)));
    }// </editor-fold>//GEN-END:initComponents

    private void cmbEquipoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbEquipoActionPerformed
        if(!cargando){mes=null;seleccionarFecha();}
    }//GEN-LAST:event_cmbEquipoActionPerformed

    private void btnHoyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHoyActionPerformed
        calendario.setDate(FechasUI.fecha(LocalDate.now()));
    }//GEN-LAST:event_btnHoyActionPerformed

    private void btnActualizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnActualizarActionPerformed
        actualizar();
    }//GEN-LAST:event_btnActualizarActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel lblEquipo;
    private javax.swing.JComboBox<com.mycompany.proyecto3p.vista.PanelCalendario.Item> cmbEquipo;
    private javax.swing.JButton btnHoy;
    private javax.swing.JButton btnActualizar;
    private javax.swing.JLabel lblLeyenda;
    private com.toedter.calendar.JCalendar calendario;
    private javax.swing.JLabel lblDetalle;
    private javax.swing.JTable tblDetalle;
    private javax.swing.JScrollPane spDetalle;
    private javax.swing.JLabel lblTitulo;
    // End of variables declaration//GEN-END:variables
}
