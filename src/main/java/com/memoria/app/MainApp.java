package com.memoria.app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Punto de entrada de la aplicacion "Bloques de memoria".
 */
public class MainApp extends Application {

    private static final String RUTA_FXML = "/com/memoria/vista/memoria-view.fxml";

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(RUTA_FXML));
        Parent raiz = loader.load();
        Scene scene = new Scene(raiz, 900, 720);

        stage.setTitle("Bloques de memoria");
        stage.setScene(scene);
        stage.setMinWidth(780);
        stage.setMinHeight(640);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
