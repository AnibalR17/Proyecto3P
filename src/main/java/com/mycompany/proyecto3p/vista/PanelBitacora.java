package com.mycompany.proyecto3p.vista;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.persistencia.BitacoraSql;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class PanelBitacora extends javax.swing.JPanel implements PanelActualizable {
    private final BitacoraSql datos;
    private List<BitacoraSql.Registro> registros = List.of();
    private final TableRowSorter<DefaultTableModel> ordenador;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public PanelBitacora() {
        this(null, null);
    }

    public PanelBitacora(ServicioSql servicio, Usuario usuario) {
        datos = servicio == null || usuario == null ? null : new BitacoraSql(servicio, usuario);
        initComponents();
        ordenador = new TableRowSorter<>((DefaultTableModel) tblbitacora.getModel());
        tblbitacora.setRowSorter(ordenador);
        tblbitacora.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblbitacora.getTableHeader().setReorderingAllowed(false);
        tblbitacora.getColumnModel().getColumn(0).setPreferredWidth(45);
        tblbitacora.getColumnModel().getColumn(1).setPreferredWidth(155);
        tblbitacora.getColumnModel().getColumn(2).setPreferredWidth(140);
        tblbitacora.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) mostrarDetalle();
        });
        txtbuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
        btnactualizar.setEnabled(datos != null);
        refrescar();
    }

    @Override public void refrescar() {
        if (datos == null) return;
        List<BitacoraSql.Registro> actuales = datos.registros();
        DefaultTableModel modelo = (DefaultTableModel) tblbitacora.getModel();
        modelo.setRowCount(0);
        registros = actuales;
        for (var registro : registros) {
            modelo.addRow(new Object[]{registro.id(), registro.fecha().format(FECHA), registro.usuario(),
                registro.accion(), registro.entidad(), registro.registro(), registro.origen(), registro.ip()});
        }
        filtrar();
        mostrarDetalle();
    }

    private void filtrar() {
        if (ordenador == null) return;
        List<RowFilter<DefaultTableModel, Integer>> filtros = new ArrayList<>();
        String texto = txtbuscar.getText().trim();
        if (!texto.isEmpty()) filtros.add(RowFilter.regexFilter("(?iu)" + Pattern.quote(texto)));
        String accion = (String) cmbaccion.getSelectedItem();
        if (accion != null && !"Todas".equals(accion)) filtros.add(RowFilter.regexFilter("^" + Pattern.quote(accion) + "$", 3));
        ordenador.setRowFilter(filtros.isEmpty() ? null : RowFilter.andFilter(filtros));
        lblestado.setText(tblbitacora.getRowCount() + " registros visibles de los últimos " + BitacoraSql.LIMITE + ".");
    }

    private void mostrarDetalle() {
        int fila = tblbitacora.getSelectedRow();
        BitacoraSql.Registro registro = fila < 0 ? null : registros.get(tblbitacora.convertRowIndexToModel(fila));
        txtantes.setText(registro == null || registro.antes() == null ? "" : registro.antes());
        txtdespues.setText(registro == null || registro.despues() == null ? "" : registro.despues());
        txtantes.setCaretPosition(0);
        txtdespues.setCaretPosition(0);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        lbltitulo = new javax.swing.JLabel();
        lblbuscar = new javax.swing.JLabel();
        txtbuscar = new javax.swing.JTextField();
        lblaccion = new javax.swing.JLabel();
        cmbaccion = new javax.swing.JComboBox<>();
        btnactualizar = new javax.swing.JButton();
        spbitacora = new javax.swing.JScrollPane();
        tblbitacora = new javax.swing.JTable();
        lblantes = new javax.swing.JLabel();
        lbldespues = new javax.swing.JLabel();
        spantes = new javax.swing.JScrollPane();
        txtantes = new javax.swing.JTextArea();
        spdespues = new javax.swing.JScrollPane();
        txtdespues = new javax.swing.JTextArea();
        lblestado = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 247, 251));
        lbltitulo.setFont(new java.awt.Font("Segoe UI", 1, 24));
        lbltitulo.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lbltitulo.setText("Bitácora del sistema");
        lblbuscar.setText("Buscar");
        lblaccion.setText("Acción");
        cmbaccion.setModel(new javax.swing.DefaultComboBoxModel<>(new String[]{"Todas", "INSERT", "UPDATE", "DELETE", "CONSULTA", "LOGIN", "RESPALDO"}));
        cmbaccion.addActionListener(this::cmbaccionActionPerformed);
        btnactualizar.setBackground(new java.awt.Color(29, 78, 216));
        btnactualizar.setForeground(java.awt.Color.WHITE);
        btnactualizar.setText("Actualizar");
        btnactualizar.addActionListener(this::btnactualizarActionPerformed);
        tblbitacora.setModel(new javax.swing.table.DefaultTableModel(
            new Object[0][0], new String[]{"ID", "Fecha y hora", "Usuario", "Acción", "Entidad", "Registro", "Origen", "IP"}) {
            Class[] types = new Class[]{java.lang.Long.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class};
            @Override public Class getColumnClass(int columna) { return types[columna]; }
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        });
        tblbitacora.setRowHeight(24);
        spbitacora.setViewportView(tblbitacora);
        lblantes.setText("Datos anteriores");
        lbldespues.setText("Datos nuevos");
        txtantes.setEditable(false);
        txtantes.setColumns(20);
        txtantes.setRows(4);
        spantes.setViewportView(txtantes);
        txtdespues.setEditable(false);
        txtdespues.setColumns(20);
        txtdespues.setRows(4);
        spdespues.setViewportView(txtdespues);
        lblestado.setText("Últimos 500 registros.");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup().addGap(20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lbltitulo, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup().addComponent(lblbuscar).addGap(8)
                        .addComponent(txtbuscar, javax.swing.GroupLayout.DEFAULT_SIZE, 360, Short.MAX_VALUE).addGap(20)
                        .addComponent(lblaccion).addGap(8)
                        .addComponent(cmbaccion, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(20)
                        .addComponent(btnactualizar, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(spbitacora, javax.swing.GroupLayout.DEFAULT_SIZE, 910, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblantes).addComponent(spantes, javax.swing.GroupLayout.DEFAULT_SIZE, 445, Short.MAX_VALUE))
                        .addGap(20)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lbldespues).addComponent(spdespues, javax.swing.GroupLayout.DEFAULT_SIZE, 445, Short.MAX_VALUE)))
                    .addComponent(lblestado))
                .addGap(20)));
        layout.setVerticalGroup(layout.createSequentialGroup().addGap(20)
            .addComponent(lbltitulo).addGap(20)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                .addComponent(lblbuscar).addComponent(txtbuscar, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(lblaccion).addComponent(cmbaccion, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnactualizar, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addGap(15).addComponent(spbitacora, 150, 300, Short.MAX_VALUE).addGap(15)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE).addComponent(lblantes).addComponent(lbldespues))
            .addGap(6)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(spantes, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(spdespues, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE))
            .addGap(10).addComponent(lblestado).addGap(20));
    }// </editor-fold>//GEN-END:initComponents

    private void btnactualizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnactualizarActionPerformed
        try { refrescar(); }
        catch (RuntimeException ex) {
            javax.swing.JOptionPane.showMessageDialog(this, ex.getMessage(), "Bitácora", javax.swing.JOptionPane.WARNING_MESSAGE);
        }
    }//GEN-LAST:event_btnactualizarActionPerformed

    private void cmbaccionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbaccionActionPerformed
        filtrar();
    }//GEN-LAST:event_cmbaccionActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnactualizar;
    private javax.swing.JComboBox<String> cmbaccion;
    private javax.swing.JLabel lblaccion;
    private javax.swing.JLabel lblantes;
    private javax.swing.JLabel lblbuscar;
    private javax.swing.JLabel lbldespues;
    private javax.swing.JLabel lblestado;
    private javax.swing.JLabel lbltitulo;
    private javax.swing.JScrollPane spantes;
    private javax.swing.JScrollPane spbitacora;
    private javax.swing.JScrollPane spdespues;
    private javax.swing.JTable tblbitacora;
    private javax.swing.JTextArea txtantes;
    private javax.swing.JTextField txtbuscar;
    private javax.swing.JTextArea txtdespues;
    // End of variables declaration//GEN-END:variables
}
