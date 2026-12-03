/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package com.mycompany.proyecto3p.vista;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.persistencia.GestionSql;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import java.time.*;
import java.time.format.*;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author Admin
 */
public class PanelEventos extends javax.swing.JPanel implements PanelActualizable {

    private final GestionSql datos;
    private final boolean puedeEscribir;
    private List<GestionSql.Evento> eventos = List.of();
    private Integer eventoId;
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    /**
     * Creates new form PanelEventos
     */
    public PanelEventos() {
        this(null, null);
    }

    public PanelEventos(ServicioSql servicio, Usuario usuario) {
        datos = servicio == null ? null : new GestionSql(servicio, usuario);
        puedeEscribir = usuario != null && usuario.getRol().puedeEscribir();
        initComponents();
        tbleventos.setModel(new DefaultTableModel(new String[]{"Nombre","Fecha Inicio","Fecha Fin","Horario","Lugar","Estado"},0) {
            @Override public boolean isCellEditable(int fila,int columna) { return false; }
        });
        FechasUI.configurar(dtFechaInicio);FechasUI.configurar(dtFechaFin);
        FechasUI.configurarHora(spHoraInicio);FechasUI.configurarHora(spHoraFin);
        btnguardar.addActionListener(e -> guardar(false));
        btnmodificar.addActionListener(e -> guardar(true));
        btnlimpiar.addActionListener(e -> limpiar());
        tbleventos.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tbleventos.getSelectionModel().addListSelectionListener(e -> {
            int fila = tbleventos.getSelectedRow();
            if (e.getValueIsAdjusting()) return;
            btnguardar.setEnabled(puedeEscribir && fila < 0);
            btnmodificar.setEnabled(puedeEscribir && fila >= 0);
            if (fila < 0) return;
            var evento = eventos.get(tbleventos.convertRowIndexToModel(fila)); eventoId = evento.id();
            txtnombreevento.setText(evento.nombre()); dtFechaInicio.setDate(FechasUI.fecha(evento.inicio().toLocalDate()));
            dtFechaFin.setDate(FechasUI.fecha(evento.fin().toLocalDate())); FechasUI.ponerHora(spHoraInicio,evento.inicio().toLocalTime()); FechasUI.ponerHora(spHoraFin,evento.fin().toLocalTime());
            txtlugar.setText(evento.lugar()); txtresponsable.setText(evento.responsable()); txtsolicitante.setText(evento.solicitante());
            txtareasolicitante.setText(evento.area()); txtdescripcion.setText(evento.descripcion());
            String estado=evento.estado().substring(0,1)+evento.estado().substring(1).toLowerCase(java.util.Locale.ROOT); cbestado.setSelectedItem(estado);
        });
        btnguardar.setEnabled(puedeEscribir);
        refrescar();
    }

    @Override public void refrescar() {
        if (datos == null) return;
        var actuales = datos.eventos();
        DefaultTableModel modelo=(DefaultTableModel)tbleventos.getModel(); modelo.setRowCount(0); eventos=actuales;
        for (var evento:eventos) modelo.addRow(new Object[]{evento.nombre(),evento.inicio().toLocalDate(),evento.fin().toLocalDate(),evento.inicio().format(HORA)+" - "+evento.fin().format(HORA),evento.lugar(),evento.estado()});
    }

    private void guardar(boolean modificar) {
        if (datos == null) return;
        if (modificar && eventoId == null) { JOptionPane.showMessageDialog(this,"Seleccione un evento de la tabla."); return; }
        try {
            LocalDateTime inicio=FechasUI.combinar(dtFechaInicio,spHoraInicio);
            LocalDateTime fin=FechasUI.combinar(dtFechaFin,spHoraFin);
            var evento=new GestionSql.Evento(0,txtnombreevento.getText(),inicio,fin,txtlugar.getText(),txtresponsable.getText(),txtsolicitante.getText(),txtareasolicitante.getText(),txtdescripcion.getText(),cbestado.getSelectedItem().toString().toUpperCase(java.util.Locale.ROOT));
            datos.guardarEvento(modificar?eventoId:null,evento); limpiar(); refrescar();
        } catch (DateTimeException ex) { JOptionPane.showMessageDialog(this,"Seleccione fechas y horas válidas en los controles.","Eventos",JOptionPane.WARNING_MESSAGE); }
        catch (RuntimeException ex) { JOptionPane.showMessageDialog(this,ex.getMessage(),"Eventos",JOptionPane.WARNING_MESSAGE); }
    }

