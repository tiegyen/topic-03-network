# Hướng dẫn tích hợp UDP vào Server

Đoạn dưới là hướng dẫn ghép, không phải file thay thế `ServerMain` hoặc `ClientHandler`.

## 1. Trong ServerMain

Khởi tạo UDP server cùng tiến trình TCP server:

```java
UDPServer udpServer = new UDPServer(5001);
udpServer.start();

Runtime.getRuntime().addShutdownHook(new Thread(udpServer::close));
```

Nếu `ServerMain` có vòng lặp accept TCP, giữ `udpServer` sống trong suốt thời gian server chạy.

## 2. Khi xử lý OPEN_SECTION thành công

Sau khi nghiệp vụ mở lớp và cập nhật DB thành công, gọi:

```java
udpServer.broadcastCourseOpened(sectionId, sectionCode, courseName);
```

Để gọi được từ `ClientHandler`, truyền `UDPServer` vào constructor:

```java
public ClientHandler(Socket socket, UDPServer udpServer) {
    this.clientSocket = socket;
    this.udpServer = udpServer;
}
```

Sau đó chỉ broadcast khi `Response.success == true`. Không broadcast khi cập nhật DB thất bại.

## 3. Trong Student Client

Sau khi login thành công, khởi động listener:

```java
UdpClient udpClient = new UdpClient();
udpClient.start(studentId, message ->
    Platform.runLater(() -> {
        // Hiển thị notification trên JavaFX UI.
        notificationLabel.setText(message);
    })
);
```

Khi logout hoặc đóng app:

```java
udpClient.close();
```

## 4. Lưu ý quan trọng
- UDP không bảo đảm notification luôn đến nơi. Student phải tải lại danh sách lớp qua TCP khi cần dữ liệu mới nhất.
- Mẫu hiện tại chưa có heartbeat/timeout để loại endpoint đã offline. Đây là phần có thể bổ sung sau.
- Nếu chạy nhiều Student Client trên cùng máy, mỗi client phải dùng UDP port riêng. `UdpClient()` mặc định dùng port `0`, để hệ điều hành tự cấp port khả dụng.
- `studentId` hiện được gửi trong nội dung `REGISTER|studentId` để log/định danh. Server mẫu hiện tại lưu endpoint theo IP/port; khi cần xác thực danh tính, cần ràng buộc đăng ký UDP với phiên TCP đã đăng nhập.
