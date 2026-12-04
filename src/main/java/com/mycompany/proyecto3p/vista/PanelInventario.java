/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package com.mycompany.proyecto3p.vista;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.persistencia.GestionSql;
import com.mycompany.proyecto3p.persistencia.EquiposSql;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author Admin
 */
public class PanelInventario extends javax.swing.JPanel implements PanelActualizable {

    private final GestionSql datos;
    private final EquiposSql catalogo;
    private final boolean puedeEscribir;
    private List<GestionSql.Unidad> unidades = List.of();
    private Integer unidadId;

    /**
     * Creates new form PanelInventario
     */
    public PanelInventario() {
        this(null, null);
    }

    public PanelInventario(ServicioSql servicio, Usuario usuario) {
        datos = servicio == null ? null : new GestionSql(servicio, usuario);
        catalogo = servicio == null ? null : new EquiposSql(servicio,usuario);
        puedeEscribir = usuario != null && usuario.getRol().puedeEscribir();
        initComponents();
        txtcodigo.setEditable(false);
        txtcodigo.setToolTipText("SQL Server asigna el código al guardar.");
        cmbEquipo.setToolTipText("Seleccione un equipo registrado en el catálogo de Equipos.");
        tblinventario.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblinventario.getSelectionModel().addListSelectionListener(e -> {
            int fila = tblinventario.getSelectedRow();
            if (e.getValueIsAdjusting()) return;
            btnguardar.setEnabled(puedeEscribir && fila < 0);
            btnmodificar.setEnabled(false);
            if (fila < 0) {
                limpiarAsignaciones();
                cmbEquipo.setEnabled(puedeEscribir);cmbestado.removeItem("Reservado");cmbestado.setEnabled(puedeEscribir);
                for (var campo:new javax.swing.text.JTextComponent[]{txtmarca,txtmodelo,txtubicacion,txtdetalles}) campo.setEnabled(puedeEscribir);
                btnmodificar.setToolTipText(null);
                return;
            }
            GestionSql.Unidad unidad = unidades.get(tblinventario.convertRowIndexToModel(fila));
            cargarAsignaciones(unidad.id());
            boolean editable=puedeEscribir && !unidad.reservada();
            btnmodificar.setEnabled(editable);
            btnmodificar.setToolTipText(unidad.reservada() ? "Equipo reservado: cancele la reserva o registre la devolución para modificarlo." : null);
            for (var campo:new javax.swing.text.JTextComponent[]{txtmarca,txtmodelo,txtubicacion,txtdetalles}) campo.setEnabled(editable);
            cmbestado.setEnabled(editable);
            unidadId = unidad.id();
            txtcodigo.setText(unidad.codigo()); seleccionarEquipo(unidad.equipoId()); cmbEquipo.setEnabled(false);
            txtmarca.setText(unidad.marca()); txtmodelo.setText(unidad.modelo());
            txtubicacion.setText(unidad.ubicacion()); txtdetalles.setText(unidad.detalles());
            cmbestado.removeItem("Reservado");
            if (unidad.reservada() && "DISPONIBLE".equals(unidad.estado())) {
                cmbestado.addItem("Reservado");cmbestado.setSelectedItem("Reservado");
            } else cmbestado.setSelectedItem("NO_DISPONIBLE".equals(unidad.estado()) ? "No Disponible" : "Disponible");
        });
        limpiar();
        refrescar();
    }

    @Override public void refrescar() {
        if (datos == null) return;
        var elegido=(EquiposSql.Equipo)cmbEquipo.getSelectedItem();
        var equipos=catalogo.listarEquipos(false);
        cmbEquipo.removeAllItems();
        for(var equipo:equipos)if(equipo.activo() || (elegido!=null && equipo.id()==elegido.id()))cmbEquipo.addItem(equipo);
        if(elegido!=null)seleccionarEquipo(elegido.id());
        List<GestionSql.Unidad> actuales = datos.inventario();
        DefaultTableModel modelo = (DefaultTableModel) tblinventario.getModel();
        modelo.setRowCount(0);
        unidades = actuales;
        limpiarAsignaciones();
        for (var unidad : unidades) modelo.addRow(new Object[]{unidad.codigo(), unidad.categoria(), unidad.marca(), unidad.modelo(), unidad.estadoVisible(), unidad.ubicacion()});
    }

