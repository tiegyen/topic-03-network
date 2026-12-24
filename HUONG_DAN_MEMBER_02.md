# HƯỚNG DẪN TRIỂN KHAI – MEMBER 02
## Management Client và UDP Notification

**Dự án:** Online Course Registration System  
**Công nghệ:** Java, JavaFX, TCP Socket, UDP Socket, MySQL, Gson

Tài liệu này hướng dẫn Member 02 triển khai Management Client và phối hợp tích hợp UDP Notification theo kiến trúc chung của nhóm.

---

## 1. Mục tiêu và phạm vi công việc

Member 02 phụ trách **Management Client** và phối hợp hoàn thiện luồng **UDP Notification**.

### 1.1. Management Client

Management Client là ứng dụng JavaFX dành cho tài khoản có role `MANAGEMENT`. Client giao tiếp với Server thông qua TCP.

Các chức năng:
1. Đăng nhập Management.
2. Xem danh sách khóa học.
3. Xem danh sách lớp học phần của một khóa học.
4. Mở lớp học phần.
5. Đóng lớp học phần.
6. Cập nhật sức chứa lớp học phần.
7. Xem danh sách sinh viên đăng ký vào một lớp học phần.

### 1.2. UDP Notification

Khi Management mở lớp học phần thành công, Server gửi thông báo đến các Student Client đã đăng ký nhận thông báo UDP.

Thông điệp mẫu:

```text
COURSE_OPENED|sectionId|sectionCode|courseName
```

Student Client nhận thông báo và cập nhật JavaFX UI.

### 1.3. Nguyên tắc kiến trúc

- Client không truy cập MySQL trực tiếp.
- Mọi thao tác dữ liệu đi qua TCP Server.
- Management Client dùng lại class `TcpClient` hiện có của project.
- Mỗi ứng dụng/tiến trình Client tạo kết nối TCP riêng; không dùng chung một đối tượng Socket giữa hai tiến trình.
- UDP chỉ dùng cho notification trong phạm vi chức năng đã thống nhất.
- TCP và UDP Server chạy cùng tiến trình ServerMain nhưng sử dụng hai socket và hai port riêng.

---

## 2. Cấu trúc package dự kiến

Các package dưới đây là vị trí tham khảo. Ưu tiên giữ đúng package đã tồn tại trong project, tránh tạo class trùng lặp.

```text
com.course.registration
├── common
│   └── protocol
│       ├── MessageType.java
│       ├── Request.java
│       └── Response.java
├── client
│   ├── tcp
│   │   └── TcpClient.java                 # ĐÃ CÓ - dùng lại
│   ├── udp
│   │   └── UdpClient.java                 # Student UDP listener
│   ├── service
│   │   ├── StudentClient.java             # Phần Student hiện có
│   │   └── ManagementService.java
│   ├── student
│   │   ├── StudentApp.java
│   │   └── controller
│   │       └── StudentController.java
│   └── management
│       ├── ManagementApp.java
│       └── controller
│           └── ManagementController.java
└── server
    ├── tcp
    │   └── ...                            # TCP Server hiện có
    ├── udp
    │   └── UDPServer.java
    ├── service
    │   └── ...
    └── dao
        └── ...
```

**Không tạo thêm `TcpClient.java` trong Management package.** Class `com.course.registration.client.tcp.TcpClient` đã có và phải được tái sử dụng thông qua `ManagementService`.

---

## 3. Phần A – Management Client

### 3.1. `ManagementApp.java`

Đây là entry point của Management Client, chịu trách nhiệm khởi chạy JavaFX.

Nhiệm vụ:
- Khởi tạo `ManagementController`.
- Tạo `Scene` từ `controller.getView()`.
- Cấu hình cửa sổ chính.
- Gọi `controller.shutdown()` khi ứng dụng đóng.
- Có `main()` gọi `launch(args)`.

File mẫu:

