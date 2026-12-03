package com.ara.audiovisual.ui;

import javax.swing.JPanel;

public abstract class PanelBase extends JPanel {
    private static final long serialVersionUID = 1L;

    /** Vuelve a cargar los datos que muestra el panel. */
    public abstract void refrescar();
}
