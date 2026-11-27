package com.tppoo.Main;

import com.tppoo.Controlador.ControladorSistema;
import com.tppoo.persistencia.RepositorioArchivo;
import com.tppoo.Vista.Consola;
import com.tppoo.Vista.VentanaPrincipal;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;


public class Main {
    private static final String ARCHIVO_POR_DEFECTO = "liga_defensa.dat";

    public static void main(String[] args) {
        boolean modoConsola = false;
        String ruta = ARCHIVO_POR_DEFECTO;
        for (String arg : args) {
            if (arg.equalsIgnoreCase("--consola")) {
                modoConsola = true;
            } else {
                ruta = arg;
            }
        }
        Path archivo = Path.of(ruta);

        if (modoConsola) {
            Consola consola = new Consola(System.in, System.out);
            new ControladorSistema(new RepositorioArchivo(archivo), consola).iniciar();
            return;
        }

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignorada) {
                // si falla se usa el look & feel por defecto de Swing
            }
            new VentanaPrincipal(new ControladorSistema(new RepositorioArchivo(archivo))).iniciar();
        });
    }
}