```java
package com.course.registration.client.management;

import com.course.registration.client.management.controller.ManagementController;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ManagementApp extends Application {

    private ManagementController controller;

    @Override
    public void start(Stage primaryStage) {
        controller = new ManagementController();

        Scene scene = new Scene(controller.getView(), 1100, 750);

        primaryStage.setTitle("Course Registration - Management Client");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);

        primaryStage.setOnCloseRequest(event -> {
            if (controller != null) {
                controller.shutdown();
            }
        });

        primaryStage.show();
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
```

**TODO cho Member 02**
- [ ] Kiểm tra package và import.
- [ ] Kiểm tra `ManagementController` tồn tại và có `getView()`.
- [ ] Kiểm tra shutdown không gây lỗi nếu được gọi nhiều lần.
- [ ] Cấu hình `mainClass` để chạy Management Client khi cần.

### 3.2. `ManagementService.java`

`ManagementService` là lớp service ở phía Client. Nó đóng gói request và gửi qua `TcpClient`.

**Không truy cập DAO hoặc MySQL trong class này.**

Các method dự kiến:

| Method | MessageType | Dữ liệu gửi |
|---|---|---|
| `login(username, password)` | `LOGIN` | `username`, `password` |
| `getCourses()` | `GET_COURSES` | Không có |
| `getCourseSections(courseId)` | `GET_COURSE_SECTIONS` | `courseId` |
| `openSection(sectionId)` | `OPEN_SECTION` | `sectionId` |
| `closeSection(sectionId)` | `CLOSE_SECTION` | `sectionId` |
| `updateCapacity(sectionId, maxCapacity)` | `UPDATE_SECTION_CAPACITY` | `sectionId`, `maxCapacity` |
| `getSectionRegistrations(sectionId)` | `GET_SECTION_REGISTRATIONS` | `sectionId` |

File mẫu:

```java
package com.course.registration.client.service;

import com.course.registration.client.tcp.TcpClient;
import com.course.registration.common.protocol.MessageType;
import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;
import com.google.gson.JsonObject;

public class ManagementService implements AutoCloseable {

    private final TcpClient tcpClient;

    public ManagementService() {
        this(new TcpClient());
    }

    public ManagementService(TcpClient tcpClient) {
        this.tcpClient = tcpClient;
    }

    public void connect() throws Exception {
        if (!tcpClient.isConnected()) {
            tcpClient.connect();
        }
    }

    public Response login(String username, String password)
            throws Exception {
        JsonObject data = new JsonObject();
        data.addProperty("username", username);
        data.addProperty("password", password);

        Request request = new Request(MessageType.LOGIN, data);
        return tcpClient.sendRequest(request);
    }

    public Response getCourses() throws Exception {
        Request request = new Request(
                MessageType.GET_COURSES,
                new JsonObject()
        );
        return tcpClient.sendRequest(request);
    }

    public Response getCourseSections(int courseId)
            throws Exception {
        JsonObject data = new JsonObject();
        data.addProperty("courseId", courseId);

        Request request = new Request(
                MessageType.GET_COURSE_SECTIONS,
                data
        );
        return tcpClient.sendRequest(request);
    }

    public Response openSection(int sectionId) throws Exception {
        return sendSectionRequest(MessageType.OPEN_SECTION, sectionId);
    }

    public Response closeSection(int sectionId) throws Exception {
        return sendSectionRequest(MessageType.CLOSE_SECTION, sectionId);
    }

    private Response sendSectionRequest(
            MessageType type,
            int sectionId
    ) throws Exception {
        JsonObject data = new JsonObject();
        data.addProperty("sectionId", sectionId);

        Request request = new Request(type, data);
        return tcpClient.sendRequest(request);
    }

    public Response updateCapacity(
            int sectionId,
            int maxCapacity
    ) throws Exception {
        JsonObject data = new JsonObject();
        data.addProperty("sectionId", sectionId);
        data.addProperty("maxCapacity", maxCapacity);

        Request request = new Request(
                MessageType.UPDATE_SECTION_CAPACITY,
                data
        );
        return tcpClient.sendRequest(request);
    }

    public Response getSectionRegistrations(int sectionId)
            throws Exception {
        JsonObject data = new JsonObject();
        data.addProperty("sectionId", sectionId);

        Request request = new Request(
                MessageType.GET_SECTION_REGISTRATIONS,
                data
        );
        return tcpClient.sendRequest(request);
    }

    @Override
    public void close() {
        tcpClient.close();
    }
}
```

