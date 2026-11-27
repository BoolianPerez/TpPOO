package com.tppoo.Vista;

import com.tppoo.Controlador.ControladorNotificaciones;
import com.tppoo.Controlador.ControladorNotificaciones.TipoCanal;
import com.tppoo.Modelo.Club.Club;
import com.tppoo.Modelo.Notificacion.CanalNotificacion;
import com.tppoo.Modelo.Notificacion.Suscriptor;
import com.tppoo.Vista.UtilSwing.ModeloTabla;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

public class PanelNotificaciones extends PanelBase {
    private final ControladorNotificaciones controlador;

    private final ModeloTabla<Suscriptor> modeloSuscriptores = new ModeloTabla<>(
            new String[]{"Nombre", "Email", "Teléfono", "Token app", "Sigue a", "Canales"},
            s -> s.getNombre(),
            s -> valor(s.getEmail()),
            s -> valor(s.getTelefono()),
            s -> valor(s.getTokenApp()),
            s -> clubes(s),
            s -> canales(s));
    private final JTable tablaSuscriptores = UtilSwing.tabla(modeloSuscriptores);
    private final JTextArea envios = new JTextArea(6, 30);

    public PanelNotificaciones(ControladorNotificaciones controlador) {
        this.controlador = controlador;

        envios.setEditable(false);
        envios.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JPanel panelEnvios = new JPanel(new BorderLayout());
        panelEnvios.setBorder(BorderFactory.createTitledBorder("Envíos y fallos"));
        panelEnvios.add(new JScrollPane(envios), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tablaSuscriptores), panelEnvios);
        split.setResizeWeight(0.7);
        add(split, BorderLayout.CENTER);

        add(UtilSwing.botonera(6,
                UtilSwing.boton("Nuevo suscriptor", e -> accion(this::alta)),
                UtilSwing.boton("Seguir club", e -> accion(this::seguir)),
                UtilSwing.boton("Dejar de seguir", e -> accion(this::dejarDeSeguir)),
                UtilSwing.boton("Habilitar canal", e -> accion(this::habilitarCanal)),
                UtilSwing.boton("Quitar canal", e -> accion(this::quitarCanal)),
                UtilSwing.boton("Eliminar suscriptor", e -> accion(this::eliminar))),
                BorderLayout.SOUTH);
        refrescar();
    }

    @Override
    public void refrescar() {
        modeloSuscriptores.setElementos(controlador.listarSuscriptores());
        StringBuilder sb = new StringBuilder("Envíos intentados: ").append(controlador.getEnviosIntentados()).append('\n');
        List<String> fallos = controlador.getRegistroFallos();
        sb.append("Fallos registrados: ").append(fallos.size()).append('\n');
        for (String fallo : fallos) {
            sb.append("  - ").append(fallo).append('\n');
        }
        envios.setText(sb.toString());
    }

    private void alta() {
        Formulario f = new Formulario().texto("Nombre").textoOpcional("Email").textoOpcional("Teléfono")
                .textoOpcional("Token de la app");
        if (f.mostrar(this, "Nuevo suscriptor")) {
            Suscriptor suscriptor = controlador.crearSuscriptor(f.getTexto("Nombre"), f.getTexto("Email"),
                    f.getTexto("Teléfono"), f.getTexto("Token de la app"));
            UtilSwing.info(this, "Suscriptor creado: " + suscriptor.getNombre());
        }
    }

    private void seguir() {
        Suscriptor suscriptor = elegirSuscriptor();
        Club club = suscriptor == null ? null
                : UtilSwing.elegir(this, "Club a seguir", controlador.listarClubes(), Club::getNombre);
        if (club != null) {
            controlador.seguirClub(suscriptor, club);
            UtilSwing.info(this, suscriptor.getNombre() + " sigue a " + club.getNombre());
        }
    }

    private void dejarDeSeguir() {
        Suscriptor suscriptor = elegirSuscriptor();
        Club club = suscriptor == null ? null
                : UtilSwing.elegir(this, "Club", suscriptor.getClubesQueSigue(), Club::getNombre);
        if (club != null) {
            controlador.dejarDeSeguirClub(suscriptor, club);
        }
    }

    private void habilitarCanal() {
        Suscriptor suscriptor = elegirSuscriptor();
        TipoCanal tipo = suscriptor == null ? null
                : UtilSwing.elegir(this, "Canal", List.of(TipoCanal.values()), Enum::toString);
        if (tipo != null) {
            controlador.habilitarCanal(suscriptor, tipo);
        }
    }

    private void quitarCanal() {
        Suscriptor suscriptor = elegirSuscriptor();
        TipoCanal tipo = suscriptor == null ? null
                : UtilSwing.elegir(this, "Canal a quitar", List.of(TipoCanal.values()), Enum::toString);
        if (tipo != null) {
            controlador.quitarCanal(suscriptor, tipo);
        }
    }

    private void eliminar() {
        Suscriptor suscriptor = elegirSuscriptor();
        if (suscriptor != null && UtilSwing.confirmar(this, "¿Eliminar a " + suscriptor.getNombre() + "?")) {
            controlador.quitarSuscriptor(suscriptor);
        }
    }

    private Suscriptor elegirSuscriptor() {
        Suscriptor suscriptor = UtilSwing.seleccionado(tablaSuscriptores, modeloSuscriptores);
        return suscriptor != null ? suscriptor
                : UtilSwing.elegir(this, "Suscriptor", controlador.listarSuscriptores(), Suscriptor::getNombre);
    }

    private static String valor(String texto) {
        return texto == null ? "-" : texto;
    }

    private static String clubes(Suscriptor suscriptor) {
        List<String> nombres = new ArrayList<>();
        for (Club club : suscriptor.getClubesQueSigue()) {
            nombres.add(club.getNombre());
        }
        return nombres.isEmpty() ? "nadie" : String.join(", ", nombres);
    }

    private static String canales(Suscriptor suscriptor) {
        List<String> nombres = new ArrayList<>();
        for (CanalNotificacion canal : suscriptor.getCanalesHabilitados()) {
            nombres.add(canal.getClass().getSimpleName().replace("Canal", ""));
        }
        return nombres.isEmpty() ? "ninguno" : String.join(", ", nombres);
    }
}
