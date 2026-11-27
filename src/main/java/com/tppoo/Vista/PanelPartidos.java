package com.tppoo.Vista;

import com.tppoo.Controlador.ControladorPartidos;
import com.tppoo.Modelo.Partido.Anulacion;
import com.tppoo.Modelo.Partido.Cambio;
import com.tppoo.Modelo.Partido.ColorTarjeta;
import com.tppoo.Modelo.Partido.Evento;
import com.tppoo.Modelo.Partido.Gol;
import com.tppoo.Modelo.Partido.Partido;
import com.tppoo.Modelo.Partido.Remate;
import com.tppoo.Modelo.Partido.Tarjeta;
import com.tppoo.Modelo.Partido.TipoGol;
import com.tppoo.Modelo.Partido.ZonaRemate;
import com.tppoo.Modelo.Persona.Arbitro;
import com.tppoo.Modelo.Persona.Jugador;
import com.tppoo.Vista.UtilSwing.ModeloTabla;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

public class PanelPartidos extends PanelBase {
    private static final int MINUTO_MAXIMO = Partido.MINUTO_MAXIMO;

    private final ControladorPartidos controlador;

    private final ModeloTabla<Partido> modeloPartidos = new ModeloTabla<>(
            new String[]{"Torneo", "Fecha y hora", "Local", "Goles L", "Goles V", "Visitante", "Estado"},
            p -> p.getTorneo().getNombre(),
            p -> p.getFechaHora().format(Consola.FORMATO_FECHA_HORA),
            p -> p.getClubLocal().getNombre(),
            p -> p.getMarcadorLocal(),
            p -> p.getMarcadorVisitante(),
            p -> p.getClubVisitante().getNombre(),
            p -> p.getEstado());
    private final ModeloTabla<Evento> modeloEventos = new ModeloTabla<>(
            new String[]{"Min", "Evento", "Detalle", "Jugador", "Anulado"},
            e -> e.getMinuto(),
            e -> e.getClass().getSimpleName(),
            PanelPartidos::detalleEvento,
            e -> e.getJugadorInvolucrado() != null ? e.getJugadorInvolucrado().getApellido() : "",
            e -> e.estaAnulado() ? "ANULADO" : "");

    private final JTable tablaPartidos = UtilSwing.tabla(modeloPartidos);
    private final JTable tablaEventos = UtilSwing.tabla(modeloEventos);
    private final JLabel marcador = new JLabel("Ningún partido seleccionado", SwingConstants.CENTER);
    private final JTextArea detalle = new JTextArea(8, 30);
    private boolean refrescando;