**TODO cho Member 02**
- [ ] Đối chiếu các `MessageType` với enum thực tế.
- [ ] Bổ sung hai enum còn thiếu nếu project chưa có:
  - `UPDATE_SECTION_CAPACITY`
  - `GET_SECTION_REGISTRATIONS`
- [ ] Kiểm tra tên field JSON gửi đi khớp với TCP Server.
- [ ] Kiểm tra `Response` thực tế có `isSuccess()`, `getMessage()`, `getData()` như Controller đang sử dụng.
- [ ] Không tự tạo TCP socket thứ hai trong ManagementService.
- [ ] Đảm bảo đã gọi `connect()` trước request đầu tiên.

### 3.3. `ManagementController.java`

Controller chịu trách nhiệm giao diện và điều phối thao tác người dùng.

Các thành phần UI gợi ý:
- Login form.
- ComboBox chọn Course.
- TableView hiển thị Sections.
- Các nút Open Section, Close Section.
- TextField nhập capacity mới.
- Nút Update Capacity.
- TableView hiển thị Registrations.
- Label hiển thị trạng thái hoặc lỗi.

Luồng xử lý:
1. Người dùng nhập username/password.
2. Controller gọi `service.connect()`.
3. Controller gọi `service.login(...)` trên background thread.
4. Nếu đăng nhập thành công và role là `MANAGEMENT`, hiển thị Dashboard.
5. Gọi `getCourses()` để tải khóa học.
6. Khi chọn khóa học, gọi `getCourseSections(courseId)`.
7. Khi chọn section và thao tác, gửi request tương ứng.
8. Khi request thành công, tải lại dữ liệu liên quan.

**TODO cho Member 02**
- [ ] Hoàn thiện login và kiểm tra role `MANAGEMENT`.
- [ ] Parse `Response.getData()` đúng kiểu JSON thực tế.
- [ ] Hiển thị danh sách Course.
- [ ] Khi chọn Course, tải Sections tương ứng.
- [ ] Chọn Section trước khi Open/Close/Update Capacity/View Registrations.
- [ ] Kiểm tra capacity nhập vào là số nguyên dương.
- [ ] Hiển thị lỗi server trả về.
- [ ] Chạy network request trên background thread, không block JavaFX Application Thread.
- [ ] Dùng `Platform.runLater()` khi cập nhật UI từ background thread.
- [ ] Đóng service và executor khi logout/thoát ứng dụng.

**Lưu ý:** Các field JSON dùng trong TableView phải được đối chiếu với response thật từ Server. Những tên như `courseId`, `courseCode`, `courseName`, `sectionId`, `sectionCode`, `capacity`, `enrolledCount`, `status`, `studentId`, `studentName`, `registeredAt` chỉ là tên dự kiến nếu chưa được xác nhận trong response.

---

## 4. Phần B – UDP Notification

### 4.1. Quy ước giao thức UDP

Mặc định:

| Thành phần | Giá trị |
|---|---|
| UDP Server port | `5001` |
| Student Client listen port | `0` (OS tự chọn port trống) |
| Đăng ký endpoint | `REGISTER|studentId` |
| Thông báo mở lớp | `COURSE_OPENED|sectionId|sectionCode|courseName` |

Client và Server phải sử dụng cùng format. Nếu thay đổi format, cần sửa cả hai phía.

### 4.2. `UDPServer.java`

UDP Server chạy cùng tiến trình ServerMain.

Nhiệm vụ:
- Bind UDP port `5001`.
- Chạy receive loop trên thread riêng.
- Nhận `REGISTER|studentId`.
- Ghi nhận địa chỉ IP và port nguồn của Student Client.
- Broadcast thông báo khi TCP Server xử lý `OPEN_SECTION` thành công.
- Đóng socket và thread khi Server shutdown.

File mẫu:

