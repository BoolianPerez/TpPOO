package com.tppoo.Vista;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;


public class Formulario {
    private enum Tipo { TEXTO, TEXTO_OPCIONAL, ENTERO, DECIMAL, FECHA, FECHA_HORA, CHECK, COMBO }

    private static class Campo {
        final Tipo tipo;
        final JComponent componente;
        Object valor;

        Campo(Tipo tipo, JComponent componente) {
            this.tipo = tipo;
            this.componente = componente;
        }
    }

    private final Map<String, Campo> campos = new LinkedHashMap<>();

    public Formulario texto(String etiqueta) {
        return agregar(etiqueta, Tipo.TEXTO, new JTextField(20));
    }

    public Formulario texto(String etiqueta, String valorInicial) {
        return agregar(etiqueta, Tipo.TEXTO, new JTextField(valorInicial, 20));
    }

    public Formulario textoOpcional(String etiqueta) {
        return agregar(etiqueta, Tipo.TEXTO_OPCIONAL, new JTextField(20));
    }

    public Formulario entero(String etiqueta) {
        return agregar(etiqueta, Tipo.ENTERO, new JTextField(10));
    }

    public Formulario decimal(String etiqueta) {
        return agregar(etiqueta, Tipo.DECIMAL, new JTextField(12));
    }

    public Formulario fecha(String etiqueta) {
        JTextField campo = new JTextField(10);
        campo.setToolTipText("dd/MM/aaaa");
        return agregar(etiqueta + " (dd/MM/aaaa)", etiqueta, Tipo.FECHA, campo);
    }

    public Formulario fechaHora(String etiqueta) {
        JTextField campo = new JTextField(14);
        campo.setToolTipText("dd/MM/aaaa HH:mm");
        return agregar(etiqueta + " (dd/MM/aaaa HH:mm)", etiqueta, Tipo.FECHA_HORA, campo);
    }

    public Formulario check(String etiqueta) {
        return agregar(etiqueta, Tipo.CHECK, new JCheckBox());
    }

    public <T> Formulario combo(String etiqueta, List<T> opciones, Function<T, String> descripcion, boolean conNinguno) {
        JComboBox<Object> combo = new JComboBox<>();
        if (conNinguno) {
            combo.addItem(NINGUNO);
        }
        for (T opcion : opciones) {
            combo.addItem(opcion);
        }
        combo.setRenderer(renderer(descripcion));
        return agregar(etiqueta, Tipo.COMBO, combo);
    }

    public <T> Formulario combo(String etiqueta, List<T> opciones, Function<T, String> descripcion) {
        return combo(etiqueta, opciones, descripcion, false);
    }

    public <E extends Enum<E>> Formulario combo(String etiqueta, Class<E> tipoEnum) {
        return combo(etiqueta, List.of(tipoEnum.getEnumConstants()), Enum::toString);
    }

    private Formulario agregar(String etiqueta, Tipo tipo, JComponent componente) {
        return agregar(etiqueta, etiqueta, tipo, componente);
    }

    private Formulario agregar(String textoVisible, String clave, Tipo tipo, JComponent componente) {
        componente.putClientProperty("etiqueta", textoVisible);
        campos.put(clave, new Campo(tipo, componente));
        return this;
    }

    public boolean mostrar(Component padre, String titulo) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        int fila = 0;
        for (Campo campo : campos.values()) {
            c.gridy = fila++;
            c.gridx = 0;
            c.fill = GridBagConstraints.NONE;
            c.weightx = 0;
            panel.add(new JLabel((String) campo.componente.getClientProperty("etiqueta") + ":"), c);
            c.gridx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = 1;
            panel.add(campo.componente, c);
        }
        while (true) {
            int opcion = JOptionPane.showConfirmDialog(padre, panel, titulo, JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (opcion != JOptionPane.OK_OPTION) {
                return false;
            }
            String error = validar();
            if (error == null) {
                return true;
            }
            UtilSwing.error(padre, error);
        }
    }

    private String validar() {
        for (Map.Entry<String, Campo> entrada : campos.entrySet()) {
            String nombre = entrada.getKey();
            Campo campo = entrada.getValue();
            String texto = campo.componente instanceof JTextField ? ((JTextField) campo.componente).getText().trim() : "";
            try {
                switch (campo.tipo) {
                    case TEXTO -> {
                        if (texto.isEmpty()) {
                            return "El campo \"" + nombre + "\" es obligatorio.";
                        }
                        campo.valor = texto;
                    }
                    case TEXTO_OPCIONAL -> campo.valor = texto;
                    case ENTERO -> campo.valor = Integer.parseInt(texto);
                    case DECIMAL -> campo.valor = Double.parseDouble(texto.replace(',', '.'));
                    case FECHA -> campo.valor = LocalDate.parse(texto, Consola.FORMATO_FECHA);
                    case FECHA_HORA -> campo.valor = LocalDateTime.parse(texto, Consola.FORMATO_FECHA_HORA);
                    case CHECK -> campo.valor = ((JCheckBox) campo.componente).isSelected();
                    case COMBO -> {
                        Object elegido = ((JComboBox<?>) campo.componente).getSelectedItem();
                        if (elegido == null) {
                            return "No hay opciones para \"" + nombre + "\".";
                        }
                        campo.valor = elegido == NINGUNO ? null : elegido;
                    }
                }
            } catch (NumberFormatException e) {
                return "\"" + nombre + "\" debe ser un número" + (campo.tipo == Tipo.ENTERO ? " entero." : " (ej: 1500000.50).");
            } catch (DateTimeParseException e) {
                return "\"" + nombre + "\" tiene un formato inválido. Usá "
                        + (campo.tipo == Tipo.FECHA ? "dd/MM/aaaa." : "dd/MM/aaaa HH:mm.");
            }
        }
        return null;
    }

    public String getTexto(String etiqueta) {
        return (String) valor(etiqueta);
    }

    public int getEntero(String etiqueta) {
        return (Integer) valor(etiqueta);
    }

    public double getDecimal(String etiqueta) {
        return (Double) valor(etiqueta);
    }

    public LocalDate getFecha(String etiqueta) {
        return (LocalDate) valor(etiqueta);
    }

    public LocalDateTime getFechaHora(String etiqueta) {
        return (LocalDateTime) valor(etiqueta);
    }

    public boolean getCheck(String etiqueta) {
        return (Boolean) valor(etiqueta);
    }

    @SuppressWarnings("unchecked")
    public <T> T getSeleccion(String etiqueta) {
        return (T) valor(etiqueta);
    }

    private Object valor(String etiqueta) {
        Campo campo = campos.get(etiqueta);
        if (campo == null) {
            throw new IllegalArgumentException("Campo inexistente: " + etiqueta);
        }
        return campo.valor;
    }

    private static final Object NINGUNO = new Object() {
        @Override
        public String toString() {
            return "(ninguno)";
        }
    };

    @SuppressWarnings("unchecked")
    static <T> DefaultListCellRenderer renderer(Function<T, String> descripcion) {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean seleccionado, boolean foco) {
                String texto = valor == null ? "" : valor == NINGUNO ? valor.toString() : descripcion.apply((T) valor);
                return super.getListCellRendererComponent(lista, texto, indice, seleccionado, foco);
            }
        };
    }
}
