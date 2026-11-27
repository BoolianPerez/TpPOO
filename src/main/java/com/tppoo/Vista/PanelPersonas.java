package com.tppoo.Vista;

import com.tppoo.Controlador.ControladorPersonas;
import com.tppoo.Modelo.Club.Club;
import com.tppoo.Modelo.Persona.Arbitro;
import com.tppoo.Modelo.Persona.CategoriaArbitro;
import com.tppoo.Modelo.Persona.Entrenador;
import com.tppoo.Modelo.Persona.EspecialidadEntrenador;
import com.tppoo.Modelo.Persona.Jugador;
import com.tppoo.Vista.UtilSwing.ModeloTabla;

import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import java.awt.BorderLayout;

public class PanelPersonas extends PanelBase {
    private final ControladorPersonas controlador;

    private final ModeloTabla<Jugador> modeloJugadores = new ModeloTabla<>(
            new String[]{"DNI", "Apellido", "Nombre", "Nacimiento", "Posición", "Camiseta", "Valor mercado", "Club", "Goles", "Tarjetas"},
            j -> j.getDni(),
            j -> j.getApellido(),
            j -> j.getNombre(),
            j -> j.getFechaNacimiento().format(Consola.FORMATO_FECHA),
            j -> j.getPosicion(),
            j -> j.getNumeroCamiseta(),
            j -> j.getValorMercado(),
            j -> j.getClubActual() != null ? j.getClubActual().getNombre() : "sin club",
            j -> j.getGoles(),
            j -> j.getTarjetas());
    private final ModeloTabla<Arbitro> modeloArbitros = new ModeloTabla<>(
            new String[]{"DNI", "Apellido", "Nombre", "Categoría", "Colegio", "Hincha de"},
            a -> a.getDni(),
            a -> a.getApellido(),
            a -> a.getNombre(),
            a -> a.getCategoria(),
            a -> a.getColegio(),
            a -> a.getClubHincha() != null ? a.getClubHincha().getNombre() : "-");
    private final ModeloTabla<Entrenador> modeloEntrenadores = new ModeloTabla<>(
            new String[]{"DNI", "Apellido", "Nombre", "Especialidad", "Licencia activa"},
            e -> e.getDni(),
            e -> e.getApellido(),
            e -> e.getNombre(),
            e -> e.getEspecialidad(),
            e -> e.validarLicencia());

    private final JTable tablaJugadores = UtilSwing.tabla(modeloJugadores);
    private final JTable tablaArbitros = UtilSwing.tabla(modeloArbitros);
    private final JTable tablaEntrenadores = UtilSwing.tabla(modeloEntrenadores);

    public PanelPersonas(ControladorPersonas controlador) {
        this.controlador = controlador;

        JTabbedPane pestañas = new JTabbedPane();
        pestañas.addTab("Jugadores", new JScrollPane(tablaJugadores));
        pestañas.addTab("Árbitros", new JScrollPane(tablaArbitros));
        pestañas.addTab("Entrenadores", new JScrollPane(tablaEntrenadores));
        add(pestañas, BorderLayout.CENTER);

        add(UtilSwing.botonera(5,
                UtilSwing.boton("Nuevo jugador", e -> accion(this::altaJugador)),
                UtilSwing.boton("Nuevo árbitro", e -> accion(this::altaArbitro)),
                UtilSwing.boton("Nuevo entrenador", e -> accion(this::altaEntrenador)),
                UtilSwing.boton("Actualizar valor de mercado", e -> accion(this::actualizarValor)),
                UtilSwing.boton("Activar/desactivar licencia", e -> accion(this::cambiarLicencia))),
                BorderLayout.SOUTH);
        refrescar();
    }

    @Override
    public void refrescar() {
        modeloJugadores.setElementos(controlador.listarJugadores());
        modeloArbitros.setElementos(controlador.listarArbitros());
        modeloEntrenadores.setElementos(controlador.listarEntrenadores());
    }