```java
package com.course.registration.server.udp;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class UDPServer implements AutoCloseable {

    private final int port;

    private final Set<ClientEndpoint> studentClients =
            ConcurrentHashMap.newKeySet();

    private DatagramSocket socket;
    private volatile boolean running;
    private Thread receiverThread;

    public UDPServer() {
        this(5001);
    }

    public UDPServer(int port) {
        this.port = port;
    }

    public void start() throws SocketException {
        if (running) return;

        socket = new DatagramSocket(port);
        running = true;

        receiverThread = new Thread(
                this::receiveLoop,
                "udp-notification-server"
        );

        receiverThread.setDaemon(true);
        receiverThread.start();

        System.out.println(
                "UDP Notification Server listening on port " + port
        );
    }

    private void receiveLoop() {
        byte[] buffer = new byte[2048];

        while (running) {
            try {
                DatagramPacket packet =
                        new DatagramPacket(buffer, buffer.length);

                socket.receive(packet);

                String message = new String(
                        packet.getData(),
                        packet.getOffset(),
                        packet.getLength(),
                        StandardCharsets.UTF_8
                );

                if (message.startsWith("REGISTER|")) {
                    ClientEndpoint endpoint = new ClientEndpoint(
                            packet.getAddress(),
                            packet.getPort()
                    );

                    studentClients.add(endpoint);
                    System.out.println(
                            "Registered Student UDP endpoint: " + endpoint
                    );
                }

            } catch (SocketException e) {
                if (running) e.printStackTrace();
                break;
            } catch (IOException e) {
                if (running) e.printStackTrace();
            }
        }
    }

    public void broadcastCourseOpened(
            int sectionId,
            String sectionCode,
            String courseName
    ) {
        String message = "COURSE_OPENED|"
                + sectionId + "|"
                + sectionCode + "|"
                + courseName;

        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);

        if (socket == null || socket.isClosed()) {
            System.err.println("UDP Server is not running.");
            return;
        }

        for (ClientEndpoint endpoint : studentClients) {
            try {
                DatagramPacket packet = new DatagramPacket(
                        bytes,
                        bytes.length,
                        endpoint.address,
                        endpoint.port
                );

                socket.send(packet);

            } catch (IOException e) {
                System.err.println(
                        "Cannot send UDP notification to "
                                + endpoint + ": " + e.getMessage()
                );
            }
        }
    }

    public int getRegisteredClientCount() {
        return studentClients.size();
    }

    @Override
    public void close() {
        running = false;

        if (socket != null) {
            socket.close();
        }

        if (receiverThread != null) {
            receiverThread.interrupt();
        }

        studentClients.clear();
        System.out.println("UDP Notification Server stopped.");
    }

    private static final class ClientEndpoint {
        private final InetAddress address;
        private final int port;

        private ClientEndpoint(InetAddress address, int port) {
            this.address = address;
            this.port = port;
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof ClientEndpoint)) return false;

            ClientEndpoint other = (ClientEndpoint) obj;

            return address.equals(other.address)
                    && port == other.port;
        }

        @Override
        public int hashCode() {
            return 31 * address.hashCode() + port;
        }

        @Override
        public String toString() {
            return address.getHostAddress() + ":" + port;
        }
    }
}
```

**TODO cho Member 02 / người tích hợp Server**
- [ ] Khởi tạo và start UDPServer trong ServerMain.
- [ ] Gọi `broadcastCourseOpened(...)` sau khi xử lý `OPEN_SECTION` thành công.
- [ ] Lấy đúng sectionId, sectionCode, courseName từ dữ liệu server.
- [ ] Đóng UDPServer khi ServerMain shutdown.
- [ ] Xem xét xử lý `UNREGISTER` hoặc timeout endpoint khi Student logout/offline.
- [ ] Không broadcast nếu thao tác mở lớp thất bại.

### 4.3. Tích hợp UDPServer trong `ServerMain`

Ví dụ vị trí tích hợp:

