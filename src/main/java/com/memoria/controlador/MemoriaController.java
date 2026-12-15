package com.memoria.controlador;

import com.memoria.modelo.Bloque;
import com.memoria.modelo.EstadoBloque;
import com.memoria.modelo.EstadoPartida;
import com.memoria.modelo.JuegoMemoria;
import com.memoria.modelo.Nivel;
import com.memoria.persistencia.GestorPersistencia;
import com.memoria.persistencia.PersistenciaException;

import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controlador de la vista principal. Conecta la interfaz JavaFX con
 * {@link JuegoMemoria} y {@link GestorPersistencia}.
 */
public class MemoriaController implements Initializable {

    private static final String MENSAJE_PRIMER_BLOQUE = "Selecciona el primer bloque.";
    private static final String MENSAJE_SEGUNDO_BLOQUE = "Selecciona el segundo bloque.";
    private static final String MENSAJE_PAREJA_ENCONTRADA = "¡Pareja encontrada!";
    private static final String MENSAJE_NO_COINCIDEN = "Los símbolos no coinciden.";
    private static final String MENSAJE_GUARDADO = "Partida guardada correctamente.";
    private static final String MENSAJE_INICIO = "Pulsa «Nueva partida» para comenzar.";

    private final JuegoMemoria juego = new JuegoMemoria();
    private final GestorPersistencia gestorPersistencia = new GestorPersistencia();

    @FXML
    private ComboBox<String> comboNivel;
    @FXML
    private Button btnNuevaPartida;
    @FXML
    private Button btnGuardarPartida;
    @FXML
    private Button btnContinuarPartida;
    @FXML
    private Label lblResumen;
    @FXML
    private Label lblMensaje;
    @FXML
    private GridPane gridTablero;

    private PauseTransition pausaOcultar;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        comboNivel.getSelectionModel().select(Nivel.FACIL.getNombreVisible());
        comboNivel.valueProperty().addListener((obs, anterior, actual) -> {
            if (!juego.isPartidaActiva()) {
                actualizarResumen();
            }
        });

        // Pausa exacta de 1 segundo antes de ocultar una pareja fallida.
        pausaOcultar = new PauseTransition(Duration.seconds(1));
        pausaOcultar.setOnFinished(evento -> finalizarPausa());