    private void guardar(boolean modificar) {
        if (datos == null) return;
        if (modificar && unidadId == null) { JOptionPane.showMessageDialog(this,"Seleccione una unidad de la tabla."); return; }
        try {
            EquiposSql.Equipo equipo=(EquiposSql.Equipo)cmbEquipo.getSelectedItem();
            if(equipo==null)throw new IllegalArgumentException("Registre y seleccione un equipo en el catálogo de Equipos.");
            datos.guardarUnidad(modificar ? unidadId : null, equipo.id(), txtmarca.getText(), txtmodelo.getText(),
                    "No Disponible".equals(cmbestado.getSelectedItem()) ? "NO_DISPONIBLE" : "DISPONIBLE", txtubicacion.getText(), txtdetalles.getText());
            limpiar(); refrescar();
        } catch (RuntimeException ex) { JOptionPane.showMessageDialog(this,ex.getMessage(),"Inventario",JOptionPane.WARNING_MESSAGE); }
    }

    private void limpiar() {
        unidadId = null; tblinventario.clearSelection();
        limpiarAsignaciones();
        btnguardar.setEnabled(puedeEscribir);
        btnmodificar.setEnabled(false);
        btnmodificar.setToolTipText(null);
        for (var campo : new javax.swing.text.JTextComponent[]{txtcodigo,txtmarca,txtmodelo,txtubicacion,txtdetalles}) campo.setText("");
        for (var campo : new javax.swing.text.JTextComponent[]{txtmarca,txtmodelo,txtubicacion,txtdetalles}) campo.setEnabled(puedeEscribir);
        cmbestado.removeItem("Reservado");cmbestado.setEnabled(puedeEscribir);
        cmbestado.setSelectedIndex(0);
        cmbEquipo.setEnabled(puedeEscribir);if(cmbEquipo.getItemCount()>0)cmbEquipo.setSelectedIndex(0);
    }

    private void seleccionarEquipo(int id) {
        for(int i=0;i<cmbEquipo.getItemCount();i++)if(cmbEquipo.getItemAt(i).id()==id){cmbEquipo.setSelectedIndex(i);return;}
        if(catalogo!=null)for(var equipo:catalogo.listarEquipos(false))if(equipo.id()==id){cmbEquipo.addItem(equipo);cmbEquipo.setSelectedItem(equipo);break;}
    }

    private void limpiarAsignaciones() {
        ((DefaultTableModel)tblAsignaciones.getModel()).setRowCount(0);
        lblAsignaciones.setText("Seleccione una unidad para ver sus eventos y técnicos.");
    }

