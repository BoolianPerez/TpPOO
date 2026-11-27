package com.tppoo.Vista;

import com.tppoo.Controlador.ControladorClubes;
import com.tppoo.Controlador.ControladorNotificaciones;
import com.tppoo.Controlador.ControladorPartidos;
import com.tppoo.Controlador.ControladorPersonas;
import com.tppoo.Controlador.ControladorReportes;
import com.tppoo.Controlador.ControladorSistema;
import com.tppoo.Controlador.ControladorTorneos;
import com.tppoo.Modelo.ModeloSistema;
import com.tppoo.persistencia.PersistenciaException;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;


public class VentanaPrincipal extends JFrame {
    private final ControladorSistema controlador;
    private final JTabbedPane pestañas = new JTabbedPane();
    private final JLabel estado = new JLabel(" ");

    public VentanaPrincipal(ControladorSistema controlador) {
        super("FutbolStats - gestión de torneos de fútbol");
        this.controlador = controlador;
    }


    public void iniciar() {
        ModeloSistema modelo;
        try {
            modelo = controlador.cargarParaInterfaz();
        } catch (PersistenciaException e) {
            modelo = controlador.getModelo();
            UtilSwing.error(null, "No se pudieron cargar los datos guardados (" + e.getMessage() + ").\nSe inicia vacío.");
        }

        pestañas.addTab("Clubes, estadios y sponsors", new PanelClubes(new ControladorClubes(modelo)));
        pestañas.addTab("Personas", new PanelPersonas(new ControladorPersonas(modelo)));
        pestañas.addTab("Torneos", new PanelTorneos(new ControladorTorneos(modelo)));
        pestañas.addTab("Partidos", new PanelPartidos(new ControladorPartidos(modelo)));
        pestañas.addTab("Notificaciones", new PanelNotificaciones(new ControladorNotificaciones(modelo)));
        pestañas.addTab("Reportes y proyecciones", new PanelReportes(new ControladorReportes(modelo)));
        // al cambiar de pestaña se releen los datos (lo creado en otra pestaña aparece enseguida)
        pestañas.addChangeListener(e -> {
            if (pestañas.getSelectedComponent() instanceof PanelBase panel) {
                panel.refrescar();
            }
        });

        setJMenuBar(crearMenu());
        estado.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        getContentPane().add(pestañas, BorderLayout.CENTER);
        getContentPane().add(estado, BorderLayout.SOUTH);

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                salir();
            }
        });
        setMinimumSize(new Dimension(1000, 620));
        setSize(1250, 760);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private JMenuBar crearMenu() {
        JMenuItem guardar = new JMenuItem("Guardar ahora");
        guardar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
        guardar.addActionListener(e -> guardar(true));
        JMenuItem salir = new JMenuItem("Salir");
        salir.addActionListener(e -> salir());
        JMenu archivo = new JMenu("Archivo");
        archivo.add(guardar);
        archivo.addSeparator();
        archivo.add(salir);

        JMenuItem acerca = new JMenuItem("Acerca de");
        acerca.addActionListener(e -> UtilSwing.info(this, "FutbolStats\nTPO Paradigma Orientado a Objetos\n\n"
                + "Orden típico de uso: estadios y clubes → personas → contratos → torneo →\n"
                + "inscribir clubes y jugadores → generar fixture → avanzar el torneo a EN_CURSO →\n"
                + "preparar el partido (estadio, terna, nómina, titulares) → iniciar, registrar eventos\n"
                + "y finalizar → reportes y proyecciones.\n\nFormatos: fecha dd/MM/aaaa, fecha y hora dd/MM/aaaa HH:mm."));
        JMenu ayuda = new JMenu("Ayuda");
        ayuda.add(acerca);

        JMenuBar barra = new JMenuBar();
        barra.add(archivo);
        barra.add(ayuda);
        return barra;
    }

    private boolean guardar(boolean avisar) {
        try {
            controlador.guardar();
            estado.setText("Datos guardados.");
            if (avisar) {
                UtilSwing.info(this, "Datos guardados.");
            }
            return true;
        } catch (PersistenciaException e) {
            UtilSwing.error(this, "No se pudo guardar: " + e.getMessage());
            return false;
        }
    }

    private void salir() {
        if (!guardar(false)) {
            int opcion = JOptionPane.showConfirmDialog(this, "¿Salir igual sin guardar?", "Salir",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (opcion != JOptionPane.YES_OPTION) {
                return;
            }
        }
        dispose();
        System.exit(0);
    }
}