    private void limpiar() {
        eventoId=null; tbleventos.clearSelection();
        btnguardar.setEnabled(puedeEscribir);
        btnmodificar.setEnabled(false);
        for (var campo:new javax.swing.JTextField[]{txtnombreevento,txtlugar,txtresponsable,txtsolicitante,txtareasolicitante,txtdescripcion}) campo.setText("");
        cbestado.setSelectedIndex(0);
        dtFechaInicio.setDate(null);dtFechaFin.setDate(null);FechasUI.ponerHora(spHoraInicio,LocalTime.MIDNIGHT);FechasUI.ponerHora(spHoraFin,LocalTime.MIDNIGHT);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        spHoraFin = new javax.swing.JSpinner();
        spHoraFin.setModel(new javax.swing.SpinnerDateModel());
        spHoraFin.setEditor(new javax.swing.JSpinner.DateEditor(spHoraFin, "HH:mm"));
        jLabel4 = new javax.swing.JLabel();
        txtnombreevento = new javax.swing.JTextField();
        jLabel5 = new javax.swing.JLabel();
        dtFechaInicio = new com.toedter.calendar.JDateChooser();
        dtFechaInicio.setDateFormatString("dd/MM/yyyy");
        jLabel7 = new javax.swing.JLabel();
        spHoraInicio = new javax.swing.JSpinner();
        spHoraInicio.setModel(new javax.swing.SpinnerDateModel());
        spHoraInicio.setEditor(new javax.swing.JSpinner.DateEditor(spHoraInicio, "HH:mm"));
        jLabel8 = new javax.swing.JLabel();
        dtFechaFin = new com.toedter.calendar.JDateChooser();
        dtFechaFin.setDateFormatString("dd/MM/yyyy");
        jLabel6 = new javax.swing.JLabel();
        txtresponsable = new javax.swing.JTextField();
        jLabel9 = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        txtsolicitante = new javax.swing.JTextField();
        jLabel11 = new javax.swing.JLabel();
        txtdescripcion = new javax.swing.JTextField();
        jLabel12 = new javax.swing.JLabel();
        txtlugar = new javax.swing.JTextField();
        cbestado = new javax.swing.JComboBox<>();
        btnguardar = new javax.swing.JButton();
        btnmodificar = new javax.swing.JButton();
        btnlimpiar = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tbleventos = new javax.swing.JTable();
        jLabel13 = new javax.swing.JLabel();
        txtareasolicitante = new javax.swing.JTextField();

        setBackground(new java.awt.Color(244, 247, 251));

        jLabel2.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        jLabel2.setText("Gestion de Eventos");

        jLabel3.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(71, 85, 105));
        jLabel3.setText("Hora Inicio");

        spHoraFin.setForeground(new java.awt.Color(31, 41, 55));

