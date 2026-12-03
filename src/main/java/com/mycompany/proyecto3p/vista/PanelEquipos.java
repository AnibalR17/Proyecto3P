package com.mycompany.proyecto3p.vista;
import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.persistencia.EquiposSql;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class PanelEquipos extends JPanel implements PanelActualizable {
    private final EquiposSql datos;
    private final boolean puedeEscribir;
    private List<EquiposSql.Equipo> registros=List.of();
    private Integer seleccionado;
    public PanelEquipos(){this(null,null);}
    public PanelEquipos(ServicioSql servicio,Usuario usuario){
        datos=servicio==null?null:new EquiposSql(servicio,usuario);
        puedeEscribir=usuario!=null && usuario.getRol().puedeEscribir();
        initComponents();
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getSelectionModel().addListSelectionListener(e -> {if(!e.getValueIsAdjusting())seleccionar();});
        btnGuardar.setEnabled(puedeEscribir);
        refrescar();
    }
    @Override public void refrescar(){
        if(datos==null)return;
        var actuales=datos.listarEquipos(false);DefaultTableModel modelo=(DefaultTableModel)tabla.getModel();modelo.setRowCount(0);registros=actuales;
        for(var registro:registros)modelo.addRow(new Object[]{registro.nombre(),registro.prefijo(),registro.tipo(),registro.activo()});
    }
    private void seleccionar(){
        int fila=tabla.getSelectedRow();
        btnGuardar.setEnabled(puedeEscribir && fila<0);
        btnModificar.setEnabled(puedeEscribir && fila>=0);
        if(fila<0)return;var registro=registros.get(tabla.convertRowIndexToModel(fila));seleccionado=registro.id();
        txtNombre.setText(registro.nombre());txtPrefijo.setText(registro.prefijo());cmbTipo.setSelectedIndex("EQUIPO".equals(registro.tipo())?0:1);chkActivo.setSelected(registro.activo());
    }
    private void guardar(boolean modificar){
        if(datos==null)return;if(modificar && seleccionado==null){JOptionPane.showMessageDialog(this,"Seleccione un registro de la tabla.");return;}
        try{datos.guardar(modificar?seleccionado:null,txtNombre.getText(),txtPrefijo.getText(),cmbTipo.getSelectedIndex()==0?"EQUIPO":"MATERIAL_PUBLICITARIO",chkActivo.isSelected());limpiar();refrescar();}
        catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Equipos",JOptionPane.WARNING_MESSAGE);}
    }
    private void limpiar(){
        seleccionado=null;tabla.clearSelection();
        btnGuardar.setEnabled(puedeEscribir);btnModificar.setEnabled(false);
        txtNombre.setText("");txtPrefijo.setText("");cmbTipo.setSelectedIndex(0);chkActivo.setSelected(true);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        lblNombre = new javax.swing.JLabel();
        txtNombre = new javax.swing.JTextField();
        lblPrefijo = new javax.swing.JLabel();
        txtPrefijo = new javax.swing.JTextField();
        lblTipo = new javax.swing.JLabel();
        cmbTipo = new javax.swing.JComboBox<>();
        chkActivo = new javax.swing.JCheckBox();
        btnGuardar = new javax.swing.JButton();
        btnModificar = new javax.swing.JButton();
        btnLimpiar = new javax.swing.JButton();
        tabla = new javax.swing.JTable();
        spTabla = new javax.swing.JScrollPane();
        lblAyuda = new javax.swing.JLabel();
        lblTitulo = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 247, 251));
        lblNombre.setText("Equipo");
        lblNombre.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblNombre.setForeground(new java.awt.Color(31, 41, 55));
        lblPrefijo.setText("Prefijo del código");
        lblPrefijo.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblPrefijo.setForeground(new java.awt.Color(31, 41, 55));
        lblTipo.setText("Tipo");
        lblTipo.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblTipo.setForeground(new java.awt.Color(31, 41, 55));
        cmbTipo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[]{"Equipo", "Material publicitario"}));
        chkActivo.setText("Activo");
        chkActivo.setSelected(true);
        btnGuardar.setText("Guardar");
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
        btnLimpiar.setText("Limpiar");
        btnLimpiar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnLimpiar.setBackground(new java.awt.Color(29, 78, 216));
        btnLimpiar.setForeground(new java.awt.Color(255, 255, 255));
        btnLimpiar.addActionListener(this::btnLimpiarActionPerformed);
        tabla.setModel(new javax.swing.table.DefaultTableModel(new Object[0][0], new String[]{"Equipo", "Prefijo", "Tipo", "Activo"}) {
            Class[] types = new Class[]{java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.Boolean.class};
            boolean[] canEdit = new boolean[]{false, false, false, false};
            @Override public Class getColumnClass(int columnIndex) { return types[columnIndex]; }
            @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return canEdit[columnIndex]; }
        });
        tabla.setRowHeight(24);
        spTabla.setViewportView(tabla);
        lblAyuda.setText("Estos equipos estarán disponibles en los combos de Inventario, Reservas y Calendario.");
        lblAyuda.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblAyuda.setForeground(new java.awt.Color(31, 41, 55));
        lblTitulo.setText("Tipos de equipo");
        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24));
        lblTitulo.setForeground(new java.awt.Color(31, 41, 55));
        lblTitulo.setHorizontalAlignment(0);
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTitulo, 0, 910, 32767)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblNombre, 0, 200, 32767)
            .addComponent(txtNombre, 0, 300, 32767)
            .addComponent(lblPrefijo, 0, 200, 32767)
            .addComponent(txtPrefijo, 0, 300, 32767))
            .addGap(30, 30, 30)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTipo, 0, 200, 32767)
            .addComponent(cmbTipo, 0, 300, 32767)
            .addComponent(chkActivo, -2, -1, -2))
            .addGap(30, 30, 30)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnGuardar, -2, 140, -2)
            .addComponent(btnModificar, -2, 140, -2)
            .addComponent(btnLimpiar, -2, 140, -2)))
            .addComponent(lblAyuda, 0, 200, 32767))
            .addComponent(spTabla, 0, 910, 32767))
            .addGap(20, 20, 20)));
        layout.setVerticalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addComponent(lblTitulo, -2, -1, -2)
            .addGap(20, 20, 20)
            .addGroup(layout.createSequentialGroup().addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addComponent(lblNombre, -2, -1, -2)
            .addGap(6, 6, 6)
            .addComponent(txtNombre, -2, 30, -2)
            .addGap(16, 16, 16)
            .addComponent(lblPrefijo, -2, -1, -2)
            .addGap(6, 6, 6)
            .addComponent(txtPrefijo, -2, 30, -2))
            .addGroup(layout.createSequentialGroup().addComponent(lblTipo, -2, -1, -2)
            .addGap(6, 6, 6)
            .addComponent(cmbTipo, -2, 30, -2)
            .addGap(22, 22, 22)
            .addComponent(chkActivo, -2, 30, -2))
            .addGroup(layout.createSequentialGroup().addComponent(btnGuardar, -2, 36, -2)
            .addGap(12, 12, 12)
            .addComponent(btnModificar, -2, 36, -2)
            .addGap(12, 12, 12)
            .addComponent(btnLimpiar, -2, 36, -2)))
            .addGap(18, 18, 18)
            .addComponent(lblAyuda, -2, -1, -2))
            .addGap(20, 20, 20)
            .addComponent(spTabla, 120, 190, 32767)
            .addGap(20, 20, 20)));
    }// </editor-fold>//GEN-END:initComponents

    private void btnGuardarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGuardarActionPerformed
        guardar(false);
    }//GEN-LAST:event_btnGuardarActionPerformed

    private void btnModificarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnModificarActionPerformed
        guardar(true);
    }//GEN-LAST:event_btnModificarActionPerformed

    private void btnLimpiarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLimpiarActionPerformed
        limpiar();
    }//GEN-LAST:event_btnLimpiarActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel lblNombre;
    private javax.swing.JTextField txtNombre;
    private javax.swing.JLabel lblPrefijo;
    private javax.swing.JTextField txtPrefijo;
    private javax.swing.JLabel lblTipo;
    private javax.swing.JComboBox<java.lang.String> cmbTipo;
    private javax.swing.JCheckBox chkActivo;
    private javax.swing.JButton btnGuardar;
    private javax.swing.JButton btnModificar;
    private javax.swing.JButton btnLimpiar;
    private javax.swing.JTable tabla;
    private javax.swing.JScrollPane spTabla;
    private javax.swing.JLabel lblAyuda;
    private javax.swing.JLabel lblTitulo;
    // End of variables declaration//GEN-END:variables
}
