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

        Scene scene = new Scene(controller.getView(), 1100, 760);

        stage.setTitle("Online Course Registration - Management");
        stage.setScene(scene);
        stage.setMinWidth(1000);
        stage.setMinHeight(700);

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