package com.tppoo.Vista;

import com.tppoo.Controlador.ControladorClubes;
import com.tppoo.Modelo.Club.Club;
import com.tppoo.Modelo.Club.Estadio;
import com.tppoo.Modelo.Club.Patrocinio;
import com.tppoo.Modelo.Club.Sponsor;
import com.tppoo.Modelo.Persona.Entrenador;
import com.tppoo.Modelo.Persona.Jugador;
import com.tppoo.Vista.UtilSwing.ModeloTabla;

import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Font;

public class PanelClubes extends PanelBase {
    private final ControladorClubes controlador;

    private final ModeloTabla<Club> modeloClubes = new ModeloTabla<>(
            new String[]{"Club", "Fundación", "Sede", "Estadio local", "Jugadores"},
            c -> c.getNombre(),
            c -> c.getFechaFundacion().format(Consola.FORMATO_FECHA),
            c -> c.getSedeSocial(),
            c -> c.getEstadioLocal() != null ? c.getEstadioLocal().getNombre() : "sin asignar",
            c -> c.getJugadores().size());
    private final ModeloTabla<Estadio> modeloEstadios = new ModeloTabla<>(
            new String[]{"Estadio", "Capacidad", "Dirección", "Ciudad", "Provincia", "Condiciones"},
            e -> e.getNombre(),
            e -> e.getCapacidad(),
            e -> e.getCalle() + " " + e.getNumero(),
            e -> e.getCiudad(),
            e -> e.getProvincia(),
            e -> String.join(", ", e.getCondicionesHabituales()));
    private final ModeloTabla<Sponsor> modeloSponsors = new ModeloTabla<>(
            new String[]{"Nombre", "Marca"},
            s -> s.getNombre(),
            s -> s.getMarca());

    private final JTable tablaClubes = UtilSwing.tabla(modeloClubes);
    private final JTable tablaEstadios = UtilSwing.tabla(modeloEstadios);
    private final JTable tablaSponsors = UtilSwing.tabla(modeloSponsors);
    private final JTextArea detalle = new JTextArea();

    public PanelClubes(ControladorClubes controlador) {
        this.controlador = controlador;

        detalle.setEditable(false);
        detalle.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JSplitPane clubes = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(tablaClubes), new JScrollPane(detalle));
        clubes.setResizeWeight(0.55);
        tablaClubes.getSelectionModel().addListSelectionListener(e -> mostrarDetalle());

        JTabbedPane pestañas = new JTabbedPane();
        pestañas.addTab("Clubes", clubes);
        pestañas.addTab("Estadios", new JScrollPane(tablaEstadios));
        pestañas.addTab("Sponsors", new JScrollPane(tablaSponsors));
        add(pestañas, BorderLayout.CENTER);