```java
UDPServer udpServer = new UDPServer(5001);
udpServer.start();

// TCP Server tiếp tục chạy theo kiến trúc hiện có.

// Khi TCP Server xử lý OPEN_SECTION thành công:
// udpServer.broadcastCourseOpened(sectionId, sectionCode, courseName);

Runtime.getRuntime().addShutdownHook(
        new Thread(udpServer::close)
);
```

Đây là ví dụ minh họa vị trí tích hợp. Hãy điều chỉnh theo cấu trúc `ServerMain`, handler và service thực tế của project. Không tạo thêm một ServerMain thứ hai chỉ để chạy UDP.

**Điểm cần thiết kế:** Nếu TCP handler cần gọi UDPServer, hãy truyền dependency hoặc dùng một lớp điều phối phù hợp. Tránh tạo một UDPServer mới cho từng client hoặc từng request.

### 4.4. `UdpClient.java`

UDP Client nằm phía Student Client, không nằm trong Management Client.

Nhiệm vụ:
- Tạo DatagramSocket để nhận notification.
- Gửi `REGISTER|studentId` đến UDP Server.
- Chạy listener thread riêng.
- Chuyển message nhận được qua callback.
- Đóng socket khi Student logout/thoát ứng dụng.

File mẫu:

```java
package com.course.registration.client.udp;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public class UdpClient implements AutoCloseable {

    private final String serverHost;
    private final int serverPort;
    private final int listenPort;

    private DatagramSocket socket;
    private volatile boolean running;
    private Thread listenerThread;

    public UdpClient() {
        this("127.0.0.1", 5001, 0);
    }

    public UdpClient(
            String serverHost,
            int serverPort,
            int listenPort
    ) {
        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.listenPort = listenPort;
    }

    public void start(
            int studentId,
            Consumer<String> onNotification
    ) throws IOException {

        if (running) return;

        socket = new DatagramSocket(listenPort);
        running = true;

        byte[] registration = (
                "REGISTER|" + studentId
        ).getBytes(StandardCharsets.UTF_8);

        InetAddress serverAddress =
                InetAddress.getByName(serverHost);

        socket.send(new DatagramPacket(
                registration,
                registration.length,
                serverAddress,
                serverPort
        ));

        listenerThread = new Thread(() -> {
            byte[] buffer = new byte[2048];

            while (running) {
                try {
                    DatagramPacket packet =
                            new DatagramPacket(buffer, buffer.length);

                    socket.receive(packet);

                    String message = new String(
                            packet.getData(),
                            packet.getOffset(),
                            packet.getLength(),
                            StandardCharsets.UTF_8
                    );

                    if (onNotification != null) {
                        onNotification.accept(message);
                    }

                } catch (SocketException e) {
                    if (running) e.printStackTrace();
                    break;
                } catch (IOException e) {
                    if (running) e.printStackTrace();
                }
            }
        }, "student-udp-listener");

        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    public boolean isRunning() {
        return running && socket != null && !socket.isClosed();
    }

    public int getLocalPort() {
        if (socket == null || socket.isClosed()) return -1;
        return socket.getLocalPort();
    }

    @Override
    public void close() {
        running = false;

        if (socket != null && !socket.isClosed()) {
            socket.close();
        }

        if (listenerThread != null) {
            listenerThread.interrupt();
        }
    }
}
```

**TODO cho người tích hợp Student Client**
- [ ] Chỉ gọi `udpClient.start(studentId, callback)` sau khi Student login thành công.
- [ ] Lấy `studentId` từ dữ liệu login response của Server.
- [ ] Parse message `COURSE_OPENED|sectionId|sectionCode|courseName`.
- [ ] Dùng `Platform.runLater()` để cập nhật JavaFX UI trong callback.
- [ ] Gọi `udpClient.close()` khi logout hoặc thoát Student Client.
- [ ] Không khởi tạo listener UDP mới mỗi lần refresh dashboard.

Ví dụ tích hợp:

```java
UdpClient udpClient = new UdpClient();

udpClient.start(studentId, message -> {
    Platform.runLater(() -> {
        System.out.println("Notification: " + message);

        // TODO: Parse message và hiển thị trên Student UI.
    });
});

// Khi logout:
udpClient.close();
```

---

