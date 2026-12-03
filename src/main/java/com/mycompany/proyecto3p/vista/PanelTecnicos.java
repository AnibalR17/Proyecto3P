package com.mycompany.proyecto3p.vista;
import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.persistencia.TecnicosSql;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class PanelTecnicos extends JPanel implements PanelActualizable {
    private final TecnicosSql datos;
    private final boolean puedeEscribir;
    private List<TecnicosSql.Tecnico> registros=List.of();
    private Integer seleccionado;
    public PanelTecnicos(){this(null,null);}
    public PanelTecnicos(ServicioSql servicio,Usuario usuario){
        datos=servicio==null?null:new TecnicosSql(servicio,usuario);
        puedeEscribir=usuario!=null && usuario.getRol().puedeEscribir();
        initComponents();
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getSelectionModel().addListSelectionListener(e -> {if(!e.getValueIsAdjusting())seleccionar();});
        btnGuardar.setEnabled(puedeEscribir);
        refrescar();
    }
    @Override public void refrescar(){
        if(datos==null)return;
        var actuales=datos.listarTecnicos(false);DefaultTableModel modelo=(DefaultTableModel)tabla.getModel();modelo.setRowCount(0);registros=actuales;
        for(var registro:registros)modelo.addRow(new Object[]{registro.nombre(),registro.telefono(),registro.email(),registro.activo()});
    }
    private void seleccionar(){
        int fila=tabla.getSelectedRow();
        btnGuardar.setEnabled(puedeEscribir && fila<0);
        btnModificar.setEnabled(puedeEscribir && fila>=0);
        if(fila<0)return;var registro=registros.get(tabla.convertRowIndexToModel(fila));seleccionado=registro.id();
        txtNombre.setText(registro.nombre());txtTelefono.setText(registro.telefono());txtCorreo.setText(registro.email());chkActivo.setSelected(registro.activo());
    }
    private void guardar(boolean modificar){
        if(datos==null)return;if(modificar && seleccionado==null){JOptionPane.showMessageDialog(this,"Seleccione un registro de la tabla.");return;}
        try{datos.guardar(modificar?seleccionado:null,txtNombre.getText(),txtTelefono.getText(),txtCorreo.getText(),chkActivo.isSelected());limpiar();refrescar();}
        catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Técnicos",JOptionPane.WARNING_MESSAGE);}
    }
    private void limpiar(){
        seleccionado=null;tabla.clearSelection();
        btnGuardar.setEnabled(puedeEscribir);btnModificar.setEnabled(false);
        txtNombre.setText("");txtTelefono.setText("");txtCorreo.setText("");chkActivo.setSelected(true);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        lblNombre = new javax.swing.JLabel();
        txtNombre = new javax.swing.JTextField();
        lblTelefono = new javax.swing.JLabel();
        txtTelefono = new javax.swing.JTextField();
        lblCorreo = new javax.swing.JLabel();
        txtCorreo = new javax.swing.JTextField();
        chkActivo = new javax.swing.JCheckBox();
        btnGuardar = new javax.swing.JButton();
        btnModificar = new javax.swing.JButton();
        btnLimpiar = new javax.swing.JButton();
        tabla = new javax.swing.JTable();
        spTabla = new javax.swing.JScrollPane();
        lblAyuda = new javax.swing.JLabel();
        lblTitulo = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 247, 251));
        lblNombre.setText("Nombre del técnico");
        lblNombre.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblNombre.setForeground(new java.awt.Color(31, 41, 55));
        lblTelefono.setText("Teléfono");
        lblTelefono.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblTelefono.setForeground(new java.awt.Color(31, 41, 55));
        lblCorreo.setText("Correo");
        lblCorreo.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblCorreo.setForeground(new java.awt.Color(31, 41, 55));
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
        tabla.setModel(new javax.swing.table.DefaultTableModel(new Object[0][0], new String[]{"Nombre", "Teléfono", "Correo", "Activo"}) {
            Class[] types = new Class[]{java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.Boolean.class};
            boolean[] canEdit = new boolean[]{false, false, false, false};
            @Override public Class getColumnClass(int columnIndex) { return types[columnIndex]; }
            @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return canEdit[columnIndex]; }
        });
        tabla.setRowHeight(24);
        spTabla.setViewportView(tabla);
        lblAyuda.setText("Los técnicos activos estarán disponibles en Reportes y en Entradas y Salidas.");
        lblAyuda.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblAyuda.setForeground(new java.awt.Color(31, 41, 55));
        lblTitulo.setText("Gestión de técnicos");
        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24));
        lblTitulo.setForeground(new java.awt.Color(31, 41, 55));
        lblTitulo.setHorizontalAlignment(0);
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTitulo, 0, 910, 32767)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblNombre, 0, 200, 32767)
            .addComponent(txtNombre, 0, 300, 32767)
            .addComponent(lblTelefono, 0, 200, 32767)
            .addComponent(txtTelefono, 0, 300, 32767))
            .addGap(30, 30, 30)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblCorreo, 0, 200, 32767)
            .addComponent(txtCorreo, 0, 300, 32767)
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
            .addComponent(lblTelefono, -2, -1, -2)
            .addGap(6, 6, 6)
            .addComponent(txtTelefono, -2, 30, -2))
            .addGroup(layout.createSequentialGroup().addComponent(lblCorreo, -2, -1, -2)
            .addGap(6, 6, 6)
            .addComponent(txtCorreo, -2, 30, -2)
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
    private javax.swing.JLabel lblTelefono;
    private javax.swing.JTextField txtTelefono;
    private javax.swing.JLabel lblCorreo;
    private javax.swing.JTextField txtCorreo;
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