        jLabel4.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(71, 85, 105));
        jLabel4.setText("Nombre del Evento");

        txtnombreevento.setForeground(new java.awt.Color(31, 41, 55));
        txtnombreevento.addActionListener(this::txtnombreeventoActionPerformed);

        jLabel5.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(71, 85, 105));
        jLabel5.setText("Fecha Inicio");

        dtFechaInicio.setForeground(new java.awt.Color(31, 41, 55));

        jLabel7.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(71, 85, 105));
        jLabel7.setText("Hora Fin");

        spHoraInicio.setForeground(new java.awt.Color(31, 41, 55));

        jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(71, 85, 105));
        jLabel8.setText("Fecha Fin");

        dtFechaFin.setForeground(new java.awt.Color(31, 41, 55));

        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(71, 85, 105));
        jLabel6.setText("Responsable");

        txtresponsable.setForeground(new java.awt.Color(31, 41, 55));

        jLabel9.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel9.setForeground(new java.awt.Color(71, 85, 105));
        jLabel9.setText("Descripcion");

        jLabel10.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel10.setForeground(new java.awt.Color(71, 85, 105));
        jLabel10.setText("Solicitante");

        txtsolicitante.setForeground(new java.awt.Color(31, 41, 55));

        jLabel11.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel11.setForeground(new java.awt.Color(71, 85, 105));
        jLabel11.setText("Estado");

        txtdescripcion.setForeground(new java.awt.Color(31, 41, 55));

        jLabel12.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel12.setForeground(new java.awt.Color(71, 85, 105));
        jLabel12.setText("Lugar");

        txtlugar.setForeground(new java.awt.Color(31, 41, 55));
        txtlugar.addActionListener(this::txtlugarActionPerformed);

        cbestado.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Pendiente", "Confirmado", "Finalizado", "Cancelado" }));
        cbestado.setToolTipText("Confirme el evento después de asignar sus equipos en Reservas.");

        btnguardar.setBackground(new java.awt.Color(29, 78, 216));
        btnguardar.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnguardar.setForeground(new java.awt.Color(255, 255, 255));
        btnguardar.setText("Guardar");
        btnguardar.setToolTipText("Crea el evento y su reserva pendiente.");

        btnmodificar.setBackground(new java.awt.Color(29, 78, 216));
        btnmodificar.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnmodificar.setForeground(new java.awt.Color(255, 255, 255));
        btnmodificar.setText("Modificar");
        btnmodificar.setEnabled(false);

        btnlimpiar.setBackground(new java.awt.Color(29, 78, 216));
        btnlimpiar.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnlimpiar.setForeground(new java.awt.Color(255, 255, 255));
        btnlimpiar.setText("Limpiar");

        tbleventos.setModel(new javax.swing.table.DefaultTableModel(
            new Object [0][0],
            new String [] {
                "Nombre", "Fecha Inicio", "Fecha Fin", "Horario", "Lugar", "Estado"
            }
        ));
        jScrollPane1.setViewportView(tbleventos);

        jLabel13.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel13.setForeground(new java.awt.Color(71, 85, 105));
        jLabel13.setText("Area Solicitante");

        txtareasolicitante.setForeground(new java.awt.Color(31, 41, 55));

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jLabel7)
                    .addComponent(jLabel3)
                    .addComponent(jLabel8)
                    .addComponent(jLabel4)
                    .addComponent(jLabel5)
                    .addComponent(dtFechaInicio)
                    .addComponent(dtFechaFin)
                    .addComponent(spHoraInicio)
                    .addComponent(spHoraFin)
                    .addComponent(txtnombreevento, javax.swing.GroupLayout.PREFERRED_SIZE, 190, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(65, 65, 65)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(txtdescripcion, javax.swing.GroupLayout.PREFERRED_SIZE, 190, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addComponent(jLabel9)
                        .addComponent(jLabel11)
                        .addComponent(jLabel10)
                        .addComponent(jLabel12)
                        .addComponent(jLabel6)
                        .addComponent(txtresponsable)
                        .addComponent(txtsolicitante)
                        .addComponent(txtlugar)
                        .addComponent(cbestado, 0, 190, Short.MAX_VALUE)
                        .addComponent(jLabel13)
                        .addComponent(txtareasolicitante)))
                .addGap(98, 98, 98)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnmodificar, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnguardar, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnlimpiar, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(135, 135, 135))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGap(0, 62, Short.MAX_VALUE)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 825, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(52, 52, 52))
            .addGroup(layout.createSequentialGroup()
                .addGap(360, 360, 360)
                .addComponent(jLabel2)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(23, 23, 23)
                .addComponent(jLabel2)
                .addGap(33, 33, 33)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel4)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtnombreevento, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel5)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(dtFechaInicio, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel6)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(txtresponsable, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                            .addComponent(btnguardar, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel10)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addGap(8, 8, 8)
                                        .addComponent(btnmodificar, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(41, 41, 41)
                                        .addComponent(btnlimpiar, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addGroup(layout.createSequentialGroup()
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(txtsolicitante, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLabel13)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(txtareasolicitante, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                        .addComponent(jLabel11)
                                        .addGap(38, 38, 38)
                                        .addComponent(jLabel9))))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel8)
                                .addGap(8, 8, 8)
                                .addComponent(dtFechaFin, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel3)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(spHoraInicio, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(8, 8, 8)
                                .addComponent(jLabel7)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(spHoraFin, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(cbestado, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel12)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtlugar, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(txtdescripcion, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 171, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(14, Short.MAX_VALUE))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void txtnombreeventoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtnombreeventoActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtnombreeventoActionPerformed

    private void txtlugarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtlugarActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtlugarActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnguardar;
    private javax.swing.JButton btnlimpiar;
    private javax.swing.JButton btnmodificar;
    private javax.swing.JComboBox<String> cbestado;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tbleventos;
    private javax.swing.JTextField txtareasolicitante;
    private javax.swing.JTextField txtdescripcion;
    private com.toedter.calendar.JDateChooser dtFechaFin;
    private com.toedter.calendar.JDateChooser dtFechaInicio;
    private javax.swing.JSpinner spHoraFin;
    private javax.swing.JSpinner spHoraInicio;
    private javax.swing.JTextField txtlugar;
    private javax.swing.JTextField txtnombreevento;
    private javax.swing.JTextField txtresponsable;
    private javax.swing.JTextField txtsolicitante;
    // End of variables declaration//GEN-END:variables
}
