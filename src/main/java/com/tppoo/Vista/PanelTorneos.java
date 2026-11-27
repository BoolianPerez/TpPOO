package com.tppoo.Vista;

import com.tppoo.Controlador.ControladorTorneos;
import com.tppoo.Modelo.Club.Club;
import com.tppoo.Modelo.Club.Patrocinio;
import com.tppoo.Modelo.Partido.Partido;
import com.tppoo.Modelo.Partido.TernaArbitral;
import com.tppoo.Modelo.Persona.Arbitro;
import com.tppoo.Modelo.Persona.Jugador;
import com.tppoo.Modelo.Torneo.InscripcionClub;
import com.tppoo.Modelo.Torneo.Sancion;
import com.tppoo.Modelo.Torneo.Torneo;
import com.tppoo.Vista.UtilSwing.ModeloTabla;

import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Font;
import java.util.List;

public class PanelTorneos extends PanelBase {
    private final ControladorTorneos controlador;

    private final ModeloTabla<Torneo> modeloTorneos = new ModeloTabla<>(
            new String[]{"Torneo", "Estado", "Inicio", "Fin", "Internacional", "Clubes", "Partidos"},
            t -> t.getNombre(),
            t -> t.getEstado(),
            t -> t.getFechaInicio().format(Consola.FORMATO_FECHA),
            t -> t.getFechaFin().format(Consola.FORMATO_FECHA),
            t -> t.isInternacional(),
            t -> t.getClubes().size(),
            t -> t.getPartidos().size());
    private final ModeloTabla<Partido> modeloPartidos = new ModeloTabla<>(
            new String[]{"Fecha y hora", "Local", "Goles L", "Goles V", "Visitante", "Estadio", "Estado"},
            p -> p.getFechaHora().format(Consola.FORMATO_FECHA_HORA),
            p -> p.getClubLocal().getNombre(),
            p -> p.getMarcadorLocal(),
            p -> p.getMarcadorVisitante(),
            p -> p.getClubVisitante().getNombre(),
            p -> p.getEstadio() != null ? p.getEstadio().getNombre() : "sin asignar",
            p -> p.getEstado());
    private final ModeloTabla<Sancion> modeloSanciones = new ModeloTabla<>(
            new String[]{"Jugador", "Partidos pendientes", "Motivo"},
            s -> VistaPersonas.nombreCompleto(s.getJugador()),
            s -> s.getPartidosPendientes(),
            s -> s.getMotivo());

    private final JTable tablaTorneos = UtilSwing.tabla(modeloTorneos);
    private final JTextArea detalle = new JTextArea();