        add(UtilSwing.botonera(5,
                UtilSwing.boton("Nuevo club", e -> accion(this::altaClub)),
                UtilSwing.boton("Nuevo estadio", e -> accion(this::altaEstadio)),
                UtilSwing.boton("Nuevo sponsor", e -> accion(this::altaSponsor)),
                UtilSwing.boton("Asignar estadio local", e -> accion(this::asignarEstadio)),
                UtilSwing.boton("Agregar condición a estadio", e -> accion(this::agregarCondicion)),
                UtilSwing.boton("Contratar jugador", e -> accion(this::contratar)),
                UtilSwing.boton("Rescindir contrato", e -> accion(this::rescindir)),
                UtilSwing.boton("Transferir jugador", e -> accion(this::transferir)),
                UtilSwing.boton("Asignar entrenador", e -> accion(this::asignarEntrenador)),
                UtilSwing.boton("Patrocinar club", e -> accion(this::patrocinar))),
                BorderLayout.SOUTH);
        refrescar();
    }

    @Override
    public void refrescar() {
        Club seleccionado = UtilSwing.seleccionado(tablaClubes, modeloClubes);
        modeloClubes.setElementos(controlador.listarClubes());
        modeloEstadios.setElementos(controlador.listarEstadios());
        modeloSponsors.setElementos(controlador.listarSponsors());
        if (seleccionado != null) {
            int fila = controlador.listarClubes().indexOf(seleccionado);
            if (fila >= 0) {
                int vista = tablaClubes.convertRowIndexToView(fila);
                tablaClubes.setRowSelectionInterval(vista, vista);
            }
        }
        mostrarDetalle();
    }

    private void mostrarDetalle() {
        Club club = UtilSwing.seleccionado(tablaClubes, modeloClubes);
        if (club == null) {
            detalle.setText("Seleccioná un club para ver su detalle.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(club.getNombre()).append("\n\n");
        sb.append("Fundado: ").append(club.getFechaFundacion().format(Consola.FORMATO_FECHA))
                .append("\nSede: ").append(club.getSedeSocial()).append('\n');
        sb.append("Estadio local: ").append(club.getEstadioLocal() != null ? club.getEstadioLocal().getNombre() : "sin asignar").append('\n');
        Sponsor principal = club.obtenerSponsorPrincipal();
        sb.append("Sponsor principal: ").append(principal != null ? principal.getNombre() : "ninguno vigente").append("\n\n");
        sb.append("Plantel (").append(club.getJugadores().size()).append("):\n");
        for (Jugador j : club.getJugadores()) {
            sb.append("  - ").append(VistaPersonas.describirJugador(j)).append('\n');
        }
        sb.append("\nCuerpo técnico:\n");
        for (Entrenador en : club.getEntrenadores()) {
            sb.append("  - ").append(VistaPersonas.describirEntrenador(en)).append('\n');
        }
        sb.append("\nPatrocinios:\n");
        for (Patrocinio p : club.getPatrocinios()) {
            sb.append("  - ").append(p.getSponsor().getNombre()).append(" - $").append(p.getMonto()).append('\n');
        }
        detalle.setText(sb.toString());
        detalle.setCaretPosition(0);
    }

    private void altaClub() {
        Formulario f = new Formulario().texto("Nombre").fecha("Fecha de fundación").texto("Sede social");
        if (f.mostrar(this, "Nuevo club")) {
            Club club = controlador.crearClub(f.getTexto("Nombre"), f.getFecha("Fecha de fundación"), f.getTexto("Sede social"));
            UtilSwing.info(this, "Club creado: " + club.getNombre());
        }
    }

    private void altaEstadio() {
        Formulario f = new Formulario().texto("Nombre").entero("Capacidad").texto("Calle").entero("Número")
                .texto("Ciudad").texto("Provincia");
        if (f.mostrar(this, "Nuevo estadio")) {
            Estadio estadio = controlador.crearEstadio(f.getTexto("Nombre"), f.getEntero("Capacidad"), f.getTexto("Calle"),
                    f.getEntero("Número"), f.getTexto("Ciudad"), f.getTexto("Provincia"));
            UtilSwing.info(this, "Estadio creado: " + VistaClubes.describirEstadio(estadio));
        }
    }

    private void altaSponsor() {
        Formulario f = new Formulario().texto("Nombre").texto("Marca").textoOpcional("Logo (archivo o url)");
        if (f.mostrar(this, "Nuevo sponsor")) {
            Sponsor sponsor = controlador.crearSponsor(f.getTexto("Nombre"), f.getTexto("Marca"), f.getTexto("Logo (archivo o url)"));
            UtilSwing.info(this, "Sponsor creado: " + VistaClubes.describirSponsor(sponsor));
        }
    }

    private void asignarEstadio() {
        Formulario f = new Formulario()
                .combo("Club", controlador.listarClubes(), Club::getNombre)
                .combo("Estadio", controlador.listarEstadios(), VistaClubes::describirEstadio);
        if (f.mostrar(this, "Asignar estadio local")) {
            Club club = f.getSeleccion("Club");
            Estadio estadio = f.getSeleccion("Estadio");
            controlador.asignarEstadioLocal(club, estadio);
            UtilSwing.info(this, club.getNombre() + " ahora juega de local en " + estadio.getNombre());
        }
    }

    private void agregarCondicion() {
        Formulario f = new Formulario()
                .combo("Estadio", controlador.listarEstadios(), VistaClubes::describirEstadio)
                .texto("Condición (ej: césped sintético)");
        if (f.mostrar(this, "Agregar condición habitual")) {
            controlador.agregarCondicion(f.getSeleccion("Estadio"), f.getTexto("Condición (ej: césped sintético)"));
            UtilSwing.info(this, "Condición agregada.");
        }
    }

    private void contratar() {
        Formulario f = new Formulario()
                .combo("Club", controlador.listarClubes(), Club::getNombre)
                .combo("Jugador", controlador.listarJugadores(), VistaPersonas::describirJugador)
                .fecha("Inicio del contrato").fecha("Fin del contrato");
        if (f.mostrar(this, "Contratar jugador")) {
            Club club = f.getSeleccion("Club");
            Jugador jugador = f.getSeleccion("Jugador");
            controlador.contratarJugador(club, jugador, f.getFecha("Inicio del contrato"), f.getFecha("Fin del contrato"));
            UtilSwing.info(this, jugador.getApellido() + " fue contratado por " + club.getNombre());
        }
    }

    private void rescindir() {
        Club club = elegirClub();
        if (club == null) {
            return;
        }
        Formulario f = new Formulario()
                .combo("Jugador del plantel", club.getJugadores(), VistaPersonas::nombreCompleto)
                .fecha("Fecha de rescisión");
        if (f.mostrar(this, "Rescindir contrato - " + club.getNombre())) {
            controlador.rescindirContrato(club, f.getSeleccion("Jugador del plantel"), f.getFecha("Fecha de rescisión"));
            UtilSwing.info(this, "Contrato rescindido.");
        }
    }

    private void transferir() {
        Club origen = elegirClub();
        if (origen == null) {
            return;
        }
        Formulario f = new Formulario()
                .combo("Jugador a transferir", origen.getJugadores(), VistaPersonas::nombreCompleto)
                .combo("Club destino", controlador.listarClubes(), Club::getNombre)
                .fecha("Fecha de la transferencia").fecha("Fin del nuevo contrato");
        if (f.mostrar(this, "Transferir jugador desde " + origen.getNombre())) {
            Jugador jugador = f.getSeleccion("Jugador a transferir");
            Club destino = f.getSeleccion("Club destino");
            controlador.transferirJugador(origen, jugador, destino, f.getFecha("Fecha de la transferencia"),
                    f.getFecha("Fin del nuevo contrato"));
            UtilSwing.info(this, jugador.getApellido() + " pasó de " + origen.getNombre() + " a " + destino.getNombre());
        }
    }

    private void asignarEntrenador() {
        Formulario f = new Formulario()
                .combo("Club", controlador.listarClubes(), Club::getNombre)
                .combo("Entrenador", controlador.listarEntrenadores(), VistaPersonas::describirEntrenador);
        if (f.mostrar(this, "Asignar entrenador")) {
            Club club = f.getSeleccion("Club");
            controlador.agregarEntrenador(club, f.getSeleccion("Entrenador"));
            UtilSwing.info(this, "Entrenador asignado a " + club.getNombre());
        }
    }

    private void patrocinar() {
        Formulario f = new Formulario()
                .combo("Club", controlador.listarClubes(), Club::getNombre)
                .combo("Sponsor", controlador.listarSponsors(), VistaClubes::describirSponsor)
                .decimal("Monto").fecha("Inicio del patrocinio").fecha("Fin del patrocinio")
                .check("¿Es sponsor principal?");
        if (f.mostrar(this, "Patrocinar club")) {
            controlador.patrocinarClub(f.getSeleccion("Club"), f.getSeleccion("Sponsor"), f.getDecimal("Monto"),
                    f.getFecha("Inicio del patrocinio"), f.getFecha("Fin del patrocinio"), f.getCheck("¿Es sponsor principal?"));
            UtilSwing.info(this, "Patrocinio registrado.");
        }
    }

    /** Usa el club seleccionado en la tabla; si no hay, lo pide. */
    private Club elegirClub() {
        Club club = UtilSwing.seleccionado(tablaClubes, modeloClubes);
        return club != null ? club : UtilSwing.elegir(this, "Club", controlador.listarClubes(), Club::getNombre);
    }
}
