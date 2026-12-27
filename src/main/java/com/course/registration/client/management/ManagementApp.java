
package com.course.registration.client.management;

import com.course.registration.client.management.controller.ManagementController;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ManagementApp extends Application {

    private ManagementController controller;

    @Override
    public void start(Stage stage) {
        controller = new ManagementController();

        Scene scene = new Scene(controller.getView(), 850, 600);

        stage.setTitle("Online Course Registration - Management");
        stage.setScene(scene);

        stage.setWidth(850);
        stage.setHeight(600);

        stage.setMinWidth(750);
        stage.setMinHeight(500);

        stage.setOnCloseRequest(event -> {
            if (controller != null) {
                controller.shutdown();
            }
        });

        stage.show();
    }

    @Override
    public void stop() {
        if (controller != null) {
            controller.shutdown();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
