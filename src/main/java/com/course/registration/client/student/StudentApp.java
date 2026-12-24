package com.course.registration.client.student;

import com.course.registration.client.student.controller.StudentController;

import javafx.application.Application;
import javafx.stage.Stage;

public class StudentApp extends Application {

    private StudentController controller;

    @Override
    public void start(Stage primaryStage) {

        controller = new StudentController();

        controller.start(primaryStage);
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