package com.mycompany.proyecto3p.vista;

import java.awt.Desktop;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

public class PanelReportes extends JPanel implements PanelActualizable {
    public static class Item {
        public final int id;public final String nombre;
        public Item(int id,String nombre){this.id=id;this.nombre=nombre;}
        @Override public String toString(){return (id==0?"":id+" - ")+nombre;}
    }
    public static class Informe {
        public final int id,eventoId,tecnicoId;
        public final String numero,evento,generadoEn,estado,rutaPdf,tokenQr,tecnico;
        public Informe(int id,String numero,String evento,String generadoEn,String estado,String rutaPdf,String tokenQr){this(id,numero,evento,generadoEn,estado,rutaPdf,tokenQr,0,0,"");}
        public Informe(int id,String numero,String evento,String generadoEn,String estado,String rutaPdf,String tokenQr,int eventoId,int tecnicoId,String tecnico){
            this.id=id;this.numero=numero;this.evento=evento;this.generadoEn=generadoEn;this.estado=estado;this.rutaPdf=rutaPdf;this.tokenQr=tokenQr;this.eventoId=eventoId;this.tecnicoId=tecnicoId;this.tecnico=tecnico;
        }
    }
    public interface Datos {
        List<Informe> informes();
        default List<Item> tecnicos(){return List.of();}
        default boolean puedeEscribir(){return false;}
        default void asignarTecnico(int informeId,int tecnicoId){throw new IllegalStateException("El servicio de reportes no está disponible.");}
    }
    private final Datos datos;
    private List<Informe> informes=List.of();
    private final DefaultTableModel modelo;
    private final TableRowSorter<DefaultTableModel> ordenador;
    public PanelReportes(){this(new DatosSinConexion());}
    public PanelReportes(Datos datos){
        this.datos=java.util.Objects.requireNonNull(datos);initComponents();
        modelo=(DefaultTableModel)tabla.getModel();ordenador=new TableRowSorter<>(modelo);tabla.setRowSorter(ordenador);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getSelectionModel().addListSelectionListener(e -> {if(!e.getValueIsAdjusting())seleccionarInforme();});
        txtBuscar.getDocument().addDocumentListener(new DocumentListener(){
            @Override public void insertUpdate(DocumentEvent e){aplicarFiltro();}
            @Override public void removeUpdate(DocumentEvent e){aplicarFiltro();}
            @Override public void changedUpdate(DocumentEvent e){aplicarFiltro();}
        });
        recargar();
    }
    @Override public void refrescar(){recargar();}
    private void recargar(){
        Informe seleccionado=informeSeleccionado();
        List<Informe> actuales=datos.informes();List<Item> tecnicos=datos.tecnicos();
        modelo.setRowCount(0);informes=actuales;
        cmbTecnico.removeAllItems();cmbTecnico.addItem(new Item(0,"Seleccione..."));for(Item tecnico:tecnicos)cmbTecnico.addItem(tecnico);
        for(Informe informe:informes)modelo.addRow(new Object[]{informe.numero,informe.evento,informe.tecnico==null?"Sin asignar":informe.tecnico,informe.generadoEn,informe.estado,informe.rutaPdf,informe.tokenQr});
        aplicarFiltro();
        if(seleccionado!=null)for(int i=0;i<informes.size();i++)if(informes.get(i).id==seleccionado.id){int fila=tabla.convertRowIndexToView(i);if(fila>=0)tabla.setRowSelectionInterval(fila,fila);break;}
        seleccionarInforme();
    }
    private void aplicarFiltro(){
        if(ordenador==null)return;
        List<RowFilter<DefaultTableModel,Integer>> filtros=new ArrayList<>();String texto=txtBuscar.getText().trim();
        if(!texto.isEmpty())filtros.add(RowFilter.regexFilter("(?iu)"+Pattern.quote(texto),0,1,2));
        String estado=(String)cmbEstado.getSelectedItem();if(estado!=null && !"Todos".equals(estado))filtros.add(RowFilter.regexFilter("(?i)^"+Pattern.quote(estado)+"$",4));
        ordenador.setRowFilter(filtros.isEmpty()?null:RowFilter.andFilter(filtros));
    }
    private Informe informeSeleccionado(){int fila=tabla.getSelectedRow();return fila<0?null:informes.get(tabla.convertRowIndexToModel(fila));}
    private void seleccionarInforme(){
        Informe informe=informeSeleccionado();if(cmbTecnico.getItemCount()>0)cmbTecnico.setSelectedIndex(0);
        if(informe!=null)for(int i=1;i<cmbTecnico.getItemCount();i++)if(cmbTecnico.getItemAt(i).id==informe.tecnicoId){cmbTecnico.setSelectedIndex(i);break;}
        btnAsignar.setEnabled(informe!=null && datos.puedeEscribir());
    }
    private void asignar(){
        Informe informe=informeSeleccionado();Item tecnico=(Item)cmbTecnico.getSelectedItem();
        if(informe==null){aviso("Seleccione un reporte.");return;}if(tecnico==null || tecnico.id==0){aviso("Seleccione un técnico activo.");return;}
        try{datos.asignarTecnico(informe.id,tecnico.id);recargar();}catch(RuntimeException ex){aviso(ex.getMessage());}
    }
    private void verPdf(){
        Informe informe=informeSeleccionado();if(informe==null){aviso("Seleccione un reporte.");return;}
        File archivo=new File(informe.rutaPdf);if(!archivo.isFile()){aviso("No se encontró el archivo PDF: "+informe.rutaPdf);return;}
        try{if(!Desktop.isDesktopSupported()){aviso("No se pueden abrir archivos desde este equipo.");return;}Desktop.getDesktop().open(archivo);}catch(Exception ex){aviso("No se pudo abrir el PDF: "+ex.getMessage());}
    }
    private void actualizar(){try{recargar();}catch(RuntimeException ex){aviso(ex.getMessage());}}
    private void aviso(String texto){JOptionPane.showMessageDialog(this,texto,"Reportes",JOptionPane.WARNING_MESSAGE);}
    private static class DatosSinConexion implements Datos {public List<Informe> informes(){return List.of();}}

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        lblBuscar = new javax.swing.JLabel();
        txtBuscar = new javax.swing.JTextField();
        lblEstado = new javax.swing.JLabel();
        cmbEstado = new javax.swing.JComboBox<>();
        btnVer = new javax.swing.JButton();
        btnActualizar = new javax.swing.JButton();
        lblTecnico = new javax.swing.JLabel();
        cmbTecnico = new javax.swing.JComboBox<>();
        btnAsignar = new javax.swing.JButton();
        lblAsignacion = new javax.swing.JLabel();
        tabla = new javax.swing.JTable();
        spReportes = new javax.swing.JScrollPane();
        lblTitulo = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 247, 251));
        lblBuscar.setText("Buscar");
        lblBuscar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblBuscar.setForeground(new java.awt.Color(31, 41, 55));
        lblEstado.setText("Estado");
        lblEstado.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblEstado.setForeground(new java.awt.Color(31, 41, 55));
        cmbEstado.setModel(new javax.swing.DefaultComboBoxModel<>(new String[]{"Todos", "Activo", "Anulado"}));
        cmbEstado.addActionListener(this::cmbEstadoActionPerformed);
        btnVer.setText("Ver PDF");
        btnVer.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnVer.setBackground(new java.awt.Color(29, 78, 216));
        btnVer.setForeground(new java.awt.Color(255, 255, 255));
        btnVer.addActionListener(this::btnVerActionPerformed);
        btnActualizar.setText("Actualizar");
        btnActualizar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnActualizar.setBackground(new java.awt.Color(29, 78, 216));
        btnActualizar.setForeground(new java.awt.Color(255, 255, 255));
        btnActualizar.addActionListener(this::btnActualizarActionPerformed);
        lblTecnico.setText("Agregar técnico al evento");
        lblTecnico.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblTecnico.setForeground(new java.awt.Color(31, 41, 55));
        btnAsignar.setText("Agregar técnico");
        btnAsignar.setFont(new java.awt.Font("Segoe UI", 1, 12));
        btnAsignar.setBackground(new java.awt.Color(29, 78, 216));
        btnAsignar.setForeground(new java.awt.Color(255, 255, 255));
        btnAsignar.addActionListener(this::btnAsignarActionPerformed);
        lblAsignacion.setText("Se conservan los técnicos actuales. Para quitarlos, abra Eventos.");
        lblAsignacion.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblAsignacion.setForeground(new java.awt.Color(31, 41, 55));
        tabla.setModel(new javax.swing.table.DefaultTableModel(new Object[0][0], new String[]{"N.º solicitud", "Evento", "Técnicos", "Generado", "Estado", "Archivo PDF", "Token QR"}) {
            Class[] types = new Class[]{java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class};
            boolean[] canEdit = new boolean[]{false, false, false, false, false, false, false};
            @Override public Class getColumnClass(int columnIndex) { return types[columnIndex]; }
            @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return canEdit[columnIndex]; }
        });
        tabla.setRowHeight(24);
        spReportes.setViewportView(tabla);
        lblTitulo.setText("Reportes generados");
        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24));
        lblTitulo.setForeground(new java.awt.Color(31, 41, 55));
        lblTitulo.setHorizontalAlignment(0);
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTitulo, 0, 910, 32767)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addComponent(lblBuscar, -2, -1, -2)
            .addGap(8, 8, 8)
            .addComponent(txtBuscar, 0, 250, 32767)
            .addGap(18, 18, 18)
            .addComponent(lblEstado, -2, -1, -2)
            .addGap(8, 8, 8)
            .addComponent(cmbEstado, -2, 120, -2)
            .addGap(18, 18, 18)
            .addComponent(btnVer, -2, 110, -2)
            .addGap(10, 10, 10)
            .addComponent(btnActualizar, -2, 110, -2))
            .addGroup(layout.createSequentialGroup().addComponent(lblTecnico, -2, -1, -2)
            .addGap(12, 12, 12)
            .addComponent(cmbTecnico, 0, 400, 32767)
            .addGap(18, 18, 18)
            .addComponent(btnAsignar, -2, 160, -2))
            .addComponent(lblAsignacion, 0, 200, 32767))
            .addComponent(spReportes, 0, 910, 32767))
            .addGap(20, 20, 20)));
        layout.setVerticalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(20, 20, 20)
            .addComponent(lblTitulo, -2, -1, -2)
            .addGap(20, 20, 20)
            .addGroup(layout.createSequentialGroup().addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE).addComponent(lblBuscar, -2, -1, -2)
            .addComponent(txtBuscar, -2, 30, -2)
            .addComponent(lblEstado, -2, -1, -2)
            .addComponent(cmbEstado, -2, 30, -2)
            .addComponent(btnVer, -2, 32, -2)
            .addComponent(btnActualizar, -2, 32, -2))
            .addGap(16, 16, 16)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE).addComponent(lblTecnico, -2, -1, -2)
            .addComponent(cmbTecnico, -2, 30, -2)
            .addComponent(btnAsignar, -2, 32, -2))
            .addGap(8, 8, 8)
            .addComponent(lblAsignacion, -2, -1, -2))
            .addGap(20, 20, 20)
            .addComponent(spReportes, 120, 190, 32767)
            .addGap(20, 20, 20)));
    }// </editor-fold>//GEN-END:initComponents

    private void cmbEstadoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbEstadoActionPerformed
        aplicarFiltro();
    }//GEN-LAST:event_cmbEstadoActionPerformed

    private void btnVerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnVerActionPerformed
        verPdf();
    }//GEN-LAST:event_btnVerActionPerformed

    private void btnActualizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnActualizarActionPerformed
        actualizar();
    }//GEN-LAST:event_btnActualizarActionPerformed

    private void btnAsignarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAsignarActionPerformed
        asignar();
    }//GEN-LAST:event_btnAsignarActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel lblBuscar;
    private javax.swing.JTextField txtBuscar;
    private javax.swing.JLabel lblEstado;
    private javax.swing.JComboBox<java.lang.String> cmbEstado;
    private javax.swing.JButton btnVer;
    private javax.swing.JButton btnActualizar;
    private javax.swing.JLabel lblTecnico;
    private javax.swing.JComboBox<com.mycompany.proyecto3p.vista.PanelReportes.Item> cmbTecnico;
    private javax.swing.JButton btnAsignar;
    private javax.swing.JLabel lblAsignacion;
    private javax.swing.JTable tabla;
    private javax.swing.JScrollPane spReportes;
    private javax.swing.JLabel lblTitulo;
    // End of variables declaration//GEN-END:variables
}
