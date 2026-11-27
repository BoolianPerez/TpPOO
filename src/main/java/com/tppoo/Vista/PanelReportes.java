package com.tppoo.Vista;

import com.tppoo.Controlador.ControladorReportes;
import com.tppoo.Controlador.ControladorReportes.Estrategia;
import com.tppoo.Modelo.Club.Club;
import com.tppoo.Modelo.Estadistica.PosicionTabla;
import com.tppoo.Modelo.Persona.Jugador;
import com.tppoo.Modelo.Torneo.Torneo;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PanelReportes extends PanelBase {
    private final ControladorReportes controlador;

    private final JComboBox<Torneo> comboTorneos = new JComboBox<>();
    private final DefaultTableModel modeloResultado = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final JLabel tituloResultado = new JLabel("Elegí un torneo y un reporte.");

    public PanelReportes(ControladorReportes controlador) {
        this.controlador = controlador;

        comboTorneos.setRenderer(Formulario.renderer(VistaTorneos::describirTorneo));
        JPanel arriba = new JPanel(new FlowLayout(FlowLayout.LEFT));
        arriba.add(new JLabel("Torneo:"));
        arriba.add(comboTorneos);
        add(arriba, BorderLayout.NORTH);

        tituloResultado.setFont(tituloResultado.getFont().deriveFont(Font.BOLD, 16f));
        tituloResultado.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        JTable tabla = new JTable(modeloResultado);
        tabla.setRowHeight(22);
        tabla.setFillsViewportHeight(true);
        JPanel centro = new JPanel(new BorderLayout());
        centro.add(tituloResultado, BorderLayout.NORTH);
        centro.add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);

        add(UtilSwing.botonera(5,
                UtilSwing.boton("Tabla de posiciones", e -> UtilSwing.intentar(this, this::tabla)),
                UtilSwing.boton("Ranking de goleadores", e -> UtilSwing.intentar(this, this::goleadores)),
                UtilSwing.boton("Valla menos vencida", e -> UtilSwing.intentar(this, this::valla)),
                UtilSwing.boton("xG promedio por club", e -> UtilSwing.intentar(this, this::xg)),
                UtilSwing.boton("Probabilidad de clasificación", e -> UtilSwing.intentar(this, this::probabilidad))),
                BorderLayout.SOUTH);
        refrescar();
    }

    @Override
    public void refrescar() {
        Object seleccionado = comboTorneos.getSelectedItem();
        comboTorneos.removeAllItems();
        for (Torneo torneo : controlador.listarTorneos()) {
            comboTorneos.addItem(torneo);
        }
        if (seleccionado != null) {
            comboTorneos.setSelectedItem(seleccionado);
        }
    }

    private Torneo torneo() {
        Torneo torneo = (Torneo) comboTorneos.getSelectedItem();
        if (torneo == null) {
            throw new IllegalStateException("No hay torneos cargados.");
        }
        return torneo;
    }

    private void mostrar(String titulo, String[] columnas, List<Object[]> filas) {
        tituloResultado.setText(titulo);
        modeloResultado.setDataVector(filas.toArray(new Object[0][]), columnas);
    }

    private void tabla() {
        Torneo torneo = torneo();
        List<Object[]> filas = new java.util.ArrayList<>();
        int puesto = 1;
        for (PosicionTabla fila : controlador.tablaPosiciones(torneo)) {
            filas.add(new Object[]{puesto++, fila.getClub().getNombre(), fila.getPartidosJugados(), fila.getPuntos(),
                    fila.getGolesAFavor(), fila.getGolesEnContra(), fila.calcularDiferenciaGoles()});
        }
        mostrar("Posiciones - " + torneo.getNombre(), new String[]{"#", "Club", "PJ", "Pts", "GF", "GC", "DG"}, filas);
    }

    private void goleadores() {
        Torneo torneo = torneo();
        List<Object[]> filas = new java.util.ArrayList<>();
        int puesto = 1;
        for (Map.Entry<Jugador, Integer> entrada : controlador.rankingGoleadores(torneo).entrySet()) {
            Jugador j = entrada.getKey();
            filas.add(new Object[]{puesto++, j.getApellido() + ", " + j.getNombre(),
                    j.getClubActual() != null ? j.getClubActual().getNombre() : "sin club", entrada.getValue()});
        }
        mostrar("Goleadores - " + torneo.getNombre(), new String[]{"#", "Jugador", "Club", "Goles"}, filas);
    }

    private void valla() {
        Torneo torneo = torneo();
        List<Object[]> filas = new java.util.ArrayList<>();
        int puesto = 1;
        for (Club club : controlador.vallaMenosVencida(torneo)) {
            filas.add(new Object[]{puesto++, club.getNombre()});
        }
        mostrar("Valla menos vencida - " + torneo.getNombre(), new String[]{"#", "Club"}, filas);
    }

    private void xg() {
        Torneo torneo = torneo();
        List<Object[]> filas = new java.util.ArrayList<>();
        for (Club club : torneo.getClubes()) {
            filas.add(new Object[]{club.getNombre(),
                    String.format(Locale.ROOT, "%.2f", controlador.xgPromedio(torneo, club))});
        }
        mostrar("xG promedio por partido - " + torneo.getNombre(), new String[]{"Club", "xG promedio"}, filas);
    }

    private void probabilidad() {
        Torneo torneo = torneo();
        Formulario f = new Formulario()
                .combo("Club", torneo.getClubes(), Club::getNombre)
                .combo("Estrategia", Estrategia.class)
                .entero("Puntaje de corte para clasificar");
        if (!f.mostrar(this, "Probabilidad de clasificación")) {
            return;
        }
        Club club = f.getSeleccion("Club");
        int corte = f.getEntero("Puntaje de corte para clasificar");
        Estrategia estrategia = f.getSeleccion("Estrategia");
        double probabilidad = controlador.probabilidadClasificacion(torneo, club, estrategia, corte);
        String texto = String.format(Locale.ROOT, "%.1f%%", probabilidad * 100);
        mostrar("Probabilidad de clasificación - " + torneo.getNombre(),
                new String[]{"Club", "Estrategia", "Puntaje de corte", "Probabilidad"},
                List.<Object[]>of(new Object[]{club.getNombre(), estrategia, corte, texto}));
        UtilSwing.info(this, "Probabilidad de que " + club.getNombre() + " llegue a " + corte + " puntos: " + texto);
    }
}
