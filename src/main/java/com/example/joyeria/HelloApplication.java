package com.example.joyeria;

import com.example.joyeria.controller.ConexionController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("conexion-view.fxml"));
        stage.setScene(new Scene(loader.load()));
        stage.setTitle("Joyería | Conexión a Oracle");
        stage.setResizable(false);
        stage.show();

        ConexionController controller = loader.getController();
        controller.iniciar(stage);
    }
}
