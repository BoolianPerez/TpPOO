package com.tppoo.Vista;

import javax.swing.JPanel;
import java.awt.BorderLayout;

public abstract class PanelBase extends JPanel {

    protected PanelBase() {
        super(new BorderLayout(8, 8));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 8, 8, 8));
    }

    public abstract void refrescar();

    protected void accion(Runnable accion) {
        UtilSwing.intentar(this, accion);
        refrescar();
    }
}