    public PanelTorneos(ControladorTorneos controlador) {
        this.controlador = controlador;

        detalle.setEditable(false);
        detalle.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JTabbedPane info = new JTabbedPane();
        info.addTab("Detalle", new JScrollPane(detalle));
        info.addTab("Partidos", new JScrollPane(UtilSwing.tabla(modeloPartidos)));
        info.addTab("Sanciones", new JScrollPane(UtilSwing.tabla(modeloSanciones)));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tablaTorneos), info);
        split.setResizeWeight(0.35);
        add(split, BorderLayout.CENTER);
        tablaTorneos.getSelectionModel().addListSelectionListener(e -> mostrarDetalle());

        add(UtilSwing.botonera(5,
                UtilSwing.boton("Nuevo torneo", e -> accion(this::altaTorneo)),
                UtilSwing.boton("Inscribir club", e -> accion(this::inscribirClub)),
                UtilSwing.boton("Inscribir jugador", e -> accion(this::inscribirJugador)),
                UtilSwing.boton("Inscribir plantel completo", e -> accion(this::inscribirPlantel)),
                UtilSwing.boton("Quitar jugador", e -> accion(this::quitarJugador)),
                UtilSwing.boton("Avanzar estado", e -> accion(this::avanzarEstado)),
                UtilSwing.boton("Generar fixture", e -> accion(this::generarFixture)),
                UtilSwing.boton("Programar partido", e -> accion(this::programarPartido)),
                UtilSwing.boton("Patrocinar torneo", e -> accion(this::patrocinar)),
                UtilSwing.boton("Sancionar jugador", e -> accion(this::sancionar))),
                BorderLayout.SOUTH);
        refrescar();
    }

    @Override
    public void refrescar() {
        Torneo seleccionado = UtilSwing.seleccionado(tablaTorneos, modeloTorneos);
        modeloTorneos.setElementos(controlador.listarTorneos());
        if (seleccionado != null) {
            int fila = controlador.listarTorneos().indexOf(seleccionado);
            if (fila >= 0) {
                int vista = tablaTorneos.convertRowIndexToView(fila);
                tablaTorneos.setRowSelectionInterval(vista, vista);
            }
        }
        mostrarDetalle();
    }

    private void mostrarDetalle() {
        Torneo torneo = UtilSwing.seleccionado(tablaTorneos, modeloTorneos);
        if (torneo == null) {
            detalle.setText("Seleccioná un torneo para ver su detalle.");
            modeloPartidos.setElementos(List.of());
            modeloSanciones.setElementos(List.of());
            return;
        }
        StringBuilder sb = new StringBuilder(VistaTorneos.describirTorneo(torneo)).append("\n\nClubes inscriptos:\n");
        for (InscripcionClub i : torneo.getInscripciones()) {
            sb.append("  - ").append(i.getClub().getNombre()).append(" - ").append(i.getJugadores().size())
                    .append(" jugadores").append(i.plantelValido() ? "" : " (plantel incompleto)").append('\n');
        }
        sb.append("\nPatrocinios:\n");
        for (Patrocinio p : torneo.getPatrocinios()) {
            sb.append("  - ").append(p.getSponsor().getNombre()).append(" - $").append(p.getMonto()).append('\n');
        }
        detalle.setText(sb.toString());
        detalle.setCaretPosition(0);
        modeloPartidos.setElementos(controlador.listarPartidos(torneo));
        modeloSanciones.setElementos(controlador.listarSanciones(torneo));
    }

    private void altaTorneo() {
        Formulario f = new Formulario().texto("Nombre del torneo").fecha("Fecha de inicio").fecha("Fecha de fin")
                .check("Internacional");
        if (f.mostrar(this, "Nuevo torneo")) {
            Torneo torneo = controlador.crearTorneo(f.getTexto("Nombre del torneo"), f.getFecha("Fecha de inicio"),
                    f.getFecha("Fecha de fin"), f.getCheck("Internacional"));
            UtilSwing.info(this, "Torneo creado: " + VistaTorneos.describirTorneo(torneo));
        }
    }

    private void inscribirClub() {
        Torneo torneo = elegirTorneo();
        Club club = torneo == null ? null
                : UtilSwing.elegir(this, "Club a inscribir", controlador.listarClubes(), Club::getNombre);
        if (club != null) {
            controlador.inscribirClub(torneo, club);
            UtilSwing.info(this, club.getNombre() + " inscripto en " + torneo.getNombre());
        }
    }

    private void inscribirJugador() {
        Torneo torneo = elegirTorneo();
        Club club = torneo == null ? null : elegirClubInscripto(torneo);
        Jugador jugador = club == null ? null
                : UtilSwing.elegir(this, "Jugador del club", controlador.jugadoresDisponibles(club), VistaPersonas::describirJugador);
        if (jugador != null) {
            controlador.inscribirJugador(torneo, club, jugador);
            UtilSwing.info(this, "Jugador inscripto. Plantel "
                    + (controlador.plantelValido(torneo, club) ? "válido." : "todavía incompleto."));
        }
    }

    private void inscribirPlantel() {
        Torneo torneo = elegirTorneo();
        Club club = torneo == null ? null : elegirClubInscripto(torneo);
        if (club == null) {
            return;
        }
        List<Jugador> yaInscriptos = torneo.buscarInscripcion(club).getJugadores();
        int agregados = 0;
        StringBuilder errores = new StringBuilder();
        for (Jugador jugador : controlador.jugadoresDisponibles(club)) {
            if (yaInscriptos.contains(jugador)) {
                continue;
            }
            try {
                controlador.inscribirJugador(torneo, club, jugador);
                agregados++;
            } catch (RuntimeException e) {
                errores.append("\n - ").append(jugador.getApellido()).append(": ").append(e.getMessage());
            }
        }
        UtilSwing.info(this, agregados + " jugador(es) inscriptos. Plantel "
                + (controlador.plantelValido(torneo, club) ? "válido." : "todavía incompleto.")
                + (errores.length() > 0 ? "\nNo se pudieron inscribir:" + errores : ""));
    }

    private void quitarJugador() {
        Torneo torneo = elegirTorneo();
        Club club = torneo == null ? null : elegirClubInscripto(torneo);
        Jugador jugador = club == null ? null
                : UtilSwing.elegir(this, "Jugador inscripto", torneo.buscarInscripcion(club).getJugadores(),
                VistaPersonas::describirJugador);
        if (jugador != null) {
            controlador.quitarJugador(torneo, club, jugador);
            UtilSwing.info(this, "Jugador quitado de la inscripción.");
        }
    }

    private void avanzarEstado() {
        Torneo torneo = elegirTorneo();
        if (torneo != null && UtilSwing.confirmar(this, "¿Avanzar el estado de " + torneo.getNombre()
                + " (actual: " + torneo.getEstado() + ")?")) {
            controlador.avanzarEstado(torneo);
            UtilSwing.info(this, "Estado actual: " + torneo.getEstado());
        }
    }

    private void generarFixture() {
        Torneo torneo = elegirTorneo();
        if (torneo != null) {
            controlador.generarFixture(torneo);
            UtilSwing.info(this, "Fixture generado: " + torneo.getPartidos().size() + " partidos.");
        }
    }

    private void programarPartido() {
        Torneo torneo = elegirTorneo();
        if (torneo == null) {
            return;
        }
        List<Arbitro> arbitros = controlador.listarArbitros();
        Formulario f = new Formulario()
                .combo("Club local", torneo.getClubes(), Club::getNombre)
                .combo("Club visitante", torneo.getClubes(), Club::getNombre)
                .combo("Estadio", controlador.listarEstadios(), VistaClubes::describirEstadio)
                .fechaHora("Fecha y hora")
                .combo("Árbitro principal", arbitros, VistaPersonas::describirArbitro)
                .combo("Asistente 1", arbitros, VistaPersonas::describirArbitro)
                .combo("Asistente 2", arbitros, VistaPersonas::describirArbitro);
        if (f.mostrar(this, "Programar partido - " + torneo.getNombre())) {
            TernaArbitral terna = controlador.crearTerna(f.getSeleccion("Árbitro principal"),
                    f.getSeleccion("Asistente 1"), f.getSeleccion("Asistente 2"));
            Partido partido = controlador.programarPartido(torneo, f.getSeleccion("Club local"),
                    f.getSeleccion("Club visitante"), f.getFechaHora("Fecha y hora"), f.getSeleccion("Estadio"), terna);
            UtilSwing.info(this, "Partido programado: " + VistaPartidos.describirPartido(partido));
        }
    }

    private void patrocinar() {
        Torneo torneo = elegirTorneo();
        if (torneo == null) {
            return;
        }
        Formulario f = new Formulario()
                .combo("Sponsor", controlador.listarSponsors(), VistaClubes::describirSponsor)
                .decimal("Monto").fecha("Inicio del patrocinio").fecha("Fin del patrocinio");
        if (f.mostrar(this, "Patrocinar " + torneo.getNombre())) {
            controlador.patrocinarTorneo(torneo, f.getSeleccion("Sponsor"), f.getDecimal("Monto"),
                    f.getFecha("Inicio del patrocinio"), f.getFecha("Fin del patrocinio"));
            UtilSwing.info(this, "Patrocinio registrado.");
        }
    }

    private void sancionar() {
        Torneo torneo = elegirTorneo();
        Club club = torneo == null ? null : elegirClubInscripto(torneo);
        if (club == null) {
            return;
        }
        Formulario f = new Formulario()
                .combo("Jugador", torneo.buscarInscripcion(club).getJugadores(), VistaPersonas::describirJugador)
                .entero("Partidos de suspensión").texto("Motivo");
        if (f.mostrar(this, "Sancionar jugador")) {
            controlador.sancionar(torneo, f.getSeleccion("Jugador"), f.getEntero("Partidos de suspensión"), f.getTexto("Motivo"));
            UtilSwing.info(this, "Sanción registrada.");
        }
    }

    private Torneo elegirTorneo() {
        Torneo torneo = UtilSwing.seleccionado(tablaTorneos, modeloTorneos);
        return torneo != null ? torneo
                : UtilSwing.elegir(this, "Torneo", controlador.listarTorneos(), VistaTorneos::describirTorneo);
    }

    private Club elegirClubInscripto(Torneo torneo) {
        return UtilSwing.elegir(this, "Club inscripto", torneo.getClubes(), Club::getNombre);
    }
}
