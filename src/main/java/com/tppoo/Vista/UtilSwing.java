package com.tppoo.Vista;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class UtilSwing {
    private UtilSwing() {
    }

    public static void info(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "FutbolStats", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirmar(Component padre, String pregunta) {
        return JOptionPane.showConfirmDialog(padre, pregunta, "Confirmar", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    public static void intentar(Component padre, Runnable accion) {
        try {
            accion.run();
        } catch (RuntimeException e) {
            error(padre, e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
        }
    }

    public static <T> T elegir(Component padre, String titulo, List<T> elementos, Function<T, String> descripcion) {
        if (elementos.isEmpty()) {
            error(padre, "No hay elementos para elegir (" + titulo + ").");
            return null;
        }
        JComboBox<T> combo = new JComboBox<>(new java.util.Vector<>(elementos));
        combo.setRenderer(Formulario.renderer(descripcion));
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add(new JLabel(titulo + ":"), BorderLayout.NORTH);
        panel.add(combo, BorderLayout.CENTER);
        int opcion = JOptionPane.showConfirmDialog(padre, panel, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        return opcion == JOptionPane.OK_OPTION ? elementos.get(combo.getSelectedIndex()) : null;
    }


    public static <T> List<T> elegirVarios(Component padre, String titulo, List<T> elementos,
                                           Function<T, String> descripcion, int cantidad) {
        if (elementos.size() < cantidad) {
            error(padre, titulo + ": hay " + elementos.size() + " disponibles y se necesitan " + cantidad + ".");
            return null;
        }
        JList<T> lista = new JList<>(new java.util.Vector<>(elementos));
        lista.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        lista.setCellRenderer(Formulario.renderer(descripcion));
        lista.setVisibleRowCount(15);
        JLabel contador = new JLabel("Seleccionados: 0/" + cantidad + "  (Ctrl+clic para elegir varios)");
        lista.addListSelectionListener(e -> contador.setText("Seleccionados: " + lista.getSelectedIndices().length
                + "/" + cantidad + "  (Ctrl+clic para elegir varios)"));
        JScrollPane scroll = new JScrollPane(lista);
        scroll.setPreferredSize(new Dimension(520, 320));
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(contador, BorderLayout.SOUTH);
        while (true) {
            int opcion = JOptionPane.showConfirmDialog(padre, panel, titulo, JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (opcion != JOptionPane.OK_OPTION) {
                return null;
            }
            List<T> elegidos = lista.getSelectedValuesList();
            if (elegidos.size() == cantidad) {
                return new ArrayList<>(elegidos);
            }
            error(padre, "Tenés que elegir exactamente " + cantidad + " (elegiste " + elegidos.size() + ").");
        }
    }

    public static JPanel botonera(int columnas, JButton... botones) {
        JPanel panel = new JPanel(new GridLayout(0, columnas, 5, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Acciones"));
        for (JButton boton : botones) {
            panel.add(boton);
        }
        return panel;
    }

    public static JButton boton(String texto, ActionListener accion) {
        JButton boton = new JButton(texto);
        boton.addActionListener(accion);
        return boton;
    }

    public static <T> JTable tabla(ModeloTabla<T> modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.setFillsViewportHeight(true);
        tabla.setRowHeight(22);
        return tabla;
    }


    public static <T> T seleccionado(JTable tabla, ModeloTabla<T> modelo) {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : modelo.getElemento(tabla.convertRowIndexToModel(fila));
    }

    public static class ModeloTabla<T> extends AbstractTableModel {
        private final String[] columnas;
        private final List<Function<T, Object>> valores;
        private List<T> elementos = new ArrayList<>();

        @SafeVarargs
        public ModeloTabla(String[] columnas, Function<T, Object>... valores) {
            this.columnas = columnas;
            this.valores = List.of(valores);
        }

        public void setElementos(List<T> elementos) {
            this.elementos = new ArrayList<>(elementos);
            fireTableDataChanged();
        }

        public T getElemento(int fila) {
            return elementos.get(fila);
        }

        @Override
        public int getRowCount() {
            return elementos.size();
        }

        @Override
        public int getColumnCount() {
            return columnas.length;
        }

        @Override
        public String getColumnName(int columna) {
            return columnas[columna];
        }

        @Override
        public Class<?> getColumnClass(int columna) {
            if (elementos.isEmpty()) {
                return Object.class;
            }
            Object valor = valores.get(columna).apply(elementos.get(0));
            return valor == null ? Object.class : valor.getClass();
        }

        @Override
        public Object getValueAt(int fila, int columna) {
            return valores.get(columna).apply(elementos.get(fila));
        }
    }
}