    private void cargarAsignaciones(int id) {
        limpiarAsignaciones();
        if (datos == null) return;
        try {
            var asignaciones = datos.asignacionesUnidad(id);
            var formato = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            for (var asignacion : asignaciones) ((DefaultTableModel)tblAsignaciones.getModel()).addRow(new Object[]{asignacion.evento(),asignacion.solicitud(),asignacion.inicio().format(formato),asignacion.fin().format(formato),asignacion.tecnicos()==null?"Sin asignar":asignacion.tecnicos()});
            lblAsignaciones.setText(asignaciones.isEmpty()?"Esta unidad no tiene reservas activas.":"Eventos y técnicos responsables de la unidad seleccionada");
        } catch (RuntimeException ex) { JOptionPane.showMessageDialog(this,ex.getMessage(),"Inventario",JOptionPane.WARNING_MESSAGE); }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        lblAsignaciones = new javax.swing.JLabel();
        txtcodigo = new javax.swing.JTextField();
        cmbEquipo = new javax.swing.JComboBox<>();
        txtmarca = new javax.swing.JTextField();
        txtmodelo = new javax.swing.JTextField();
        txtubicacion = new javax.swing.JTextField();
        cmbestado = new javax.swing.JComboBox<>();
        txtdetalles = new javax.swing.JTextArea();
        spDetalles = new javax.swing.JScrollPane();
        btnguardar = new javax.swing.JButton();
        btnmodificar = new javax.swing.JButton();
        btnlimpiar = new javax.swing.JButton();
        tblinventario = new javax.swing.JTable();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblAsignaciones = new javax.swing.JTable();
        spAsignaciones = new javax.swing.JScrollPane();

        setBackground(new java.awt.Color(244, 247, 251));
        jLabel1.setText("Gestión de Inventario");
        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 24));
        jLabel1.setForeground(new java.awt.Color(31, 41, 55));
        jLabel1.setHorizontalAlignment(0);
        jLabel2.setText("Código");
        jLabel2.setFont(new java.awt.Font("Segoe UI", 1, 12));
        jLabel2.setForeground(new java.awt.Color(31, 41, 55));
        jLabel3.setText("Equipo");
        jLabel3.setFont(new java.awt.Font("Segoe UI", 1, 12));
        jLabel3.setForeground(new java.awt.Color(31, 41, 55));
        jLabel4.setText("Marca");
        jLabel4.setFont(new java.awt.Font("Segoe UI", 1, 12));
        jLabel4.setForeground(new java.awt.Color(31, 41, 55));
        jLabel5.setText("Modelo");
        jLabel5.setFont(new java.awt.Font("Segoe UI", 1, 12));
        jLabel5.setForeground(new java.awt.Color(31, 41, 55));
        jLabel6.setText("Estado");
        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 12));
        jLabel6.setForeground(new java.awt.Color(31, 41, 55));
        jLabel7.setText("Ubicación");
        jLabel7.setFont(new java.awt.Font("Segoe UI", 1, 12));
        jLabel7.setForeground(new java.awt.Color(31, 41, 55));
        jLabel8.setText("Detalles y accesorios");
        jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 12));
        jLabel8.setForeground(new java.awt.Color(31, 41, 55));
        lblAsignaciones.setText("Seleccione una unidad para ver sus eventos y técnicos.");
        lblAsignaciones.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblAsignaciones.setForeground(new java.awt.Color(31, 41, 55));
        txtcodigo.setEditable(false);
        cmbestado.setModel(new javax.swing.DefaultComboBoxModel<>(new String[]{"Disponible", "No Disponible"}));
        txtdetalles.setEditable(true);
        txtdetalles.setColumns(20);
        txtdetalles.setRows(4);
        txtdetalles.setLineWrap(true);
        txtdetalles.setWrapStyleWord(true);
        spDetalles.setViewportView(txtdetalles);
        btnguardar.setText("Guardar");
        btnguardar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnguardar.setBackground(new java.awt.Color(29, 78, 216));
        btnguardar.setForeground(new java.awt.Color(255, 255, 255));
        btnguardar.addActionListener(this::btnguardarActionPerformed);
        btnmodificar.setText("Modificar");
        btnmodificar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnmodificar.setBackground(new java.awt.Color(29, 78, 216));
        btnmodificar.setForeground(new java.awt.Color(255, 255, 255));
        btnmodificar.addActionListener(this::btnmodificarActionPerformed);
        btnlimpiar.setText("Limpiar");
        btnlimpiar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnlimpiar.setBackground(new java.awt.Color(29, 78, 216));
        btnlimpiar.setForeground(new java.awt.Color(255, 255, 255));
        btnlimpiar.addActionListener(this::btnlimpiarActionPerformed);
        tblinventario.setModel(new javax.swing.table.DefaultTableModel(new Object[0][0], new String[]{"Código", "Equipo", "Marca", "Modelo", "Estado", "Ubicación"}) {
            Class[] types = new Class[]{java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class};
            boolean[] canEdit = new boolean[]{false, false, false, false, false, false};
            @Override public Class getColumnClass(int columnIndex) { return types[columnIndex]; }
            @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return canEdit[columnIndex]; }
        });
        tblinventario.setRowHeight(24);
        jScrollPane1.setViewportView(tblinventario);
        tblAsignaciones.setModel(new javax.swing.table.DefaultTableModel(new Object[0][0], new String[]{"Evento", "N.º solicitud", "Inicio reserva", "Fin reserva", "Técnicos"}) {
            Class[] types = new Class[]{java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class};
            boolean[] canEdit = new boolean[]{false, false, false, false, false};
            @Override public Class getColumnClass(int columnIndex) { return types[columnIndex]; }
            @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return canEdit[columnIndex]; }
        });
        tblAsignaciones.setRowHeight(24);
        spAsignaciones.setViewportView(tblAsignaciones);
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(jLabel1, 0, 910, 32767)
            .addGroup(layout.createSequentialGroup().addComponent(jLabel2, 70, 220, 32767)
            .addGap(14, 14, 14)
            .addComponent(jLabel3, 70, 220, 32767)
            .addGap(14, 14, 14)
            .addComponent(jLabel4, 70, 220, 32767)
            .addGap(14, 14, 14)
            .addComponent(jLabel5, 70, 208, 32767))
            .addGroup(layout.createSequentialGroup().addComponent(txtcodigo, 70, 220, 32767)
            .addGap(14, 14, 14)
            .addComponent(cmbEquipo, 70, 220, 32767)
            .addGap(14, 14, 14)
            .addComponent(txtmarca, 70, 220, 32767)
            .addGap(14, 14, 14)
            .addComponent(txtmodelo, 70, 208, 32767))
            .addGroup(layout.createSequentialGroup().addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addComponent(jLabel6, 0, 200, 32767)
            .addGap(14, 14, 14)
            .addComponent(jLabel7, 0, 236, 32767))
            .addGroup(layout.createSequentialGroup().addComponent(cmbestado, 0, 200, 32767)
            .addGap(14, 14, 14)
            .addComponent(txtubicacion, 0, 236, 32767)))
            .addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(jLabel8, 0, 440, 32767)
            .addComponent(spDetalles, 0, 440, 32767)))
            .addGroup(layout.createSequentialGroup().addComponent(btnguardar, -2, 122, -2)
            .addGap(12, 12, 12)
            .addComponent(btnmodificar, -2, 122, -2)
            .addGap(12, 12, 12)
            .addComponent(btnlimpiar, -2, 122, -2))
            .addComponent(jScrollPane1, 0, 910, 32767)
            .addComponent(lblAsignaciones, 0, 910, 32767)
            .addComponent(spAsignaciones, 0, 910, 32767))
            .addGap(20, 20, 20)));
        layout.setVerticalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(16, 16, 16)
            .addComponent(jLabel1, -2, -1, -2)
            .addGap(14, 14, 14)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE).addComponent(jLabel2, -2, -1, -2)
            .addComponent(jLabel3, -2, -1, -2)
            .addComponent(jLabel4, -2, -1, -2)
            .addComponent(jLabel5, -2, -1, -2))
            .addGap(5, 5, 5)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(txtcodigo, 28, 28, 28)
            .addComponent(cmbEquipo, 28, 28, 28)
            .addComponent(txtmarca, 28, 28, 28)
            .addComponent(txtmodelo, 28, 28, 28))
            .addGap(12, 12, 12)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE).addComponent(jLabel6, -2, -1, -2)
            .addComponent(jLabel7, -2, -1, -2))
            .addGap(5, 5, 5)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(cmbestado, 28, 28, 28)
            .addComponent(txtubicacion, 28, 28, 28)))
            .addGroup(layout.createSequentialGroup().addComponent(jLabel8, -2, -1, -2)
            .addGap(5, 5, 5)
            .addComponent(spDetalles, 60, 80, 120)))
            .addGap(12, 12, 12)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE).addComponent(btnguardar, -2, 32, -2)
            .addComponent(btnmodificar, -2, 32, -2)
            .addComponent(btnlimpiar, -2, 32, -2))
            .addGap(12, 12, 12)
            .addComponent(jScrollPane1, 100, 150, 32767)
            .addGap(12, 12, 12)
            .addComponent(lblAsignaciones, -2, -1, -2)
            .addGap(6, 6, 6)
            .addComponent(spAsignaciones, 80, 110, 32767)
            .addGap(16, 16, 16)));
    }// </editor-fold>//GEN-END:initComponents

    private void btnguardarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnguardarActionPerformed
        guardar(false);
    }//GEN-LAST:event_btnguardarActionPerformed

    private void btnmodificarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnmodificarActionPerformed
        guardar(true);
    }//GEN-LAST:event_btnmodificarActionPerformed

    private void btnlimpiarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnlimpiarActionPerformed
        limpiar();
    }//GEN-LAST:event_btnlimpiarActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel lblAsignaciones;
    private javax.swing.JTextField txtcodigo;
    private javax.swing.JComboBox<com.mycompany.proyecto3p.persistencia.EquiposSql.Equipo> cmbEquipo;
    private javax.swing.JTextField txtmarca;
    private javax.swing.JTextField txtmodelo;
    private javax.swing.JTextField txtubicacion;
    private javax.swing.JComboBox<java.lang.String> cmbestado;
    private javax.swing.JTextArea txtdetalles;
    private javax.swing.JScrollPane spDetalles;
    private javax.swing.JButton btnguardar;
    private javax.swing.JButton btnmodificar;
    private javax.swing.JButton btnlimpiar;
    private javax.swing.JTable tblinventario;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tblAsignaciones;
    private javax.swing.JScrollPane spAsignaciones;
    // End of variables declaration//GEN-END:variables
}
