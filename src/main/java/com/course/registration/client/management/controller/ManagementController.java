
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
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ManagementController {

    // TODO: ManagementService sử dụng TcpClient có sẵn của project.
    // Không tạo thêm một TcpClient khác ở Controller.
    private final ManagementService service = new ManagementService();

    // Chạy network request ở background thread để không block JavaFX UI.
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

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

    // =========================================================
    // LOGIN
    // =========================================================

    private void showLogin() {

        Label title = new Label("Management Login");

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
                // TODO 1:
                // Kết nối TCP tới server trước khi gửi LOGIN request.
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

                    // TODO 2:
                    // Kiểm tra role do server trả về.
                    // Chỉ cho phép tài khoản MANAGEMENT truy cập dashboard.
                    String role = getString(data, "role");

                    if (!"MANAGEMENT".equalsIgnoreCase(role)) {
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

        Label welcomeLabel = new Label(
                "Welcome, " + (username == null ? "" : username)
        );

        Button logoutButton = new Button("Logout");
        logoutButton.setOnAction(e -> handleLogout());

        HBox header = new HBox(
                15,
                title,
                welcomeLabel,
                logoutButton
        );

        // Course selection
        courseBox.setPromptText("Select a course");
        courseBox.setPrefWidth(300);

        // TODO 3:
        // Hiển thị danh sách course do server trả về.
        // Khi chọn course, tự động gọi loadSections().

        courseBox.setOnAction(e -> loadSections());

        // Section table
        setupSectionTable();

        // Registration table
        setupRegistrationTable();

        // Section actions
        Button openButton = new Button("Open Section");
        Button closeButton = new Button("Close Section");
        Button updateCapacityButton = new Button("Update Capacity");
        Button viewRegistrationButton = new Button("View Registrations");

        capacityField.setPromptText("New capacity");
        capacityField.setPrefWidth(120);

        openButton.setOnAction(e ->
                runSectionAction("OPEN")
        );

        closeButton.setOnAction(e ->
                runSectionAction("CLOSE")
        );

        updateCapacityButton.setOnAction(e ->
                updateCapacity()
        );

        viewRegistrationButton.setOnAction(e ->
                loadRegistrations()
        );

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

        VBox.setVgrow(sectionTable, javafx.scene.layout.Priority.ALWAYS);
        VBox.setVgrow(registrationTable, javafx.scene.layout.Priority.ALWAYS);

        root.setTop(header);
        root.setCenter(content);
    }

    // =========================================================
    // SECTION TABLE
    // =========================================================

    private void setupSectionTable() {

        sectionTable.getColumns().clear();

        addColumn(sectionTable, "Section ID", "sectionId");
        addColumn(sectionTable, "Section Code", "sectionCode");
        addColumn(sectionTable, "Capacity", "capacity");
        addColumn(sectionTable, "Enrolled", "enrolledCount");
        addColumn(sectionTable, "Status", "status");

        sectionTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        sectionTable.setPlaceholder(
                new Label("No sections available.")
        );
    }

    // =========================================================
    // REGISTRATION TABLE
    // =========================================================

    private void setupRegistrationTable() {

        registrationTable.getColumns().clear();

        addColumn(registrationTable, "Registration ID", "registrationId");
        addColumn(registrationTable, "Student ID", "studentId");
        addColumn(registrationTable, "Student Name", "studentName");
        addColumn(registrationTable, "Status", "status");
        addColumn(registrationTable, "Registered At", "registeredAt");

        registrationTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        registrationTable.setPlaceholder(
                new Label("No registrations available.")
        );
    }

    private void addColumn(
            TableView<JsonObject> table,
            String title,
            String field
    ) {

        TableColumn<JsonObject, String> column =
                new TableColumn<>(title);

        column.setCellValueFactory(cell -> {

            JsonObject row = cell.getValue();

            String value = getString(row, field);

            return new SimpleStringProperty(value);
        });

        table.getColumns().add(column);
    }

    // =========================================================
    // LOAD COURSES
    // =========================================================

    private void loadCourses() {

        statusLabel.setText("Loading courses...");

        executor.submit(() -> {
            try {
                // TODO 4:
                // Gửi GET_COURSES request tới server thông qua ManagementService.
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

                    ObservableList<JsonObject> items =
                            FXCollections.observableArrayList();

                    for (JsonElement element : courses) {
                        if (element.isJsonObject()) {
                            items.add(element.getAsJsonObject());
                        }
                    }

                    courseBox.setItems(items);

                    // TODO 5:
                    // Hiển thị tên course trong ComboBox.
                    courseBox.setCellFactory(list -> new ListCell<>() {
                        @Override
                        protected void updateItem(JsonObject item, boolean empty) {
                            super.updateItem(item, empty);

                            if (empty || item == null) {
                                setText(null);
                            } else {
                                setText(getCourseDisplayName(item));
                            }
                        }
                    });

                    courseBox.setButtonCell(new ListCell<>() {
                        @Override
                        protected void updateItem(JsonObject item, boolean empty) {
                            super.updateItem(item, empty);

                            if (empty || item == null) {
                                setText(null);
                            } else {
                                setText(getCourseDisplayName(item));
                            }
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
                // TODO 6:
                // Lấy courseId của course đang chọn.
                // Gửi GET_COURSE_SECTIONS request tới server.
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

                    ObservableList<JsonObject> items =
                            FXCollections.observableArrayList();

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

        JsonObject selectedSection =
                sectionTable.getSelectionModel().getSelectedItem();

        if (selectedSection == null) {
            statusLabel.setText("Please select a section.");
            return;
        }

        int sectionId = getInt(selectedSection, "sectionId");

        statusLabel.setText(action + " section...");

        executor.submit(() -> {
            try {
                Response response;

                // TODO 7:
                // OPEN: gửi OPEN_SECTION request.
                // CLOSE: gửi CLOSE_SECTION request.
                if ("OPEN".equals(action)) {
                    response = service.openSection(sectionId);
                } else {
                    response = service.closeSection(sectionId);
                }

                Platform.runLater(() -> {

                    statusLabel.setText(getMessage(response));

                    if (isSuccess(response)) {
                        // Refresh section data after successful operation.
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

        JsonObject selectedSection =
                sectionTable.getSelectionModel().getSelectedItem();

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
                // TODO 8:
                // Gửi request cập nhật capacity tới server.
                // Server cần kiểm tra capacity mới có hợp lệ không.
                Response response =
                        service.updateCapacity(sectionId, newCapacity);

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

        JsonObject selectedSection =
                sectionTable.getSelectionModel().getSelectedItem();

        if (selectedSection == null) {
            statusLabel.setText("Please select a section.");
            return;
        }

        int sectionId = getInt(selectedSection, "sectionId");

        statusLabel.setText("Loading registrations...");

        executor.submit(() -> {
            try {
                // TODO 9:
                // Gửi GET_SECTION_REGISTRATIONS request tới server.
                Response response =
                        service.getSectionRegistrations(sectionId);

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

                    ObservableList<JsonObject> items =
                            FXCollections.observableArrayList();

                    for (JsonElement element : registrations) {
                        if (element.isJsonObject()) {
                            items.add(element.getAsJsonObject());
                        }
                    }

                    registrationTable.setItems(items);

                    statusLabel.setText(
                            "Registrations loaded: " + items.size()
                    );
                });

            } catch (Exception ex) {
                Platform.runLater(() ->
                        statusLabel.setText("Load registrations error: " + ex.getMessage())
                );
            }
        });
    }

    // =========================================================
    // LOGOUT
    // =========================================================

    private void handleLogout() {

        // TODO 10:
        // Nếu có UDP listener riêng cho Management thì đóng tại đây.
        // Đóng TCP connection hiện tại.
        service.close();

        username = null;
        userId = 0;

        sectionTable.getItems().clear();
        registrationTable.getItems().clear();
        courseBox.getItems().clear();

        usernameField.clear();
        passwordField.clear();

        statusLabel.setText("Logged out.");

        showLogin();
    }

    // =========================================================
    // RESPONSE HELPERS
    // =========================================================

    private boolean isSuccess(Response response) {

        return response != null && response.isSuccess();
    }

    private String getMessage(Response response) {

        if (response == null) {
            return "No response from server.";
        }

        return response.getMessage() == null
                ? "Unknown response."
                : response.getMessage();
    }

    private JsonObject getDataObject(Response response) {

        if (response == null || response.getData() == null) {
            return null;
        }

        JsonElement data = response.getData();

        if (!data.isJsonObject()) {
            return null;
        }

        return data.getAsJsonObject();
    }

    private JsonArray getDataArray(Response response) {

        if (response == null || response.getData() == null) {
            return null;
        }

        JsonElement data = response.getData();

        if (!data.isJsonArray()) {
            return null;
        }

        return data.getAsJsonArray();
    }

    // =========================================================
    // JSON HELPERS
    // =========================================================

    private String getString(JsonObject object, String key) {

        if (object == null || !object.has(key)
                || object.get(key).isJsonNull()) {
            return "";
        }

        return object.get(key).getAsString();
    }

    private int getInt(JsonObject object, String key) {

        if (object == null || !object.has(key)
                || object.get(key).isJsonNull()) {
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

        if (courseCode.isEmpty()) {
            return courseName;
        }

        return courseCode + " - " + courseName;
    }

    // =========================================================
    // SHUTDOWN
    // =========================================================

    public void shutdown() {

        // TODO 11:
        // Đảm bảo gọi khi đóng ManagementApp.
        // Không để background executor hoặc TCP connection tồn tại.
        executor.shutdownNow();
        service.close();
    }
}
