package com.mycompany.proyecto3p.vista;

import com.ara.audiovisual.modelo.Usuario;
import com.mycompany.proyecto3p.persistencia.GestionSql;
import com.mycompany.proyecto3p.persistencia.TecnicosSql;
import com.mycompany.proyecto3p.servicio.ServicioSql;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

public class PanelEventos extends javax.swing.JPanel implements PanelActualizable {
    private final GestionSql datos;
    private final TecnicosSql catalogoTecnicos;
    private final boolean puedeEscribir;
    private List<GestionSql.Evento> eventos = List.of();
    private final Map<Integer,TecnicosSql.Tecnico> tecnicosElegidos = new LinkedHashMap<>();
    private Integer eventoId;
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    public PanelEventos() { this(null, null); }

    public PanelEventos(ServicioSql servicio, Usuario usuario) {
        datos = servicio == null ? null : new GestionSql(servicio, usuario);
        catalogoTecnicos = servicio == null ? null : new TecnicosSql(servicio, usuario);
        puedeEscribir = usuario != null && usuario.getRol().puedeEscribir();
        initComponents();
        FechasUI.configurar(dtFechaInicio); FechasUI.configurar(dtFechaFin);
        FechasUI.configurarHora(spHoraInicio); FechasUI.configurarHora(spHoraFin);
        tbleventos.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblTecnicos.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tbleventos.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) seleccionarEvento();
        });
        tblTecnicos.getSelectionModel().addListSelectionListener(e -> actualizarPermisos());
        for (var campo : new javax.swing.text.JTextComponent[]{txtnombreevento,txtresponsable,txtsolicitante,txtareasolicitante,txtlugar,txtdescripcion})
            campo.setEditable(puedeEscribir);
        for (var control : new javax.swing.JComponent[]{dtFechaInicio,dtFechaFin,spHoraInicio,spHoraFin,spMargenAntes,spMargenDespues,cbestado})
            control.setEnabled(puedeEscribir);
        limpiar(); refrescar();
    }

    @Override public void refrescar() {
        if (datos == null) return;
        var actuales = datos.eventos();
        var tecnicos = catalogoTecnicos.listarTecnicos(true);
        ((DefaultTableModel)tbleventos.getModel()).setRowCount(0);
        eventos = actuales;
        for (var evento : eventos) ((DefaultTableModel)tbleventos.getModel()).addRow(new Object[]{evento.nombre(),evento.inicio().toLocalDate(),evento.fin().toLocalDate(),evento.inicio().format(HORA)+" - "+evento.fin().format(HORA),evento.lugar(),evento.estado()});
        cmbTecnico.removeAllItems();
        cmbTecnico.addItem(new TecnicosSql.Tecnico(0,"Seleccione...","","",true));
        for (var tecnico : tecnicos) cmbTecnico.addItem(tecnico);
        limpiar();
    }

    private void seleccionarEvento() {
        int fila = tbleventos.getSelectedRow();
        if (fila < 0) { eventoId = null; actualizarPermisos(); return; }
        var evento = eventos.get(tbleventos.convertRowIndexToModel(fila));
        try {
            var tecnicos = datos.tecnicosEvento(evento.id());
            eventoId = evento.id();
            txtnombreevento.setText(evento.nombre()); txtresponsable.setText(evento.responsable());
            txtsolicitante.setText(evento.solicitante()); txtareasolicitante.setText(evento.area());
            txtlugar.setText(evento.lugar()); txtdescripcion.setText(evento.descripcion()); txtdescripcion.setCaretPosition(0);
            dtFechaInicio.setDate(FechasUI.fecha(evento.inicio().toLocalDate()));
            dtFechaFin.setDate(FechasUI.fecha(evento.fin().toLocalDate()));
            FechasUI.ponerHora(spHoraInicio,evento.inicio().toLocalTime()); FechasUI.ponerHora(spHoraFin,evento.fin().toLocalTime());
            spMargenAntes.setValue(evento.margenAntesMin()); spMargenDespues.setValue(evento.margenDespuesMin());
            cbestado.setSelectedItem(evento.estado().substring(0,1)+evento.estado().substring(1).toLowerCase(java.util.Locale.ROOT));
            tecnicosElegidos.clear();
            for (var tecnico : tecnicos) tecnicosElegidos.put(tecnico.id(),tecnico);
            refrescarTecnicos();
        } catch (RuntimeException ex) {
            limpiar(); aviso(ex.getMessage());
        }
    }

    private void actualizarPermisos() {
        btnguardar.setEnabled(puedeEscribir && eventoId == null);
        btnmodificar.setEnabled(puedeEscribir && eventoId != null);
        int fila = tbleventos.getSelectedRow();
        boolean abierto = fila < 0 || !List.of("FINALIZADO","CANCELADO").contains(eventos.get(tbleventos.convertRowIndexToModel(fila)).estado());
        cmbTecnico.setEnabled(puedeEscribir && abierto);
        btnAgregarTecnico.setEnabled(puedeEscribir && abierto);
        btnQuitarTecnico.setEnabled(puedeEscribir && abierto && tblTecnicos.getSelectedRow() >= 0);
    }

    private void refrescarTecnicos() {
        DefaultTableModel modelo = (DefaultTableModel)tblTecnicos.getModel(); modelo.setRowCount(0);
        for (var tecnico : tecnicosElegidos.values()) modelo.addRow(new Object[]{tecnico.id(),tecnico.nombre(),tecnico.activo()?"Activo":"Inactivo"});
        actualizarPermisos();
    }

    private void agregarTecnico() {
        var tecnico = (TecnicosSql.Tecnico)cmbTecnico.getSelectedItem();
        if (tecnico == null || tecnico.id() == 0) { aviso("Seleccione un técnico activo."); return; }
        if (tecnicosElegidos.containsKey(tecnico.id())) return;
        try {
            datos.validarTecnicoEvento(eventoId,tecnico.id());
            tecnicosElegidos.put(tecnico.id(),tecnico); refrescarTecnicos();
        } catch (RuntimeException ex) { aviso(ex.getMessage()); }
    }

    private void quitarTecnico() {
        int fila = tblTecnicos.getSelectedRow();
        if (fila < 0) return;
        int id = ((Number)tblTecnicos.getValueAt(fila,0)).intValue();
        tecnicosElegidos.remove(id); refrescarTecnicos();
    }

    private void guardar(boolean modificar) {
        if (datos == null) return;
        if (modificar && eventoId == null) { aviso("Seleccione un evento de la tabla."); return; }
        try {
            spMargenAntes.commitEdit(); spMargenDespues.commitEdit();
            LocalDateTime inicio = FechasUI.combinar(dtFechaInicio,spHoraInicio);
            LocalDateTime fin = FechasUI.combinar(dtFechaFin,spHoraFin);
            var evento = new GestionSql.Evento(0,txtnombreevento.getText(),inicio,fin,txtlugar.getText(),txtresponsable.getText(),txtsolicitante.getText(),txtareasolicitante.getText(),txtdescripcion.getText(),cbestado.getSelectedItem().toString().toUpperCase(java.util.Locale.ROOT),((Number)spMargenAntes.getValue()).intValue(),((Number)spMargenDespues.getValue()).intValue());
            datos.guardarEvento(modificar?eventoId:null,evento,List.copyOf(tecnicosElegidos.keySet()));
            refrescar();
        } catch (java.text.ParseException ex) { aviso("Ingrese márgenes enteros de cero o más minutos."); }
        catch (DateTimeException ex) { aviso("Seleccione fechas y horas válidas en los controles."); }
        catch (RuntimeException ex) { aviso(ex.getMessage()); }
    }

    private void limpiar() {
        eventoId = null; tbleventos.clearSelection();
        for (var campo : new javax.swing.text.JTextComponent[]{txtnombreevento,txtlugar,txtresponsable,txtsolicitante,txtareasolicitante,txtdescripcion}) campo.setText("");
        cbestado.setSelectedIndex(0); spMargenAntes.setValue(0); spMargenDespues.setValue(0);
        dtFechaInicio.setDate(null); dtFechaFin.setDate(null);
        FechasUI.ponerHora(spHoraInicio,LocalTime.MIDNIGHT); FechasUI.ponerHora(spHoraFin,LocalTime.MIDNIGHT);
        tecnicosElegidos.clear(); refrescarTecnicos();
        if (cmbTecnico.getItemCount() > 0) cmbTecnico.setSelectedIndex(0);
    }

    private void aviso(String texto) { JOptionPane.showMessageDialog(this,texto,"Eventos",JOptionPane.WARNING_MESSAGE); }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel2 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        jLabel13 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        jLabel11 = new javax.swing.JLabel();
        lblMargenAntes = new javax.swing.JLabel();
        lblMargenDespues = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        lblTecnicos = new javax.swing.JLabel();
        lblMargenes = new javax.swing.JLabel();
        txtnombreevento = new javax.swing.JTextField();
        txtresponsable = new javax.swing.JTextField();
        txtsolicitante = new javax.swing.JTextField();
        txtareasolicitante = new javax.swing.JTextField();
        txtlugar = new javax.swing.JTextField();
        dtFechaInicio = new com.toedter.calendar.JDateChooser();
        dtFechaFin = new com.toedter.calendar.JDateChooser();
        spHoraInicio = new javax.swing.JSpinner();
        spHoraFin = new javax.swing.JSpinner();
        cbestado = new javax.swing.JComboBox<>();
        spMargenAntes = new javax.swing.JSpinner();
        spMargenDespues = new javax.swing.JSpinner();
        spDescripcion = new javax.swing.JScrollPane();
        txtdescripcion = new javax.swing.JTextArea();
        cmbTecnico = new javax.swing.JComboBox<>();
        btnAgregarTecnico = new javax.swing.JButton();
        btnQuitarTecnico = new javax.swing.JButton();
        spTecnicos = new javax.swing.JScrollPane();
        tblTecnicos = new javax.swing.JTable();
        btnguardar = new javax.swing.JButton();
        btnmodificar = new javax.swing.JButton();
        btnlimpiar = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tbleventos = new javax.swing.JTable();

        setBackground(new java.awt.Color(244, 247, 251));

        jLabel2.setText("Gestión de Eventos");
        jLabel2.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(31, 41, 55));
        jLabel2.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        jLabel4.setText("Nombre del evento");
        jLabel4.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(31, 41, 55));

        jLabel6.setText("Responsable");
        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(31, 41, 55));

        jLabel10.setText("Solicitante");
        jLabel10.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel10.setForeground(new java.awt.Color(31, 41, 55));

        jLabel13.setText("Área solicitante");
        jLabel13.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel13.setForeground(new java.awt.Color(31, 41, 55));

        jLabel5.setText("Fecha de inicio");
        jLabel5.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(31, 41, 55));

        jLabel3.setText("Hora de inicio");
        jLabel3.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(31, 41, 55));

        jLabel8.setText("Fecha de fin");
        jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(31, 41, 55));

        jLabel7.setText("Hora de fin");
        jLabel7.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(31, 41, 55));

        jLabel12.setText("Lugar");
        jLabel12.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel12.setForeground(new java.awt.Color(31, 41, 55));

        jLabel11.setText("Estado");
        jLabel11.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel11.setForeground(new java.awt.Color(31, 41, 55));

        lblMargenAntes.setText("Antes (min)");
        lblMargenAntes.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblMargenAntes.setForeground(new java.awt.Color(31, 41, 55));

        lblMargenDespues.setText("Después (min)");
        lblMargenDespues.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblMargenDespues.setForeground(new java.awt.Color(31, 41, 55));

        jLabel9.setText("Descripción");
        jLabel9.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel9.setForeground(new java.awt.Color(31, 41, 55));

        lblTecnicos.setText("Técnicos del evento");
        lblTecnicos.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblTecnicos.setForeground(new java.awt.Color(31, 41, 55));

        lblMargenes.setText("Antes: montaje/transporte. Después: desmontaje/transporte.");
        lblMargenes.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblMargenes.setForeground(new java.awt.Color(31, 41, 55));

        dtFechaInicio.setDateFormatString("dd/MM/yyyy");

        dtFechaFin.setDateFormatString("dd/MM/yyyy");

        spHoraInicio.setModel(new javax.swing.SpinnerDateModel(new java.util.Date(), null, null, java.util.Calendar.MINUTE));
        spHoraInicio.setEditor(new javax.swing.JSpinner.DateEditor(spHoraInicio, "HH:mm"));

        spHoraFin.setModel(new javax.swing.SpinnerDateModel(new java.util.Date(), null, null, java.util.Calendar.MINUTE));
        spHoraFin.setEditor(new javax.swing.JSpinner.DateEditor(spHoraFin, "HH:mm"));

        cbestado.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Pendiente", "Confirmado", "Finalizado", "Cancelado" }));

        spMargenAntes.setModel(new javax.swing.SpinnerNumberModel(0, 0, 60, 15));

        spMargenDespues.setModel(new javax.swing.SpinnerNumberModel(0, 0, 2147483647, 15));

        txtdescripcion.setColumns(20);
        txtdescripcion.setRows(4);
        txtdescripcion.setLineWrap(true);
        txtdescripcion.setWrapStyleWord(true);
        spDescripcion.setViewportView(txtdescripcion);

        btnAgregarTecnico.setText("Agregar");
        btnAgregarTecnico.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnAgregarTecnico.setBackground(new java.awt.Color(29, 78, 216));
        btnAgregarTecnico.setForeground(new java.awt.Color(255, 255, 255));
        btnAgregarTecnico.addActionListener(this::btnAgregarTecnicoActionPerformed);

        btnQuitarTecnico.setText("Quitar");
        btnQuitarTecnico.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnQuitarTecnico.setBackground(new java.awt.Color(29, 78, 216));
        btnQuitarTecnico.setForeground(new java.awt.Color(255, 255, 255));
        btnQuitarTecnico.addActionListener(this::btnQuitarTecnicoActionPerformed);

        tblTecnicos.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Técnico", "Estado"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.String.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblTecnicos.setRowHeight(24);
        spTecnicos.setViewportView(tblTecnicos);

        btnguardar.setText("Guardar");
        btnguardar.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnguardar.setBackground(new java.awt.Color(29, 78, 216));
        btnguardar.setForeground(new java.awt.Color(255, 255, 255));
        btnguardar.addActionListener(this::btnguardarActionPerformed);

        btnmodificar.setText("Modificar");
        btnmodificar.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnmodificar.setBackground(new java.awt.Color(29, 78, 216));
        btnmodificar.setForeground(new java.awt.Color(255, 255, 255));
        btnmodificar.addActionListener(this::btnmodificarActionPerformed);

        btnlimpiar.setText("Limpiar");
        btnlimpiar.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnlimpiar.setBackground(new java.awt.Color(29, 78, 216));
        btnlimpiar.setForeground(new java.awt.Color(255, 255, 255));
        btnlimpiar.addActionListener(this::btnlimpiarActionPerformed);

        tbleventos.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Nombre", "Fecha inicio", "Fecha fin", "Horario", "Lugar", "Estado"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tbleventos.setRowHeight(24);
        jScrollPane1.setViewportView(tbleventos);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel2, 0, 910, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel4, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(jLabel6, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(jLabel10, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(jLabel13, 70, 208, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(txtnombreevento, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(txtresponsable, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(txtsolicitante, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(txtareasolicitante, 70, 208, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel5, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(jLabel3, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(jLabel8, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(jLabel7, 70, 208, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(dtFechaInicio, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(spHoraInicio, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(dtFechaFin, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(spHoraFin, 70, 208, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel12, 70, 330, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(jLabel11, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(lblMargenAntes, 70, 155, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(lblMargenDespues, 70, 163, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(txtlugar, 70, 330, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(cbestado, 70, 220, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(spMargenAntes, 70, 155, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(spMargenDespues, 70, 163, Short.MAX_VALUE))
                    .addComponent(lblMargenes, 0, 910, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel9, 0, 430, Short.MAX_VALUE)
                            .addComponent(spDescripcion, 0, 430, Short.MAX_VALUE))
                        .addGap(20, 20, 20)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblTecnicos, 0, 460, Short.MAX_VALUE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(cmbTecnico, 0, 250, Short.MAX_VALUE)
                                .addGap(8, 8, 8)
                                .addComponent(btnAgregarTecnico, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(8, 8, 8)
                                .addComponent(btnQuitarTecnico, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(spTecnicos, 0, 460, Short.MAX_VALUE)))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnguardar, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(12, 12, 12)
                        .addComponent(btnmodificar, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(12, 12, 12)
                        .addComponent(btnlimpiar, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jScrollPane1, 0, 910, Short.MAX_VALUE))
                .addGap(20, 20, 20))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(jLabel2)
                .addGap(14, 14, 14)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(jLabel6)
                    .addComponent(jLabel10)
                    .addComponent(jLabel13))
                .addGap(5, 5, 5)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(txtnombreevento, 28, 28, 28)
                    .addComponent(txtresponsable, 28, 28, 28)
                    .addComponent(txtsolicitante, 28, 28, 28)
                    .addComponent(txtareasolicitante, 28, 28, 28))
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5)
                    .addComponent(jLabel3)
                    .addComponent(jLabel8)
                    .addComponent(jLabel7))
                .addGap(5, 5, 5)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(dtFechaInicio, 28, 28, 28)
                    .addComponent(spHoraInicio, 28, 28, 28)
                    .addComponent(dtFechaFin, 28, 28, 28)
                    .addComponent(spHoraFin, 28, 28, 28))
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel12)
                    .addComponent(jLabel11)
                    .addComponent(lblMargenAntes)
                    .addComponent(lblMargenDespues))
                .addGap(5, 5, 5)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(txtlugar, 28, 28, 28)
                    .addComponent(cbestado, 28, 28, 28)
                    .addComponent(spMargenAntes, 28, 28, 28)
                    .addComponent(spMargenDespues, 28, 28, 28))
                .addGap(5, 5, 5)
                .addComponent(lblMargenes)
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel9)
                        .addGap(5, 5, 5)
                        .addComponent(spDescripcion, 75, 106, 140))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblTecnicos)
                        .addGap(5, 5, 5)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(cmbTecnico, 28, 28, 28)
                            .addComponent(btnAgregarTecnico, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnQuitarTecnico, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(6, 6, 6)
                        .addComponent(spTecnicos, 60, 71, 100)))
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnguardar, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnmodificar, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnlimpiar, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addComponent(jScrollPane1, 90, 145, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnAgregarTecnicoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAgregarTecnicoActionPerformed
        agregarTecnico();
    }//GEN-LAST:event_btnAgregarTecnicoActionPerformed

    private void btnQuitarTecnicoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnQuitarTecnicoActionPerformed
        quitarTecnico();
    }//GEN-LAST:event_btnQuitarTecnicoActionPerformed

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
    private javax.swing.JButton btnAgregarTecnico;
    private javax.swing.JButton btnQuitarTecnico;
    private javax.swing.JButton btnguardar;
    private javax.swing.JButton btnlimpiar;
    private javax.swing.JButton btnmodificar;
    private javax.swing.JComboBox<java.lang.String> cbestado;
    private javax.swing.JComboBox<com.mycompany.proyecto3p.persistencia.TecnicosSql.Tecnico> cmbTecnico;
    private com.toedter.calendar.JDateChooser dtFechaFin;
    private com.toedter.calendar.JDateChooser dtFechaInicio;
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
    private javax.swing.JLabel lblMargenAntes;
    private javax.swing.JLabel lblMargenDespues;
    private javax.swing.JLabel lblMargenes;
    private javax.swing.JLabel lblTecnicos;
    private javax.swing.JScrollPane spDescripcion;
    private javax.swing.JSpinner spHoraFin;
    private javax.swing.JSpinner spHoraInicio;
    private javax.swing.JSpinner spMargenAntes;
    private javax.swing.JSpinner spMargenDespues;
    private javax.swing.JScrollPane spTecnicos;
    private javax.swing.JTable tblTecnicos;
    private javax.swing.JTable tbleventos;
    private javax.swing.JTextField txtareasolicitante;
    private javax.swing.JTextArea txtdescripcion;
    private javax.swing.JTextField txtlugar;
    private javax.swing.JTextField txtnombreevento;
    private javax.swing.JTextField txtresponsable;
    private javax.swing.JTextField txtsolicitante;
    // End of variables declaration//GEN-END:variables
}