    private Formulario datosPersonales() {
        return new Formulario().texto("DNI").texto("Nombre").texto("Apellido").fecha("Fecha de nacimiento");
    }

    private void altaJugador() {
        Formulario f = datosPersonales().texto("Posición").entero("Número de camiseta").decimal("Valor de mercado");
        if (f.mostrar(this, "Nuevo jugador")) {
            Jugador jugador = controlador.crearJugador(f.getTexto("DNI"), f.getTexto("Nombre"), f.getTexto("Apellido"),
                    f.getFecha("Fecha de nacimiento"), f.getTexto("Posición"), f.getEntero("Número de camiseta"),
                    f.getDecimal("Valor de mercado"));
            UtilSwing.info(this, "Jugador creado: " + VistaPersonas.describirJugador(jugador));
        }
    }

    private void altaArbitro() {
        Formulario f = datosPersonales().texto("Colegio de árbitros")
                .combo("Categoría", CategoriaArbitro.class)
                .combo("Hincha de", controlador.listarClubes(), Club::getNombre, true);
        if (f.mostrar(this, "Nuevo árbitro")) {
            Arbitro arbitro = controlador.crearArbitro(f.getTexto("DNI"), f.getTexto("Nombre"), f.getTexto("Apellido"),
                    f.getFecha("Fecha de nacimiento"), f.getTexto("Colegio de árbitros"), f.getSeleccion("Categoría"),
                    f.getSeleccion("Hincha de"));
            UtilSwing.info(this, "Árbitro creado: " + VistaPersonas.describirArbitro(arbitro));
        }
    }

    private void altaEntrenador() {
        Formulario f = datosPersonales().texto("Número de licencia")
                .combo("Especialidad", EspecialidadEntrenador.class)
                .check("Licencia activa");
        if (f.mostrar(this, "Nuevo entrenador")) {
            Entrenador entrenador = controlador.crearEntrenador(f.getTexto("DNI"), f.getTexto("Nombre"), f.getTexto("Apellido"),
                    f.getFecha("Fecha de nacimiento"), f.getTexto("Número de licencia"), f.getSeleccion("Especialidad"),
                    f.getCheck("Licencia activa"));
            UtilSwing.info(this, "Entrenador creado: " + VistaPersonas.describirEntrenador(entrenador));
        }
    }

    private void actualizarValor() {
        Jugador seleccionado = UtilSwing.seleccionado(tablaJugadores, modeloJugadores);
        Jugador jugador = seleccionado != null ? seleccionado
                : UtilSwing.elegir(this, "Jugador", controlador.listarJugadores(), VistaPersonas::describirJugador);
        if (jugador == null) {
            return;
        }
        Formulario f = new Formulario().decimal("Nuevo valor de mercado");
        if (f.mostrar(this, "Valor de mercado - " + VistaPersonas.nombreCompleto(jugador))) {
            controlador.actualizarValorMercado(jugador, f.getDecimal("Nuevo valor de mercado"));
            UtilSwing.info(this, "Actualizado: " + VistaPersonas.describirJugador(jugador));
        }
    }

    private void cambiarLicencia() {
        Entrenador seleccionado = UtilSwing.seleccionado(tablaEntrenadores, modeloEntrenadores);
        Entrenador entrenador = seleccionado != null ? seleccionado
                : UtilSwing.elegir(this, "Entrenador", controlador.listarEntrenadores(), VistaPersonas::describirEntrenador);
        if (entrenador != null) {
            boolean activa = UtilSwing.confirmar(this, "¿La licencia de " + entrenador.getApellido() + " queda ACTIVA?\n"
                    + "(Sí = activa, No = inactiva)");
            controlador.actualizarLicencia(entrenador, activa);
            UtilSwing.info(this, "Actualizado: " + VistaPersonas.describirEntrenador(entrenador));
        }
    }
}
