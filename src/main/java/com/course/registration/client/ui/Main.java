
package com.course.registration.client.ui;

import com.course.registration.client.service.StudentService;
import com.course.registration.common.protocol.Response;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main extends Application {

    private StudentService studentClient = new StudentService();

    private final ExecutorService networkExecutor =
            Executors.newSingleThreadExecutor();

    private Stage primaryStage;

    private String currentUsername;

    private Label messageLabel;

    private TableView<JsonObject> courseTable;
    private TableView<JsonObject> sectionTable;
    private TableView<JsonObject> registrationTable;

    private final ObservableList<JsonObject> courses =
            FXCollections.observableArrayList();

    private final ObservableList<JsonObject> sections =
            FXCollections.observableArrayList();

    private final ObservableList<JsonObject> registrations =
            FXCollections.observableArrayList();

    @Override
    public void start(Stage stage) {

        primaryStage = stage;

        showLoginScreen();

        primaryStage.setTitle("Course Registration System");
        primaryStage.setMinWidth(850);
        primaryStage.setMinHeight(650);
        primaryStage.show();

        primaryStage.setOnCloseRequest(event -> {
            networkExecutor.shutdownNow();
            studentClient.disconnect();
        });
    }

    // ================= LOGIN SCREEN =================

    private void showLoginScreen() {

        Label title = new Label("Course Registration System");
        title.setFont(Font.font(25));

        Label subtitle = new Label("STUDENT PORTAL");

        Label loginTitle = new Label("Student Login");
        loginTitle.setFont(Font.font(20));

        TextField usernameField = new TextField();
        usernameField.setPromptText("Enter username");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Enter password");

        Button loginButton = new Button("LOGIN");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setPrefHeight(40);

        loginButton.setStyle(
                "-fx-background-color: #2563EB;" +
                "-fx-text-fill: white;" +
                "-fx-font-weight: bold;"
        );

        Label loginMessage = new Label();
        loginMessage.setWrapText(true);

        VBox form = new VBox(
                12,
                loginTitle,
                new Label("Username"),
                usernameField,
                new Label("Password"),
                passwordField,
                loginButton,
                loginMessage
        );

        form.setPadding(new Insets(25));
        form.setMaxWidth(360);

        form.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 10;" +
                "-fx-border-color: #DDDDDD;" +
                "-fx-border-radius: 10;"
        );

        VBox root = new VBox(12, title, subtitle, form);

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30));
        root.setStyle("-fx-background-color: #F4F6F9;");

        loginButton.setOnAction(event -> {

            String username = usernameField.getText().trim();
            String password = passwordField.getText();

            if (username.isEmpty() || password.isEmpty()) {
                loginMessage.setText(
                        "Please enter username and password."
                );
                return;
            }

            loginButton.setDisable(true);
            loginMessage.setText("Connecting to server...");

            networkExecutor.execute(() -> {

                try {

                    studentClient.connect();

                    Response response =
                            studentClient.login(username, password);

                    Platform.runLater(() -> {

                        loginButton.setDisable(false);

                        if (response.isSuccess()) {

                            currentUsername = username;
                            showDashboard();

                        } else {

                            studentClient.disconnect();

                            loginMessage.setText(
                                    response.getMessage()
                            );
                        }
                    });

                } catch (Exception e) {

                    studentClient.disconnect();

                    Platform.runLater(() -> {

                        loginButton.setDisable(false);

                        loginMessage.setText(
                                "Connection failed: " + e.getMessage()
                        );
                    });
                }
            });
        });

        passwordField.setOnAction(event -> loginButton.fire());

        primaryStage.setScene(
                new Scene(root, 900, 600)
        );
    }

    // ================= DASHBOARD =================

    private void showDashboard() {

        Label title = new Label("Course Registration System");
        title.setFont(Font.font(23));

        Label welcome = new Label(
                "Welcome, " + currentUsername + "!"
        );

        Button logoutButton = new Button("Logout");

        HBox header = new HBox(
                15,
                new VBox(5, title, welcome),
                logoutButton
        );

        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(header.getChildren().get(0), Priority.ALWAYS);

        logoutButton.setOnAction(event -> logout());

        courseTable = new TableView<>();
        sectionTable = new TableView<>();
        registrationTable = new TableView<>();

        createCourseTable();
        createSectionTable();
        createRegistrationTable();

        courseTable.setItems(courses);
        sectionTable.setItems(sections);
        registrationTable.setItems(registrations);

        courseTable.setPlaceholder(
                new Label("No courses available")
        );

        sectionTable.setPlaceholder(
                new Label("Select a course to view sections")
        );

        registrationTable.setPlaceholder(
                new Label("You have no registered sections")
        );

        courseTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, oldValue, newValue) -> {

                    if (newValue != null) {
                        int courseId = getInt(newValue, "courseId");
                        loadSections(courseId);
                    }
                });

        Button registerButton = new Button("Register Selected Section");
        Button cancelButton = new Button("Cancel Selected Registration");
        Button refreshButton = new Button("Refresh");

        registerButton.setOnAction(event -> registerSelectedSection());
        cancelButton.setOnAction(event -> cancelSelectedRegistration());
        refreshButton.setOnAction(event -> refreshDashboard());

        HBox actionButtons = new HBox(
                10,
                registerButton,
                cancelButton,
                refreshButton
        );

        actionButtons.setAlignment(Pos.CENTER_LEFT);

        Label courseLabel = new Label("Available Courses");
        courseLabel.setFont(Font.font(16));

        Label sectionLabel = new Label("Course Sections");
        sectionLabel.setFont(Font.font(16));

        Label registrationLabel = new Label("My Registrations");
        registrationLabel.setFont(Font.font(16));

        messageLabel = new Label("Ready");
        messageLabel.setWrapText(true);

        VBox content = new VBox(
                8,
                courseLabel,
                courseTable,
                sectionLabel,
                sectionTable,
                actionButtons,
                registrationLabel,
                registrationTable,
                messageLabel
        );

        content.setPadding(new Insets(20));

        VBox root = new VBox(15, header, content);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #F4F6F9;");

        VBox.setVgrow(content, Priority.ALWAYS);
        VBox.setVgrow(courseTable, Priority.ALWAYS);
        VBox.setVgrow(sectionTable, Priority.ALWAYS);
        VBox.setVgrow(registrationTable, Priority.ALWAYS);

        primaryStage.setScene(
                new Scene(root, 1100, 850)
        );

        refreshDashboard();
    }

    // ================= TABLE CONFIGURATION =================

    private void createCourseTable() {

        addColumn(courseTable, "Course ID", "courseId");
        addColumn(courseTable, "Code", "courseCode");
        addColumn(courseTable, "Course Name", "courseName");
        addColumn(courseTable, "Credits", "credits");
    }

    private void createSectionTable() {

        addColumn(sectionTable, "Section ID", "sectionId");
        addColumn(sectionTable, "Section Code", "sectionCode");
        addColumn(sectionTable, "Semester", "semester");
        addColumn(sectionTable, "Academic Year", "academicYear");
        addColumn(sectionTable, "Capacity", "maxCapacity");
        addColumn(sectionTable, "Status", "status");
    }

    private void createRegistrationTable() {

        addColumn(registrationTable, "Registration ID", "registrationId");
        addColumn(registrationTable, "Course", "courseCode");
        addColumn(registrationTable, "Course Name", "courseName");
        addColumn(registrationTable, "Section", "sectionCode");
        addColumn(registrationTable, "Semester", "semester");
        addColumn(registrationTable, "Year", "academicYear");
        addColumn(registrationTable, "Status", "status");
    }

    private void addColumn(
            TableView<JsonObject> table,
            String title,
            String field
    ) {

        TableColumn<JsonObject, String> column =
                new TableColumn<>(title);

        column.setCellValueFactory(cell -> {

            JsonElement value = cell.getValue().get(field);

            return new SimpleStringProperty(
                    value == null || value.isJsonNull()
                            ? ""
                            : value.getAsString()
            );
        });

        column.setPrefWidth(120);
        table.getColumns().add(column);
    }

    // ================= LOAD DATA =================

    private void refreshDashboard() {

        networkExecutor.execute(() -> {

            try {

                Response courseResponse = studentClient.getCourses();
                Response registrationResponse =
                        studentClient.getRegistrations();

                if (!courseResponse.isSuccess()
                        || !registrationResponse.isSuccess()) {

                    Platform.runLater(() ->
                            messageLabel.setText(
                                    "Unable to load dashboard data."
                            )
                    );

                    return;
                }

                JsonArray courseData =
                        courseResponse.getData().getAsJsonArray();

                JsonArray registrationData =
                        registrationResponse.getData().getAsJsonArray();

                Platform.runLater(() -> {

                    courses.clear();
                    registrations.clear();
                    sections.clear();

                    for (JsonElement element : courseData) {
                        courses.add(element.getAsJsonObject());
                    }

                    for (JsonElement element : registrationData) {
                        registrations.add(element.getAsJsonObject());
                    }

                    messageLabel.setText(
                            "Dashboard data loaded successfully."
                    );
                });

            } catch (Exception e) {

                Platform.runLater(() ->
                        messageLabel.setText(
                                "Error: " + e.getMessage()
                        )
                );
            }
        });
    }

    private void loadSections(int courseId) {

        networkExecutor.execute(() -> {

            try {

                Response response =
                        studentClient.getCourseSections(courseId);

                Platform.runLater(() -> {

                    sections.clear();

                    if (!response.isSuccess()) {
                        messageLabel.setText(response.getMessage());
                        return;
                    }

                    JsonArray data =
                            response.getData().getAsJsonArray();

                    for (JsonElement element : data) {
                        sections.add(element.getAsJsonObject());
                    }

                    messageLabel.setText(
                            "Course sections loaded."
                    );
                });

            } catch (Exception e) {

                Platform.runLater(() ->
                        messageLabel.setText(e.getMessage())
                );
            }
        });
    }

    // ================= REGISTER =================

    private void registerSelectedSection() {

        JsonObject selected =
                sectionTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            messageLabel.setText("Please select a course section.");
            return;
        }

        int sectionId = getInt(selected, "sectionId");

        networkExecutor.execute(() -> {

            try {

                Response response =
                        studentClient.registerSection(sectionId);

                Platform.runLater(() -> {

                    messageLabel.setText(response.getMessage());

                    if (response.isSuccess()) {
                        refreshDashboard();
                    }
                });

            } catch (Exception e) {

                Platform.runLater(() ->
                        messageLabel.setText(e.getMessage())
                );
            }
        });
    }

    // ================= CANCEL =================

    private void cancelSelectedRegistration() {

        JsonObject selected =
                registrationTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            messageLabel.setText(
                    "Please select a registration to cancel."
            );
            return;
        }

        int sectionId = getInt(selected, "sectionId");

        networkExecutor.execute(() -> {

            try {

                Response response =
                        studentClient.cancelRegistration(sectionId);

                Platform.runLater(() -> {

                    messageLabel.setText(response.getMessage());

                    if (response.isSuccess()) {
                        refreshDashboard();
                    }
                });

            } catch (Exception e) {

                Platform.runLater(() ->
                        messageLabel.setText(e.getMessage())
                );
            }
        });
    }

    // ================= LOGOUT =================

    private void logout() {

        studentClient.disconnect();

        studentClient = new StudentService();

        currentUsername = null;

        courses.clear();
        sections.clear();
        registrations.clear();

        showLoginScreen();
    }

    // ================= HELPER =================

    private int getInt(JsonObject object, String field) {

        return object.get(field).getAsInt();
    }

    @Override
    public void stop() {

        studentClient.disconnect();
        networkExecutor.shutdownNow();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
