package org.example.processlab;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;

public class ProcessLabApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(ProcessLabApplication.class.getResource("principal-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load());
        Rectangle2D areaVisible = Screen.getPrimary().getVisualBounds();
        double ancho = Math.min(1480, areaVisible.getWidth());
        double alto = Math.min(900, areaVisible.getHeight());

        stage.setTitle("ProcessLab");
        stage.setMinWidth(Math.min(1000, ancho));
        stage.setMinHeight(Math.min(700, alto));
        stage.setScene(scene);
        stage.setWidth(ancho);
        stage.setHeight(alto);
        stage.setX(areaVisible.getMinX() + (areaVisible.getWidth() - ancho) / 2);
        stage.setY(areaVisible.getMinY() + (areaVisible.getHeight() - alto) / 2);
        stage.show();
    }
}