# Management Client + TCP Client + UDP mock

Bộ khung dành cho Nhi triển khai phần Management theo cấu trúc project hiện tại.

## Vị trí đặt file

```text
src/main/java/com/course/registration/
├── client/
│   ├── management/
│   │   ├── ManagementApp.java
│   │   ├── controller/ManagementController.java
│   │   └── service/ManagementService.java
│   ├── tcp/TcpClient.java
│   └── udp/UdpClient.java
└── server/
    └── udp/UDPServer.java
```

## Những gì bộ mock đã có
- TCP client dùng Socket, gửi JSON một dòng và đọc JSON response một dòng.
- Management JavaFX có màn hình đăng nhập, xem lớp học phần, mở/đóng lớp, cập nhật sĩ số và xem danh sách đăng ký.
- UDP client đăng ký IP/port với UDP server và nhận notification.
- UDP server lưu endpoint của student client và broadcast khi Management mở lớp thành công.

## Cần thống nhất với TCP Server trước khi tích hợp
Bộ code gửi request bằng JSON dạng:
```json
{"type":"LOGIN","data":{"username":"admin01","password":"..."}}
```
Tên request đang quy ước:
- `LOGIN`
- `GET_COURSES`
- `GET_COURSE_SECTIONS`
- `OPEN_SECTION`
- `CLOSE_SECTION`
- `UPDATE_SECTION_CAPACITY`
- `GET_SECTION_REGISTRATIONS`

Server cần bổ sung các request quản trị tương ứng và trả `Response` cùng cấu trúc `{success, message, data}`. `GET_COURSE_SECTIONS` cần trả thêm `courseId`; danh sách đăng ký nên có `studentId`, `studentCode`, `fullName`, `registrationId`, `status`.

UDP message quy ước:
- Student -> Server: `REGISTER|studentId`
- Server -> Student: `COURSE_OPENED|sectionId|sectionCode|courseName`

UDP port mặc định: server `5001`, Student Client tự bind một UDP port khả dụng (port `0` để hệ điều hành cấp tự động). Có thể đổi trong `common/config` hoặc truyền qua constructor.

## Quan trọng khi ghép vào project
1. `TcpClient` là module dùng chung; Student Client và Management Client đều gọi module này. Nếu project đã có `StudentClient` hoạt động ổn, Nhi không tạo thêm một protocol khác; hãy giữ đúng JSON và có thể đổi tên class theo chuẩn nhóm.
2. Các tên request quản trị chỉ là quy ước mock, phải thêm vào enum/request dispatcher ở TCP Server.
3. `ManagementApp` là JavaFX Application riêng để chạy độc lập lúc phát triển. Khi tích hợp login chung, có thể chuyển `ManagementController` thành màn hình được điều hướng từ app login chính.
4. Không chạy `ManagementApp` thay cho `ServerMain`; phải chạy Server trước.
5. Code là scaffold để bạn triển khai tiếp, không phải bản production. Cần kiểm tra package/class thực tế trong project và chỉnh constructor/API cho khớp.

## Chạy
- Chạy `ServerMain`.
- Chạy `ManagementApp` để test Management UI.
- Chạy Student Client để test UDP nhận thông báo.
