package com.course.registration.client.student.controller;

import com.course.registration.client.service.StudentService;
import com.course.registration.client.udp.StudentUdpClient;
import com.course.registration.common.config.NetworkConfig;
import com.course.registration.common.protocol.Response;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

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

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudentController {

    private Stage primaryStage;

    private StudentService studentClient = new StudentService();
    private final StudentUdpClient udpClient = new StudentUdpClient(NetworkConfig.SERVER_HOST, NetworkConfig.UDP_PORT, 0);

    private final ExecutorService networkExecutor =
            Executors.newSingleThreadExecutor();

    private int currentStudentId = -1;
    private String currentUsername;

    private Label messageLabel;

    private TextField usernameField;
    private PasswordField passwordField;
    private Button loginButton;

    private TableView<JsonObject> courseTable;
    private TableView<JsonObject> sectionTable;
    private TableView<JsonObject> registrationTable;

    private final ObservableList<JsonObject> courses =
            FXCollections.observableArrayList();

    private final ObservableList<JsonObject> sections =
            FXCollections.observableArrayList();

    private final ObservableList<JsonObject> registrations =
            FXCollections.observableArrayList();

    // ================= START =================

    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;

        primaryStage.setTitle("Course Registration System");
        primaryStage.setMinWidth(850);
        primaryStage.setMinHeight(650);

        showLoginScreen();
        primaryStage.show();
    }

    // ================= LOGIN SCREEN =================

    private void showLoginScreen() {
        Label title = new Label("Course Registration System");
        title.setFont(Font.font(25));

        Label subtitle = new Label("STUDENT PORTAL");

        Label loginTitle = new Label("Student Login");
        loginTitle.setFont(Font.font(20));

        usernameField = new TextField();
        usernameField.setPromptText("Enter username");

        passwordField = new PasswordField();
        passwordField.setPromptText("Enter password");

        loginButton = new Button("LOGIN");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setPrefHeight(40);
        loginButton.setStyle(
                "-fx-background-color: #2563EB;" +
                "-fx-text-fill: white;" +
                "-fx-font-weight: bold;"
        );

        messageLabel = new Label();
        messageLabel.setWrapText(true);

        VBox form = new VBox(
                12,
                loginTitle,
                new Label("Username"),
                usernameField,
                new Label("Password"),
                passwordField,
                loginButton,
                messageLabel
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

        loginButton.setOnAction(event -> handleLogin());
        passwordField.setOnAction(event -> loginButton.fire());

        primaryStage.setScene(new Scene(root, 900, 600));
    }

    // ================= LOGIN PROCESS =================

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            messageLabel.setText("Please enter username and password.");
            return;
        }

        loginButton.setDisable(true);
        messageLabel.setText("Connecting to server...");

        networkExecutor.execute(() -> {
            try {
                studentClient.connect();
                Response response = studentClient.login(username, password);

                Platform.runLater(() -> {
                    loginButton.setDisable(false);

                    if (response.isSuccess() && response.getData() != null && response.getData().isJsonObject()) {
                        JsonObject userData = response.getData().getAsJsonObject();
                        String role = userData.has("role") ? userData.get("role").getAsString() : "";

                        if (!"STUDENT".equalsIgnoreCase(role)) {
                            studentClient.disconnect();
                            messageLabel.setText("Access denied. Student account required.");
                            return;
                        }

                        currentStudentId = userData.has("userId") ? userData.get("userId").getAsInt() : -1;
                        currentUsername = username;

                        startUdpNotifications(currentStudentId);
                        showDashboard();
                    } else {
                        studentClient.disconnect();
                        messageLabel.setText(response.getMessage());
                    }
                });

            } catch (Exception e) {
                studentClient.disconnect();
                Platform.runLater(() -> {
                    loginButton.setDisable(false);
                    messageLabel.setText("Connection failed: " + e.getMessage());
                });
            }
        });
    }

    // ================= UDP NOTIFICATIONS =================

    private void startUdpNotifications(int studentId) {
        if (studentId <= 0) {
            return;
        }

        try {
            udpClient.start(studentId, this::handleUdpNotification);
            System.out.println("Student UDP listener started on port: " + udpClient.getLocalPort());
        } catch (IOException e) {
            System.err.println("Cannot start UDP listener: " + e.getMessage());
        }
    }

    private void handleUdpNotification(String rawMessage) {
        String displayText = formatUdpNotification(rawMessage);

        Platform.runLater(() -> {
            if (messageLabel != null) {
                messageLabel.setText("Notification: " + displayText);
            }

            if (courseTable != null) {
                JsonObject selectedCourse = courseTable.getSelectionModel().getSelectedItem();
                if (selectedCourse != null) {
                    loadSections(getInt(selectedCourse, "courseId"));
                }
            }

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Course Notification");
            alert.setHeaderText("New Course Section Opened");
            alert.setContentText(displayText);
            alert.show();
        });
    }

    private String formatUdpNotification(String rawMessage) {
        String[] parts = rawMessage.split("\\|", -1);
        if (parts.length >= 4 && "COURSE_OPENED".equals(parts[0])) {
            return "Section " + parts[2] + " (ID: " + parts[1] + ") - "
                    + parts[3] + " is now OPEN for registration!";
        }
        return rawMessage;
    }

    // ================= DASHBOARD =================

    private void showDashboard() {
        Label title = new Label("Course Registration System");
        title.setFont(Font.font(23));

        Label welcome = new Label("Welcome, " + currentUsername + "!");
        Button logoutButton = new Button("Logout");

        HBox header = new HBox(15, new VBox(5, title, welcome), logoutButton);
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

        courseTable.setPlaceholder(new Label("No courses available"));
        sectionTable.setPlaceholder(new Label("Select a course to view sections"));
        registrationTable.setPlaceholder(new Label("You have no registered sections"));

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

        HBox actionButtons = new HBox(10, registerButton, cancelButton, refreshButton);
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

        primaryStage.setScene(new Scene(root, 1100, 850));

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

    private void addColumn(TableView<JsonObject> table, String title, String field) {
        TableColumn<JsonObject, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> {
            JsonElement value = cell.getValue().get(field);
            return new SimpleStringProperty(
                    value == null || value.isJsonNull() ? "" : value.getAsString()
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
                Response registrationResponse = studentClient.getRegistrations();

                if (!courseResponse.isSuccess() || !registrationResponse.isSuccess()) {
                    Platform.runLater(() -> messageLabel.setText("Unable to load dashboard data."));
                    return;
                }

                JsonArray courseData = courseResponse.getData().getAsJsonArray();
                JsonArray registrationData = registrationResponse.getData().getAsJsonArray();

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

                    messageLabel.setText("Dashboard data loaded successfully.");
                });

            } catch (Exception e) {
                Platform.runLater(() -> messageLabel.setText("Error: " + e.getMessage()));
            }
        });
    }

    private void loadSections(int courseId) {
        networkExecutor.execute(() -> {
            try {
                Response response = studentClient.getCourseSections(courseId);

                Platform.runLater(() -> {
                    sections.clear();

                    if (!response.isSuccess()) {
                        messageLabel.setText(response.getMessage());
                        return;
                    }

                    JsonArray data = response.getData().getAsJsonArray();
                    for (JsonElement element : data) {
                        sections.add(element.getAsJsonObject());
                    }

                    messageLabel.setText("Course sections loaded.");
                });

            } catch (Exception e) {
                Platform.runLater(() -> messageLabel.setText(e.getMessage()));
            }
        });
    }

    // ================= REGISTER =================

    private void registerSelectedSection() {
        JsonObject selected = sectionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messageLabel.setText("Please select a course section.");
            return;
        }

        int sectionId = getInt(selected, "sectionId");

        networkExecutor.execute(() -> {
            try {
                Response response = studentClient.registerSection(sectionId);
                Platform.runLater(() -> {
                    messageLabel.setText(response.getMessage());
                    if (response.isSuccess()) {
                        refreshDashboard();
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> messageLabel.setText(e.getMessage()));
            }
        });
    }

    // ================= CANCEL =================

    private void cancelSelectedRegistration() {
        JsonObject selected = registrationTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messageLabel.setText("Please select a registration to cancel.");
            return;
        }

        int sectionId = getInt(selected, "sectionId");

        networkExecutor.execute(() -> {
            try {
                Response response = studentClient.cancelRegistration(sectionId);
                Platform.runLater(() -> {
                    messageLabel.setText(response.getMessage());
                    if (response.isSuccess()) {
                        refreshDashboard();
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> messageLabel.setText(e.getMessage()));
            }
        });
    }

    // ================= LOGOUT =================

    private void logout() {
        udpClient.close();
        studentClient.disconnect();
        studentClient = new StudentService();

        currentStudentId = -1;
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

    // ================= SHUTDOWN =================

    public void shutdown() {
        udpClient.close();
        studentClient.disconnect();
        networkExecutor.shutdownNow();
    }
}