## 5. Luồng hoạt động tổng thể

```text
STUDENT CLIENT                         SERVER
     |                                   |
     |---------- TCP LOGIN ------------>|
     |<--------- LOGIN RESPONSE --------|
     |                                   |
     |--------- UDP REGISTER ---------->|
     |                                   |
     |                          UDPServer lưu endpoint
     |                                   |
MANAGEMENT CLIENT                       |
     |---------- TCP OPEN_SECTION ----->|
     |                          TCP Server xử lý nghiệp vụ
     |                          và cập nhật database
     |                                   |
     |                          Nếu thành công:
     |                          gọi UDPServer.broadcast...
     |                                   |
     |<--------- TCP RESPONSE ----------|
     |                                   |
STUDENT CLIENT                          |
     |<--------- UDP NOTIFICATION ------|
     |                                   |
     |      Hiển thị notification        |
```

### Phân biệt vai trò TCP và UDP

| TCP | UDP |
|---|---|
| Login | Đăng ký endpoint nhận notification |
| Lấy Courses | Nhận notification |
| Lấy Sections | Broadcast thông báo mở lớp |
| Open/Close Section | |
| Update Capacity | |
| Get Registrations | |

TCP phục vụ request/response cần kết quả rõ ràng. UDP phục vụ thông báo không yêu cầu kết nối và không đảm bảo giao nhận.

---

## 6. Những việc cần bổ sung phía TCP Server

Management Client chỉ hoạt động đầy đủ khi TCP Server có handler cho các request tương ứng.

Kiểm tra `MessageType.java`:

```java
UPDATE_SECTION_CAPACITY,
GET_SECTION_REGISTRATIONS
```

Nếu chưa có thì bổ sung.

Sau đó cần triển khai:

| Request | Việc Server cần làm |
|---|---|
| `UPDATE_SECTION_CAPACITY` | Đọc `sectionId`, `maxCapacity`; validate; cập nhật DB; trả Response |
| `GET_SECTION_REGISTRATIONS` | Đọc `sectionId`; truy vấn registrations; trả danh sách |
| `OPEN_SECTION` | Sau khi mở lớp thành công, phát UDP notification |

Các quy tắc nghiệp vụ cần thống nhất với nhóm:
- Section phải tồn tại.
- Capacity mới phải hợp lệ và lớn hơn 0.
- Không giảm capacity thấp hơn số lượng sinh viên đã đăng ký.
- Chỉ broadcast khi mở section thành công.
- Chỉ tài khoản có role phù hợp mới được thực hiện thao tác Management.

Các quy tắc trên là yêu cầu triển khai cần xác nhận với nghiệp vụ/đồ án của nhóm; không tự ý thay đổi schema hoặc logic DAO đang có.

---

## 7. Thứ tự triển khai đề xuất

### Giai đoạn 1 – Management Client cơ bản
- [ ] Kiểm tra `TcpClient` hiện có.
- [ ] Hoàn thiện `ManagementService`.
- [ ] Hoàn thiện `ManagementApp`.
- [ ] Hoàn thiện Login trong `ManagementController`.
- [ ] Kiểm tra role `MANAGEMENT`.

**Kết quả cần đạt:** Management Client kết nối được TCP Server và đăng nhập thành công.

### Giai đoạn 2 – Chức năng quản lý
- [ ] Hiển thị Courses.
- [ ] Hiển thị Sections theo Course.
- [ ] Open Section.
- [ ] Close Section.
- [ ] Update Capacity.
- [ ] View Registrations.
- [ ] Bổ sung/kiểm tra handler phía TCP Server.

**Kết quả cần đạt:** Các thao tác Management gửi request qua TCP và nhận Response đúng.

### Giai đoạn 3 – UDP Notification
- [ ] Hoàn thiện `UDPServer`.
- [ ] Khởi động UDPServer trong ServerMain.
- [ ] Hoàn thiện `UdpClient`.
- [ ] Tích hợp UdpClient vào Student Client sau login.
- [ ] Gọi broadcast sau khi OPEN_SECTION thành công.
- [ ] Hiển thị notification trong Student UI.

