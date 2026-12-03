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
        tblinventario.setModel(new DefaultTableModel(new String[]{"Codigo", "Equipo", "Marca", "Modelo", "Estado", "Ubicacion"}, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        });
        txtcodigo.setEditable(false);
        txtcodigo.setToolTipText("SQL Server asigna el código al guardar.");
        cmbEquipo.setToolTipText("Seleccione un equipo registrado en el catálogo de Equipos.");
        btnguardar.addActionListener(e -> guardar(false));
        btnmodificar.addActionListener(e -> guardar(true));
        btnlimpiar.addActionListener(e -> limpiar());
        tblinventario.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblinventario.getSelectionModel().addListSelectionListener(e -> {
            int fila = tblinventario.getSelectedRow();
            if (e.getValueIsAdjusting()) return;
            btnguardar.setEnabled(puedeEscribir && fila < 0);
            btnmodificar.setEnabled(false);
            if (fila < 0) {
                cmbEquipo.setEnabled(puedeEscribir);cmbestado.removeItem("Reservado");cmbestado.setEnabled(puedeEscribir);
                for (var campo:new javax.swing.JTextField[]{txtmarca,txtmodelo,txtubicacion,txtdetalles}) campo.setEnabled(puedeEscribir);
                btnmodificar.setToolTipText(null);
                return;
            }
            GestionSql.Unidad unidad = unidades.get(tblinventario.convertRowIndexToModel(fila));
            boolean editable=puedeEscribir && !unidad.reservada();
            btnmodificar.setEnabled(editable);
            btnmodificar.setToolTipText(unidad.reservada() ? "Equipo reservado: cancele la reserva o registre la devolución para modificarlo." : null);
            for (var campo:new javax.swing.JTextField[]{txtmarca,txtmodelo,txtubicacion,txtdetalles}) campo.setEnabled(editable);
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
        btnguardar.setEnabled(puedeEscribir);
        btnmodificar.setEnabled(false);
        btnmodificar.setToolTipText(null);
        for (var campo : new javax.swing.JTextField[]{txtcodigo,txtmarca,txtmodelo,txtubicacion,txtdetalles}) campo.setText("");
        for (var campo : new javax.swing.JTextField[]{txtmarca,txtmodelo,txtubicacion,txtdetalles}) campo.setEnabled(puedeEscribir);
        cmbestado.removeItem("Reservado");cmbestado.setEnabled(puedeEscribir);
        cmbestado.setSelectedIndex(0);
        cmbEquipo.setEnabled(puedeEscribir);if(cmbEquipo.getItemCount()>0)cmbEquipo.setSelectedIndex(0);
    }

    private void seleccionarEquipo(int id) {
        for(int i=0;i<cmbEquipo.getItemCount();i++)if(cmbEquipo.getItemAt(i).id()==id){cmbEquipo.setSelectedIndex(i);return;}
        if(catalogo!=null)for(var equipo:catalogo.listarEquipos(false))if(equipo.id()==id){cmbEquipo.addItem(equipo);cmbEquipo.setSelectedItem(equipo);break;}
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        jPanel1 = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        txtcodigo = new javax.swing.JTextField();
        jLabel3 = new javax.swing.JLabel();
        cmbEquipo = new javax.swing.JComboBox<>();
        txtmarca = new javax.swing.JTextField();
        jLabel4 = new javax.swing.JLabel();
        txtmodelo = new javax.swing.JTextField();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        txtubicacion = new javax.swing.JTextField();
        jLabel8 = new javax.swing.JLabel();
        txtdetalles = new javax.swing.JTextField();
        cmbestado = new javax.swing.JComboBox<>();
        btnguardar = new javax.swing.JButton();
        btnlimpiar = new javax.swing.JButton();
        btnmodificar = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblinventario = new javax.swing.JTable();

        setForeground(new java.awt.Color(244, 247, 251));

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel1.setText("Gestion de Inventario");

        jPanel1.setBackground(new java.awt.Color(255, 255, 255));
        jPanel1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(184, 197, 214)));

        jLabel2.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(71, 85, 105));
        jLabel2.setText("Codigo");

        txtcodigo.setBackground(new java.awt.Color(232, 238, 245));
        txtcodigo.setForeground(new java.awt.Color(31, 41, 55));
        txtcodigo.setEnabled(false);

        jLabel3.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(71, 85, 105));
        jLabel3.setText("Equipo");

        cmbEquipo.setForeground(new java.awt.Color(31, 41, 55));

        txtmarca.setForeground(new java.awt.Color(31, 41, 55));

        jLabel4.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(71, 85, 105));
        jLabel4.setText("Marca");

        txtmodelo.setForeground(new java.awt.Color(31, 41, 55));

        jLabel5.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(71, 85, 105));
        jLabel5.setText("Modelo");

        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(71, 85, 105));
        jLabel6.setText("Estado");

        jLabel7.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(71, 85, 105));
        jLabel7.setText("Ubicacion");

        txtubicacion.setForeground(new java.awt.Color(31, 41, 55));

        jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(71, 85, 105));
        jLabel8.setText("Detalles");

        txtdetalles.setForeground(new java.awt.Color(31, 41, 55));

        cmbestado.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Disponible", "No Disponible" }));
        cmbestado.setToolTipText("Los equipos reservados se liberan al cancelar la reserva o registrar la devolución.");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(33, 33, 33)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel5)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(txtmodelo, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(txtcodigo, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel3)
                            .addComponent(jLabel4))
                        .addGap(18, 18, 18)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txtmarca, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(cmbEquipo, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addGap(62, 62, 62)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel7)
                    .addComponent(jLabel8)
                    .addComponent(jLabel6))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(txtdetalles)
                    .addComponent(txtubicacion)
                    .addComponent(cmbestado, 0, 170, Short.MAX_VALUE))
                .addContainerGap(41, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(36, 36, 36)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel6)
                            .addComponent(cmbestado, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel7)
                            .addComponent(txtubicacion, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txtdetalles, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel8))
                        .addGap(40, 40, 40))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel2)
                            .addComponent(txtcodigo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel3)
                            .addComponent(cmbEquipo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txtmarca, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel4))
                        .addGap(18, 18, 18)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txtmodelo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel5))))
                .addContainerGap(31, Short.MAX_VALUE))
        );

        btnguardar.setBackground(new java.awt.Color(29, 78, 216));
        btnguardar.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnguardar.setForeground(new java.awt.Color(255, 255, 255));
        btnguardar.setText("Guardar");

        btnlimpiar.setBackground(new java.awt.Color(29, 78, 216));
        btnlimpiar.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnlimpiar.setForeground(new java.awt.Color(255, 255, 255));
        btnlimpiar.setText("Limpiar");

        btnmodificar.setBackground(new java.awt.Color(29, 78, 216));
        btnmodificar.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnmodificar.setForeground(new java.awt.Color(255, 255, 255));
        btnmodificar.setText("Modificar");
        btnmodificar.setEnabled(false);

        tblinventario.setModel(new javax.swing.table.DefaultTableModel(
            new Object [0][0],
            new String [] {
                "Codigo", "Equipo", "Marca", "Modelo", "Estado", "Ubicacion"
            }
        ));
        jScrollPane1.setViewportView(tblinventario);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(144, 144, 144)
                        .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(236, 236, 236)
                        .addComponent(btnguardar, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(44, 44, 44)
                        .addComponent(btnmodificar, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(45, 45, 45)
                        .addComponent(btnlimpiar, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap(72, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addComponent(jLabel1)
                        .addGap(376, 376, 376))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 791, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(76, 76, 76))))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(44, 44, 44)
                .addComponent(jLabel1)
                .addGap(18, 18, 18)
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(27, 27, 27)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnguardar, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnmodificar, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnlimpiar, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(26, 26, 26)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 185, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(30, Short.MAX_VALUE))
        );
    }// </editor-fold>//GEN-END:initComponents


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnguardar;
    private javax.swing.JButton btnlimpiar;
    private javax.swing.JButton btnmodificar;
    private javax.swing.JComboBox<String> cmbestado;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tblinventario;
    private javax.swing.JTextField txtcodigo;
    private javax.swing.JTextField txtdetalles;
    private javax.swing.JTextField txtmarca;
    private javax.swing.JTextField txtmodelo;
    private javax.swing.JComboBox<com.mycompany.proyecto3p.persistencia.EquiposSql.Equipo> cmbEquipo;
    private javax.swing.JTextField txtubicacion;
    // End of variables declaration//GEN-END:variables
}
