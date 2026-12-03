package com.mycompany.proyecto3p.vista;

import com.toedter.calendar.JDateChooser;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javax.swing.*;

/** Conversión entre los calendarios Swing y las fechas locales de SQL Server. */
public final class FechasUI {
    private FechasUI() {}
    public static final Locale ESPANOL=Locale.of("es","HN");

    public static void configurar(JDateChooser calendario) {
        String formato=calendario.getDateFormatString();
        calendario.setLocale(ESPANOL);
        calendario.setDateFormatString(formato);
        if(calendario.getDateEditor().getUiComponent() instanceof JTextField editor)editor.setEditable(false);
    }

    public static void configurarHora(JSpinner hora) {
        hora.setModel(new SpinnerDateModel(Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()),null,null,Calendar.MINUTE));
        JSpinner.DateEditor editor=new JSpinner.DateEditor(hora,"HH:mm");
        editor.getFormat().setLenient(false);
        hora.setEditor(editor);
    }

    public static LocalDateTime combinar(JDateChooser calendario,JSpinner hora) {
        if(calendario.getDate()==null)throw new IllegalArgumentException("Seleccione las fechas de inicio y fin en el calendario.");
        try { hora.commitEdit(); } catch(java.text.ParseException ex) { throw new IllegalArgumentException("Seleccione una hora válida.",ex); }
        return fechaLocal(calendario.getDate()).atTime(((Date)hora.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalTime().withSecond(0).withNano(0));
    }

    public static LocalDate fechaLocal(Date fecha) { return fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(); }
    public static Date fecha(LocalDate fecha) { return fecha==null?null:Date.from(fecha.atStartOfDay(ZoneId.systemDefault()).toInstant()); }
    public static Date desdeSql(String fecha) {
        return fecha==null || fecha.isBlank()?null:Date.from(LocalDateTime.parse(fecha,DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")).atZone(ZoneId.systemDefault()).toInstant());
    }
    public static void ponerHora(JSpinner hora,LocalTime valor) {
        hora.setValue(Date.from(LocalDate.now().atTime(valor).atZone(ZoneId.systemDefault()).toInstant()));
    }
}