**Kết quả cần đạt:** Student Client nhận được thông báo khi Management mở lớp.

### Giai đoạn 4 – Kiểm thử tích hợp
- [ ] Chạy ServerMain.
- [ ] Chạy Student Client.
- [ ] Đăng nhập Student và kiểm tra UDP registration.
- [ ] Chạy Management Client.
- [ ] Đăng nhập Management.
- [ ] Mở một section.
- [ ] Kiểm tra Student nhận notification.
- [ ] Thử chạy nhiều Student Client đồng thời.
- [ ] Kiểm tra logout và shutdown không để lại thread/socket.

---

## 8. Checklist nghiệm thu Member 02

### Management Client
- [ ] Chạy được `ManagementApp`.
- [ ] Đăng nhập bằng tài khoản Management.
- [ ] Tài khoản Student không được vào Management Dashboard.
- [ ] Hiển thị được Courses.
- [ ] Chọn Course và hiển thị Sections.
- [ ] Open Section thành công.
- [ ] Close Section thành công.
- [ ] Update Capacity thành công.
- [ ] Xem được danh sách Registrations.
- [ ] Có thông báo lỗi khi Server trả failure.
- [ ] Network request không block JavaFX UI.
- [ ] Đóng TCP connection khi logout/thoát.

### UDP Notification
- [ ] UDPServer start cùng ServerMain.
- [ ] Student Client gửi REGISTER sau login.
- [ ] UDPServer nhận và ghi nhận endpoint.
- [ ] OPEN_SECTION thành công kích hoạt broadcast.
- [ ] Student Client nhận được notification.
- [ ] JavaFX UI được cập nhật đúng thread.
- [ ] UDP socket đóng khi Student logout/thoát.

---

## 9. Các lưu ý kỹ thuật quan trọng

1. **Không tạo TcpClient trùng lặp.** Dùng class hiện có tại `client.tcp.TcpClient`.
2. **Không truy cập database từ Client.** Mọi thao tác dữ liệu phải đi qua TCP Server.
3. **Không chạy network request trên JavaFX Application Thread.** Dùng ExecutorService hoặc cơ chế background task.
4. **Không cập nhật JavaFX UI trực tiếp từ UDP listener thread.** Dùng `Platform.runLater()`.
5. **Không tạo UDPServer cho từng request.** Chỉ có một UDPServer được quản lý trong vòng đời ServerMain.
6. **UDP không đảm bảo delivery.** `socket.send()` thành công không đồng nghĩa Student chắc chắn đã nhận được message.
7. **Endpoint hiện tại chưa được xác thực.** `REGISTER|studentId` chỉ là cơ chế mock để ghi nhận IP/port; không xem studentId trong UDP packet là danh tính đã xác thực.
8. **Kiểm tra field JSON với response thực tế.** Không mặc định tên field nếu Server chưa xác nhận.
9. **Không commit file cấu hình máy cá nhân hoặc thông tin nhạy cảm.**
10. **Giữ đúng package và convention của project.** Trao đổi với người phụ trách Server nếu cần thay đổi MessageType hoặc response format.

---

## 10. Quy ước phối hợp với Member phụ trách Server

Trước khi tích hợp, hai bên cần thống nhất:
- Tên `MessageType`.
- Tên field JSON trong Request.
- Cấu trúc `Response.data`.
- Quy tắc role Management.
- Tên field trong dữ liệu Course, Section, Registration.
- UDP message format.
- Thời điểm gọi broadcast sau khi mở lớp thành công.

Khi có lỗi, gửi kèm:
1. Tên chức năng đang kiểm thử.
2. Request JSON đã gửi.
3. Response JSON nhận được.
4. Log phía Server.
5. Exception/stack trace nếu có.

Cách này giúp xác định lỗi nằm ở Client, protocol, Server service hay database nhanh hơn.

---

**Kết quả mong đợi:** Member 02 hoàn thiện được Management Client và phối hợp tích hợp UDP Notification mà không làm trùng TCP Client, không truy cập database trực tiếp và không phá vỡ kiến trúc chung của project.
