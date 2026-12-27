package com.course.registration.client.management.controller;

import com.course.registration.client.service.ManagementService;
import com.course.registration.common.protocol.Response;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class ManagementController {

    private final ManagementService service = new ManagementService();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean isShutdown = new AtomicBoolean(false);

    private final BorderPane root = new BorderPane();
    private final Label statusLabel = new Label("Ready");

    private final TextField usernameField = new TextField();
    private final PasswordField passwordField = new PasswordField();

    private final ComboBox<JsonObject> courseBox = new ComboBox<>();
    private final TableView<JsonObject> sectionTable = new TableView<>();
    private final TableView<JsonObject> registrationTable = new TableView<>();
    private final TextField capacityField = new TextField();

    private String username;
    private int userId;

    public ManagementController() {
        root.setPadding(new Insets(15));
        showLogin();
    }

    public Parent getView() {
        return root;
    }

    public int getUserId() {
        return userId;
    }

    // =========================================================
    // LOGIN
    // =========================================================

    private void showLogin() {
        root.setTop(null); 

        Label title = new Label("Management Login");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        usernameField.setPromptText("Username");
        passwordField.setPromptText("Password");

        Button loginButton = new Button("Login");
        loginButton.setOnAction(e -> handleLogin());

        VBox layout = new VBox(
                12,
                title,
                usernameField,
                passwordField,
                loginButton,
                statusLabel
        );

        layout.setPadding(new Insets(30));
        layout.setMaxWidth(350);

        root.setCenter(layout);
    }

    private void handleLogin() {
        String user = usernameField.getText().trim();
        String password = passwordField.getText();

        if (user.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Please enter username and password.");
            return;
        }

        statusLabel.setText("Connecting...");

        executor.submit(() -> {
            try {
                service.connect();
                Response response = service.login(user, password);

                Platform.runLater(() -> {
                    if (!isSuccess(response)) {
                        statusLabel.setText(getMessage(response));
                        return;
                    }

                    JsonObject data = getDataObject(response);
                    if (data == null) {
                        statusLabel.setText("Invalid login response.");
                        return;
                    }

                    String role = getString(data, "role");
                    if (!"MANAGEMENT".equalsIgnoreCase(role)) {
                        service.close();
                        statusLabel.setText("Access denied. Management account required.");
                        return;
                    }

                    this.username = getString(data, "username");
                    this.userId = getInt(data, "userId");

                    showDashboard();
                    loadCourses();
                });

            } catch (Exception ex) {
                Platform.runLater(() ->
                        statusLabel.setText("Login error: " + ex.getMessage())
                );
            }
        });
    }

    // =========================================================
    // DASHBOARD
    // =========================================================

    private void showDashboard() {
        Label title = new Label("Management Dashboard");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label welcomeLabel = new Label(
                "Welcome, " + (username == null ? "" : username)
        );

        Button logoutButton = new Button("Logout");
        logoutButton.setOnAction(e -> handleLogout());

        HBox header = new HBox(15, title, welcomeLabel, logoutButton);
        header.setPadding(new Insets(0, 0, 10, 0));

        // Course selection
        courseBox.setPromptText("Select a course");
        courseBox.setPrefWidth(300);
        courseBox.setOnAction(e -> loadSections());

        // Tables
        setupSectionTable();
        setupRegistrationTable();

        // Section actions
        Button openButton = new Button("Open Section");
        Button closeButton = new Button("Close Section");
        Button updateCapacityButton = new Button("Update Capacity");
        Button viewRegistrationButton = new Button("View Registrations");

        capacityField.setPromptText("New capacity");
        capacityField.setPrefWidth(120);

        openButton.setOnAction(e -> runSectionAction("OPEN"));
        closeButton.setOnAction(e -> runSectionAction("CLOSE"));
        updateCapacityButton.setOnAction(e -> updateCapacity());
        viewRegistrationButton.setOnAction(e -> loadRegistrations());

        HBox actionBar = new HBox(
                10,
                openButton,
                closeButton,
                capacityField,
                updateCapacityButton,
                viewRegistrationButton
        );

        VBox content = new VBox(
                12,
                new Label("Courses"),
                courseBox,
                new Label("Course Sections"),
                sectionTable,
                actionBar,
                new Label("Section Registrations"),
                registrationTable,
                statusLabel
        );

        content.setPadding(new Insets(15));
        VBox.setVgrow(sectionTable, Priority.ALWAYS);
        VBox.setVgrow(registrationTable, Priority.ALWAYS);

        root.setTop(header);
        root.setCenter(content);
    }

    // =========================================================
    // SECTION & REGISTRATION TABLES
    // =========================================================

    @SuppressWarnings("deprecation")
    private void setupSectionTable() {
        sectionTable.getColumns().clear();

        addColumn(sectionTable, "Section ID", "sectionId");
        addColumn(sectionTable, "Section Code", "sectionCode");
        addColumn(sectionTable, "Capacity", "maxCapacity");
        addColumn(sectionTable, "Enrolled", "enrolledCount");
        addColumn(sectionTable, "Status", "status");

        sectionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        sectionTable.setPlaceholder(new Label("No sections available."));
    }

    @SuppressWarnings("deprecation")
    private void setupRegistrationTable() {
        registrationTable.getColumns().clear();

        addColumn(registrationTable, "Registration ID", "registrationId");
        addColumn(registrationTable, "Student ID", "studentId");
        addColumn(registrationTable, "Student Name", "studentName");
        addColumn(registrationTable, "Status", "status");
        addColumn(registrationTable, "Registered At", "registeredAt");

        registrationTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        registrationTable.setPlaceholder(new Label("No registrations available."));
    }

    private void addColumn(TableView<JsonObject> table, String title, String field) {
        TableColumn<JsonObject, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell ->
                new SimpleStringProperty(getString(cell.getValue(), field))
        );
        table.getColumns().add(column);
    }

    // =========================================================
    // LOAD COURSES
    // =========================================================

    private void loadCourses() {
        statusLabel.setText("Loading courses...");

        executor.submit(() -> {
            try {
                Response response = service.getCourses();

                Platform.runLater(() -> {
                    if (!isSuccess(response)) {
                        statusLabel.setText(getMessage(response));
                        return;
                    }

                    JsonArray courses = getDataArray(response);
                    if (courses == null) {
                        statusLabel.setText("Invalid course response.");
                        return;
                    }

                    ObservableList<JsonObject> items = FXCollections.observableArrayList();
                    for (JsonElement element : courses) {
                        if (element.isJsonObject()) {
                            items.add(element.getAsJsonObject());
                        }
                    }

                    courseBox.setItems(items);

                    courseBox.setCellFactory(list -> new ListCell<>() {
                        @Override
                        protected void updateItem(JsonObject item, boolean empty) {
                            super.updateItem(item, empty);
                            setText(empty || item == null ? null : getCourseDisplayName(item));
                        }
                    });

                    courseBox.setButtonCell(new ListCell<>() {
                        @Override
                        protected void updateItem(JsonObject item, boolean empty) {
                            super.updateItem(item, empty);
                            setText(empty || item == null ? null : getCourseDisplayName(item));
                        }
                    });

                    statusLabel.setText("Courses loaded: " + items.size());

                    if (!items.isEmpty()) {
                        courseBox.getSelectionModel().selectFirst();
                    }
                });

            } catch (Exception ex) {
                Platform.runLater(() ->
                        statusLabel.setText("Load courses error: " + ex.getMessage())
                );
            }
        });
    }

    // =========================================================
    // LOAD SECTIONS
    // =========================================================

    private void loadSections() {
        JsonObject selectedCourse = courseBox.getValue();
        if (selectedCourse == null) {
            return;
        }

        int courseId = getInt(selectedCourse, "courseId");
        statusLabel.setText("Loading sections...");

        executor.submit(() -> {
            try {
                Response response = service.getCourseSections(courseId);

                Platform.runLater(() -> {
                    if (!isSuccess(response)) {
                        statusLabel.setText(getMessage(response));
                        return;
                    }

                    JsonArray sections = getDataArray(response);
                    if (sections == null) {
                        statusLabel.setText("Invalid section response.");
                        return;
                    }

                    ObservableList<JsonObject> items = FXCollections.observableArrayList();
                    for (JsonElement element : sections) {
                        if (element.isJsonObject()) {
                            items.add(element.getAsJsonObject());
                        }
                    }

                    sectionTable.setItems(items);
                    registrationTable.getItems().clear();
                    statusLabel.setText("Sections loaded: " + items.size());
                });

            } catch (Exception ex) {
                Platform.runLater(() ->
                        statusLabel.setText("Load sections error: " + ex.getMessage())
                );
            }
        });
    }

    // =========================================================
    // OPEN / CLOSE SECTION
    // =========================================================

    private void runSectionAction(String action) {
        JsonObject selectedSection = sectionTable.getSelectionModel().getSelectedItem();
        if (selectedSection == null) {
            statusLabel.setText("Please select a section.");
            return;
        }

        int sectionId = getInt(selectedSection, "sectionId");
        statusLabel.setText(action + " section...");

        executor.submit(() -> {
            try {
                Response response = "OPEN".equals(action)
                        ? service.openSection(sectionId)
                        : service.closeSection(sectionId);

                Platform.runLater(() -> {
                    statusLabel.setText(getMessage(response));
                    if (isSuccess(response)) {
                        loadSections();
                    }
                });

            } catch (Exception ex) {
                Platform.runLater(() ->
                        statusLabel.setText(action + " error: " + ex.getMessage())
                );
            }
        });
    }

    // =========================================================
    // UPDATE CAPACITY
    // =========================================================

    private void updateCapacity() {
        JsonObject selectedSection = sectionTable.getSelectionModel().getSelectedItem();
        if (selectedSection == null) {
            statusLabel.setText("Please select a section.");
            return;
        }

        String capacityText = capacityField.getText().trim();
        if (capacityText.isEmpty()) {
            statusLabel.setText("Please enter new capacity.");
            return;
        }

        int newCapacity;
        try {
            newCapacity = Integer.parseInt(capacityText);
            if (newCapacity <= 0) {
                statusLabel.setText("Capacity must be greater than zero.");
                return;
            }
        } catch (NumberFormatException ex) {
            statusLabel.setText("Capacity must be a valid number.");
            return;
        }

        int sectionId = getInt(selectedSection, "sectionId");
        statusLabel.setText("Updating capacity...");

        executor.submit(() -> {
            try {
                Response response = service.updateCapacity(sectionId, newCapacity);

                Platform.runLater(() -> {
                    statusLabel.setText(getMessage(response));
                    if (isSuccess(response)) {
                        capacityField.clear();
                        loadSections();
                    }
                });

            } catch (Exception ex) {
                Platform.runLater(() ->
                        statusLabel.setText("Update capacity error: " + ex.getMessage())
                );
            }
        });
    }

    // =========================================================
    // LOAD REGISTRATIONS
    // =========================================================

    private void loadRegistrations() {
        JsonObject selectedSection = sectionTable.getSelectionModel().getSelectedItem();
        if (selectedSection == null) {
            statusLabel.setText("Please select a section.");
            return;
        }

        int sectionId = getInt(selectedSection, "sectionId");
        statusLabel.setText("Loading registrations...");

        executor.submit(() -> {
            try {
                Response response = service.getSectionRegistrations(sectionId);

                Platform.runLater(() -> {
                    if (!isSuccess(response)) {
                        statusLabel.setText(getMessage(response));
                        return;
                    }

                    JsonArray registrations = getDataArray(response);
                    if (registrations == null) {
                        statusLabel.setText("Invalid registration response.");
                        return;
                    }

                    ObservableList<JsonObject> items = FXCollections.observableArrayList();
                    for (JsonElement element : registrations) {
                        if (element.isJsonObject()) {
                            items.add(element.getAsJsonObject());
                        }
                    }

                    registrationTable.setItems(items);
                    statusLabel.setText("Registrations loaded: " + items.size());
                });

            } catch (Exception ex) {
                Platform.runLater(() ->
                        statusLabel.setText("Load registrations error: " + ex.getMessage())
                );
            }
        });
    }

    // =========================================================
    // LOGOUT & SHUTDOWN
    // =========================================================

    private void handleLogout() {
        service.close();

        username = null;
        userId = 0;

        sectionTable.getItems().clear();
        registrationTable.getItems().clear();
        courseBox.getItems().clear();

        usernameField.clear();
        passwordField.clear();
        capacityField.clear();

        statusLabel.setText("Logged out.");
        showLogin();
    }

    public void shutdown() {
        if (isShutdown.compareAndSet(false, true)) {
            executor.shutdownNow();
            service.close();
        }
    }

    // =========================================================
    // RESPONSE & JSON HELPERS
    // =========================================================

    private boolean isSuccess(Response response) {
        return response != null && response.isSuccess();
    }

    private String getMessage(Response response) {
        if (response == null) {
            return "No response from server.";
        }
        return response.getMessage() == null ? "Unknown response." : response.getMessage();
    }

    private JsonObject getDataObject(Response response) {
        if (response == null || response.getData() == null) {
            return null;
        }
        JsonElement data = response.getData();
        return data.isJsonObject() ? data.getAsJsonObject() : null;
    }

    private JsonArray getDataArray(Response response) {
        if (response == null || response.getData() == null) {
            return null;
        }
        JsonElement data = response.getData();
        return data.isJsonArray() ? data.getAsJsonArray() : null;
    }

    private String getString(JsonObject object, String key) {
        if (object == null || !object.has(key) || object.get(key).isJsonNull()) {
            return "";
        }
        return object.get(key).getAsString();
    }

    private int getInt(JsonObject object, String key) {
        if (object == null || !object.has(key) || object.get(key).isJsonNull()) {
            return 0;
        }
        try {
            return object.get(key).getAsInt();
        } catch (Exception ex) {
            return 0;
        }
    }

    private String getCourseDisplayName(JsonObject course) {
        String courseCode = getString(course, "courseCode");
        String courseName = getString(course, "courseName");
        return courseCode.isEmpty() ? courseName : courseCode + " - " + courseName;
    }
}