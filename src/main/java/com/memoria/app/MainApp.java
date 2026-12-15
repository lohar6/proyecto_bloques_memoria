package com.memoria.app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Punto de entrada de la aplicacion "Bloques de memoria".
 * Ventana vacia de prueba; la interfaz definitiva se anadira mas adelante.
 */
public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        Scene scene = new Scene(new StackPane(), 800, 600);
        stage.setTitle("Bloques de memoria");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
