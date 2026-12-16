package com.example.joyeria;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("joya-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1180, 760);
        stage.setTitle("Inventario de joyería | Gestión de piezas");
        stage.setScene(scene);
        stage.show();
    }
}