    public PanelPartidos(ControladorPartidos controlador) {
        this.controlador = controlador;

        marcador.setFont(marcador.getFont().deriveFont(Font.BOLD, 20f));
        marcador.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        detalle.setEditable(false);
        detalle.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JPanel derecha = new JPanel(new BorderLayout(5, 5));
        derecha.add(marcador, BorderLayout.NORTH);
        JSplitPane info = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(detalle), new JScrollPane(tablaEventos));
        info.setResizeWeight(0.4);
        derecha.add(info, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(tablaPartidos), derecha);
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);

        tablaPartidos.getSelectionModel().addListSelectionListener(e -> {
            if (!refrescando && !e.getValueIsAdjusting()) {
                controlador.setPartidoActual(UtilSwing.seleccionado(tablaPartidos, modeloPartidos));
                mostrarDetalle();
            }
        });

        JPanel acciones = new JPanel(new GridLayout(2, 1, 5, 5));
        acciones.add(UtilSwing.botonera(7,
                UtilSwing.boton("Asignar estadio", e -> accion(this::asignarEstadio)),
                UtilSwing.boton("Asignar terna", e -> accion(this::asignarTerna)),
                UtilSwing.boton("Reprogramar", e -> accion(this::reprogramar)),
                UtilSwing.boton("Preparar nómina", e -> accion(this::prepararNomina)),
                UtilSwing.boton("Cargar titulares", e -> accion(this::cargarTitulares)),
                UtilSwing.boton("Iniciar", e -> accion(this::iniciar)),
                UtilSwing.boton("Finalizar", e -> accion(this::finalizar))));
        JPanel eventos = UtilSwing.botonera(7,
                UtilSwing.boton("Gol", e -> accion(this::gol)),
                UtilSwing.boton("Tarjeta", e -> accion(this::tarjeta)),
                UtilSwing.boton("Remate", e -> accion(this::remate)),
                UtilSwing.boton("Falta", e -> accion(this::falta)),
                UtilSwing.boton("Cambio", e -> accion(this::cambio)),
                UtilSwing.boton("Anular evento", e -> accion(this::anularEvento)),
                UtilSwing.boton("Suspender", e -> accion(this::suspender)));
        eventos.setBorder(BorderFactory.createTitledBorder("Eventos del partido en vivo"));
        acciones.add(eventos);
        add(acciones, BorderLayout.SOUTH);
        refrescar();
    }

    @Override
    public void refrescar() {
        refrescando = true;
        try {
            List<Partido> partidos = controlador.listarPartidos();
            modeloPartidos.setElementos(partidos);
            Partido actual = controlador.getPartidoActual();
            int fila = actual == null ? -1 : partidos.indexOf(actual);
            if (fila >= 0) {
                int vista = tablaPartidos.convertRowIndexToView(fila);
                tablaPartidos.setRowSelectionInterval(vista, vista);
                tablaPartidos.scrollRectToVisible(tablaPartidos.getCellRect(vista, 0, true));
            }
        } finally {
            refrescando = false;
        }
        mostrarDetalle();
    }

    private void mostrarDetalle() {
        Partido partido = controlador.getPartidoActual();
        if (partido == null) {
            marcador.setText("Ningún partido seleccionado");
            detalle.setText("Seleccioná un partido de la lista.\n\nOrden típico: asignar estadio y terna → preparar nómina →"
                    + "\ncargar titulares → iniciar → registrar eventos → finalizar.");
            modeloEventos.setElementos(List.of());
            return;
        }
        marcador.setText(VistaPartidos.marcador(partido) + "   [" + partido.getEstado() + "]");
        StringBuilder sb = new StringBuilder();
        sb.append("Torneo: ").append(partido.getTorneo().getNombre()).append('\n');
        sb.append("Fecha: ").append(partido.getFechaHora().format(Consola.FORMATO_FECHA_HORA)).append('\n');
        sb.append("Estadio: ").append(partido.getEstadio() != null ? partido.getEstadio().getNombre() : "sin asignar").append('\n');
        sb.append("Terna: ").append(partido.getTerna() == null ? "sin asignar" : nombres(partido.getTerna().getArbitros())).append('\n');
        sb.append("Nómina: ").append(partido.getClubLocal().getNombre()).append(' ').append(partido.getNominaLocal().size())
                .append(" - ").append(partido.getClubVisitante().getNombre()).append(' ')
                .append(partido.getNominaVisitante().size()).append(" jugadores\n");
        sb.append("En cancha: ").append(partido.getJugadoresEnCancha().size()).append(" jugadores\n");
        sb.append("Cambios: ").append(partido.getClubLocal().getNombre()).append(' ')
                .append(partido.getCambiosRealizados(partido.getClubLocal())).append(" - ")
                .append(partido.getClubVisitante().getNombre()).append(' ')
                .append(partido.getCambiosRealizados(partido.getClubVisitante())).append('\n');
        sb.append("Expulsados: ");
        List<String> expulsados = new ArrayList<>();
        for (Jugador j : partido.getJugadoresExpulsados()) {
            expulsados.add(j.getApellido());
        }
        sb.append(expulsados.isEmpty() ? "ninguno" : String.join(", ", expulsados));
        detalle.setText(sb.toString());
        detalle.setCaretPosition(0);
        modeloEventos.setElementos(partido.getEventos());
    }

    private static String nombres(List<Arbitro> arbitros) {
        List<String> nombres = new ArrayList<>();
        for (Arbitro arbitro : arbitros) {
            nombres.add(arbitro.getApellido());
        }
        return String.join(", ", nombres);
    }


    private Partido exigirPartido() {
        Partido partido = controlador.getPartidoActual();
        if (partido == null) {
            throw new IllegalStateException("Primero seleccioná un partido de la lista.");
        }
        return partido;
    }

    private void asignarEstadio() {
        exigirPartido();
        var estadio = UtilSwing.elegir(this, "Estadio", controlador.listarEstadios(), VistaClubes::describirEstadio);
        if (estadio != null) {
            controlador.asignarEstadio(estadio);
            UtilSwing.info(this, "Estadio asignado.");
        }
    }

    private void asignarTerna() {
        exigirPartido();
        List<Arbitro> arbitros = controlador.listarArbitros();
        Formulario f = new Formulario()
                .combo("Árbitro principal", arbitros, VistaPersonas::describirArbitro)
                .combo("Asistente 1", arbitros, VistaPersonas::describirArbitro)
                .combo("Asistente 2", arbitros, VistaPersonas::describirArbitro);
        if (f.mostrar(this, "Asignar terna arbitral")) {
            controlador.asignarTerna(f.getSeleccion("Árbitro principal"), f.getSeleccion("Asistente 1"),
                    f.getSeleccion("Asistente 2"));
            UtilSwing.info(this, "Terna asignada.");
        }
    }

    private void reprogramar() {
        exigirPartido();
        Formulario f = new Formulario().fechaHora("Nueva fecha y hora");
        if (f.mostrar(this, "Reprogramar partido")) {
            controlador.reprogramar(f.getFechaHora("Nueva fecha y hora"));
            UtilSwing.info(this, "Partido reprogramado.");
        }
    }

    private void prepararNomina() {
        exigirPartido();
        controlador.prepararNomina();
        Partido partido = controlador.getPartidoActual();
        UtilSwing.info(this, "Nómina local: " + partido.getNominaLocal().size() + " jugadores.\nNómina visitante: "
                + partido.getNominaVisitante().size() + " jugadores.\n(Los suspendidos quedan afuera.)");
    }

    private void cargarTitulares() {
        Partido partido = exigirPartido();
        List<Jugador> locales = UtilSwing.elegirVarios(this, "Titulares de " + partido.getClubLocal().getNombre(),
                partido.getNominaLocal(), VistaPersonas::describirJugador, 11);
        List<Jugador> visitantes = locales == null ? null
                : UtilSwing.elegirVarios(this, "Titulares de " + partido.getClubVisitante().getNombre(),
                partido.getNominaVisitante(), VistaPersonas::describirJugador, 11);
        if (visitantes != null) {
            controlador.cargarTitulares(locales, visitantes);
            UtilSwing.info(this, "Titulares cargados.");
        }
    }

    private void iniciar() {
        exigirPartido();
        controlador.iniciarPartido();
        UtilSwing.info(this, "El partido comenzó.");
    }

    private void suspender() {
        exigirPartido();
        if (UtilSwing.confirmar(this, "¿Suspender el partido?")) {
            controlador.suspenderPartido();
            UtilSwing.info(this, "Partido suspendido.");
        }
    }

    private void finalizar() {
        exigirPartido();
        if (!UtilSwing.confirmar(this, "¿Finalizar el partido?")) {
            return;
        }
        controlador.finalizarPartido();
        Partido partido = controlador.getPartidoActual();
        String mensaje = "Final: " + VistaPartidos.marcador(partido);
        if (partido.getFallosDeObservadores() > 0) {
            mensaje += "\n(hubo " + partido.getFallosDeObservadores() + " fallos al notificar; el partido no se vio afectado)";
        }
        UtilSwing.info(this, mensaje);
    }


    private Formulario formularioEvento(String jugadorEtiqueta) {
        Partido partido = exigirPartido();
        return new Formulario()
                .combo(jugadorEtiqueta, partido.getJugadoresEnCancha(), PanelPartidos::describirEnCancha)
                .entero("Minuto (0-" + MINUTO_MAXIMO + ")");
    }

    private String minuto() {
        return "Minuto (0-" + MINUTO_MAXIMO + ")";
    }

    private void gol() {
        Formulario f = formularioEvento("Jugador").combo("Tipo de gol", TipoGol.class);
        if (f.mostrar(this, "Registrar gol")) {
            controlador.registrarGol(f.getSeleccion("Jugador"), f.getEntero(minuto()), f.getSeleccion("Tipo de gol"));
        }
    }

    private void tarjeta() {
        Formulario f = formularioEvento("Jugador").combo("Color", ColorTarjeta.class);
        if (f.mostrar(this, "Registrar tarjeta")) {
            controlador.registrarTarjeta(f.getSeleccion("Jugador"), f.getEntero(minuto()), f.getSeleccion("Color"));
        }
    }

    private void remate() {
        Formulario f = formularioEvento("Jugador").combo("Zona del remate", ZonaRemate.class);
        if (f.mostrar(this, "Registrar remate")) {
            controlador.registrarRemate(f.getSeleccion("Jugador"), f.getEntero(minuto()), f.getSeleccion("Zona del remate"));
        }
    }

    private void falta() {
        Formulario f = formularioEvento("Jugador");
        if (f.mostrar(this, "Registrar falta")) {
            controlador.registrarFalta(f.getSeleccion("Jugador"), f.getEntero(minuto()));
        }
    }

    private void cambio() {
        Partido partido = exigirPartido();
        List<Jugador> banco = new ArrayList<>(partido.getNominaLocal());
        banco.addAll(partido.getNominaVisitante());
        banco.removeAll(partido.getJugadoresEnCancha());
        Formulario f = formularioEvento("Jugador que sale")
                .combo("Jugador que entra", banco, PanelPartidos::describirEnCancha);
        if (f.mostrar(this, "Registrar cambio")) {
            controlador.registrarCambio(f.getSeleccion("Jugador que sale"), f.getSeleccion("Jugador que entra"),
                    f.getEntero(minuto()));
        }
    }

    private void anularEvento() {
        Partido partido = exigirPartido();
        Evento seleccionado = UtilSwing.seleccionado(tablaEventos, modeloEventos);
        Formulario f = new Formulario();
        if (seleccionado == null) {
            f.combo("Evento a anular", partido.getEventos(), VistaPartidos::describirEvento);
        }
        f.entero("Minuto de la anulación (0-" + MINUTO_MAXIMO + ")");
        String titulo = seleccionado == null ? "Anular evento" : "Anular: " + VistaPartidos.describirEvento(seleccionado);
        if (f.mostrar(this, titulo)) {
            Evento evento = seleccionado != null ? seleccionado : f.getSeleccion("Evento a anular");
            controlador.anularEvento(evento, f.getEntero("Minuto de la anulación (0-" + MINUTO_MAXIMO + ")"));
            UtilSwing.info(this, "Evento anulado. Marcador: " + VistaPartidos.marcador(partido));
        }
    }

    private static Object detalleEvento(Evento evento) {
        if (evento instanceof Gol gol) {
            return gol.getTipo();
        }
        if (evento instanceof Tarjeta tarjeta) {
            return tarjeta.getColor();
        }
        if (evento instanceof Remate remate) {
            return remate.getZona() + " (xG " + remate.getZona().getXg() + ")";
        }
        if (evento instanceof Cambio cambio) {
            return "sale " + cambio.getJugadorSale().getApellido() + ", entra " + cambio.getJugadorEntra().getApellido();
        }
        if (evento instanceof Anulacion anulacion) {
            return "anula: " + VistaPartidos.describirEvento(anulacion.getEventoAnulado());
        }
        return "";
    }

    private static String describirEnCancha(Jugador jugador) {
        return "#" + jugador.getNumeroCamiseta() + " " + jugador.getApellido() + ", " + jugador.getNombre()
                + " (" + (jugador.getClubActual() != null ? jugador.getClubActual().getNombre() : "sin club") + ")";
    }
}