        actualizarResumen();
        actualizarControles();
    }

    // ------------------------------------------------------------------
    // Acciones de los botones
    // ------------------------------------------------------------------

    @FXML
    private void nuevaPartida() {
        detenerPausa();
        juego.iniciarPartida(nivelSeleccionado());
        refrescarTablero();
        actualizarResumen();
        actualizarControles();
        mostrarMensaje(MENSAJE_PRIMER_BLOQUE, false);
    }

    @FXML
    private void guardarPartida() {
        if (!juego.puedeGuardar()) {
            actualizarControles();
            return;
        }
        try {
            EstadoPartida estado = juego.exportarEstado();
            gestorPersistencia.guardar(estado);
            mostrarMensaje(MENSAJE_GUARDADO, false);
        } catch (PersistenciaException | IllegalStateException e) {
            String detalle = e.getMessage() == null ? "error desconocido" : e.getMessage();
            mostrarMensaje("No se pudo guardar la partida: " + detalle, true);
        }
        actualizarControles();
    }

    @FXML
    private void continuarPartida() {
        EstadoPartida estado;
        try {
            estado = gestorPersistencia.cargar();
        } catch (PersistenciaException e) {
            String detalle = e.getMessage();
            if (detalle == null || detalle.isBlank()) {
                detalle = "No se pudo cargar la partida.";
            }
            mostrarMensaje(detalle, true);
            actualizarControles();
            return;
        }

        try {
            detenerPausa();
            juego.restaurarEstado(estado);
        } catch (IllegalArgumentException e) {
            String detalle = e.getMessage() == null ? "datos inconsistentes" : e.getMessage();
            mostrarMensaje("No se pudo cargar la partida: " + detalle, true);
            actualizarControles();
            return;
        }

        comboNivel.getSelectionModel().select(juego.getNivel().getNombreVisible());
        refrescarTablero();
        actualizarResumen();
        actualizarControles();

        if (juego.estaTerminado()) {
            mostrarMensaje(mensajeLogro(), false);
        } else {
            mostrarMensaje(MENSAJE_PRIMER_BLOQUE, false);
        }
    }

    // ------------------------------------------------------------------
    // Interaccion con el tablero
    // ------------------------------------------------------------------

    private void seleccionarBloque(int fila, int columna) {
        // Durante la pausa de 1 segundo se ignora cualquier clic adicional.
        if (pausaOcultar != null && pausaOcultar.getStatus() == Animation.Status.RUNNING) {
            return;
        }
        if (!juego.isPartidaActiva()) {
            mostrarMensaje(MENSAJE_INICIO, false);
            return;
        }
        if (juego.estaTerminado() || juego.isParejaFallidaPendiente()) {
            return;
        }

        int parejasAntes = juego.getParejasEncontradas();
        if (!juego.seleccionarBloque(fila, columna)) {
            return;
        }

        refrescarTablero();
        actualizarResumen();
        actualizarControles();

        if (juego.estaTerminado()) {
            mostrarMensaje(mensajeLogro(), false);
        } else if (juego.isParejaFallidaPendiente()) {
            mostrarMensaje(MENSAJE_NO_COINCIDEN, false);
            pausaOcultar.playFromStart();
        } else if (juego.getParejasEncontradas() > parejasAntes) {
            mostrarMensaje(MENSAJE_PAREJA_ENCONTRADA, false);
        } else {
            mostrarMensaje(MENSAJE_SEGUNDO_BLOQUE, false);
        }
    }

    private void finalizarPausa() {
        if (!juego.isParejaFallidaPendiente()) {
            return;
        }
        juego.ocultarParejaNoCoincidente();
        refrescarTablero();
        actualizarResumen();
        actualizarControles();

        if (juego.estaTerminado()) {
            mostrarMensaje(mensajeLogro(), false);
        } else if (juego.isPartidaActiva()) {
            mostrarMensaje(MENSAJE_PRIMER_BLOQUE, false);
        }
    }

    private void detenerPausa() {
        if (pausaOcultar != null) {
            pausaOcultar.stop();
        }
    }

    // ------------------------------------------------------------------
    // Actualizacion de la interfaz
    // ------------------------------------------------------------------

    private void refrescarTablero() {
        gridTablero.getChildren().clear();
        if (!juego.isPartidaActiva()) {
            return;
        }

        Nivel nivel = juego.getNivel();
        for (int fila = 0; fila < nivel.getFilas(); fila++) {
            for (int columna = 0; columna < nivel.getColumnas(); columna++) {
                Bloque bloque = juego.getBloque(fila, columna);
                gridTablero.add(crearBotonBloque(bloque), columna, fila);
            }
        }
    }

    private Button crearBotonBloque(Bloque bloque) {
        Button boton = new Button();
        boton.getStyleClass().add("bloque");
        boton.setFocusTraversable(false);

        switch (bloque.getEstado()) {
            case OCULTO:
                boton.setText("?");
                boton.getStyleClass().add("bloque-oculto");
                boton.setAccessibleText("Bloque oculto, fila " + (bloque.getFila() + 1)
                        + ", columna " + (bloque.getColumna() + 1));
                boton.setOnAction(e -> seleccionarBloque(bloque.getFila(), bloque.getColumna()));
                break;
            case VOLTEADO:
                boton.setText(bloque.getSimbolo());
                boton.getStyleClass().add("bloque-volteado");
                boton.setAccessibleText("Bloque volteado con símbolo " + bloque.getSimbolo());
                boton.setOnAction(e -> seleccionarBloque(bloque.getFila(), bloque.getColumna()));
                break;
            case EMPAREJADO:
                boton.setText(null);
                boton.getStyleClass().add("bloque-emparejado");
                boton.setGraphic(crearGraficoEmparejado(bloque.getSimbolo()));
                boton.setAccessibleText("Bloque emparejado con símbolo " + bloque.getSimbolo());
                break;
            default:
                boton.setText("?");
                boton.getStyleClass().add("bloque-oculto");
                break;
        }
        return boton;
    }

    private StackPane crearGraficoEmparejado(String simbolo) {
        Label etiquetaSimbolo = new Label(simbolo);
        etiquetaSimbolo.getStyleClass().add("bloque-simbolo");

        Label marcaVerificacion = new Label("✓");
        marcaVerificacion.getStyleClass().add("bloque-check");
        marcaVerificacion.setMouseTransparent(true);

        StackPane contenedor = new StackPane(etiquetaSimbolo, marcaVerificacion);
        contenedor.setPrefSize(78, 78);
        contenedor.setMinSize(78, 78);
        contenedor.setMaxSize(78, 78);
        contenedor.setMouseTransparent(true);
        StackPane.setAlignment(etiquetaSimbolo, Pos.CENTER);
        StackPane.setAlignment(marcaVerificacion, Pos.TOP_RIGHT);
        StackPane.setMargin(marcaVerificacion, new Insets(0, 2, 0, 0));
        return contenedor;
    }

    private void actualizarResumen() {
        Nivel nivel;
        int intentos;
        int parejasEncontradas;

        if (juego.isPartidaActiva()) {
            nivel = juego.getNivel();
            intentos = juego.getIntentos();
            parejasEncontradas = juego.getParejasEncontradas();
        } else {
            nivel = nivelSeleccionado();
            intentos = 0;
            parejasEncontradas = 0;
        }

        lblResumen.setText("Nivel actual · " + nivel.getNombreVisible()
                + "   Intentos · " + intentos
                + "   Parejas · " + parejasEncontradas + " de " + nivel.getTotalParejas());
    }

    private void actualizarControles() {
        btnGuardarPartida.setDisable(!juego.puedeGuardar());
    }

    private void mostrarMensaje(String texto, boolean esError) {
        lblMensaje.setText(texto);
        lblMensaje.getStyleClass().remove("mensaje-error");
        if (esError) {
            lblMensaje.getStyleClass().add("mensaje-error");
        }
    }

    private String mensajeLogro() {
        return "¡Felicidades! Has encontrado todas las parejas en "
                + juego.getIntentos() + " intentos.";
    }

    private Nivel nivelSeleccionado() {
        String nombre = comboNivel == null ? null : comboNivel.getValue();
        for (Nivel nivel : Nivel.values()) {
            if (nivel.getNombreVisible().equals(nombre)) {
                return nivel;
            }
        }
        return Nivel.FACIL;
    }
}
