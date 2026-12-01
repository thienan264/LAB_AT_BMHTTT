Họ và tên: Trần Phạm Thiên Ân
MSSV: 1150080127
Lớp: 11_ĐH_CNPM2
Tên bài LAB: Lab 4 - Trao đổi khóa Diffie–Hellman và TCP Socket

## Nội dung đã thực hiện

- Tạo project Java Maven `LAB4_DHSocket`, package `week_04`, có menu mở các form của bài.
- Tạo khóa Alice/Bob, trao đổi khóa công khai qua `A.pub`, `B.pub`, tính bí mật chung và so sánh vân tay.
- Dẫn xuất khóa DES, thử mã hóa/giải mã tiếng Việt bằng DESCS và thử trường hợp sai khóa.
- Chạy Socket bằng dòng lệnh và bằng giao diện Swing. Hai phía bắt tay DH rồi gửi thông điệp mã hóa AES-GCM qua TCP.
- Thử ngắt/kết nối lại, gửi nhiều thông điệp và kết nối khi Server chưa Start.
- Kết nối SQL Server, ghi sự kiện vào `dbo.EventHistory` và xem lịch sử.

## Kết quả thực hiện

- Alice và Bob có cùng vân tay `96DBCCB35728BAC2`, khóa DES hai bên khớp nhau.
- DESCS giải mã đúng thông điệp “Xin chào mã hoá des bằng khoá chung !!!!”. Sai khóa thì báo lỗi.
- Client CLI gửi `Lab 4 DHSocket`, Server giải mã lại đúng nội dung.
- Client giao diện gửi “Đây là thông điệp”, Server nhận và giải mã đúng; có sự kiện SEND/RECEIVE trong SQL.
- Truy vấn lúc kiểm tra có **25 sự kiện**, gồm **22 SUCCESS và 3 FAIL**, khớp ảnh lịch sử trong báo cáo.
- Bộ test chạy đạt **11/11**, không thất bại, không lỗi, không bỏ qua. Bản project nộp đã `clean package` thành công bằng JDK 21, Java release 17.


## Các lưu ý để thầy cô kiểm tra hoặc chạy lại bài

**1. Mở project**

- Dùng JDK 17 hoặc 21 và NetBeans từ bản 20 trở lên. File → Open Project → chọn thư mục `LAB4_DHSocket`.
- Clean and Build rồi Run Project. Lớp chính là `week_04.frm_Menu`. Lần đầu cần Internet để Maven tải thư viện.
- Các file `.form` nằm cạnh `.java`, có thể mở lại bằng GUI Builder.

**2. Chuẩn bị SQL**

- Môi trường em dùng là SQL Server trong Docker, kết nối từ Mac qua `127.0.0.1,14333`. Công cụ truy vấn là Azure Data Studio; có thể dùng SSMS trên Windows với cùng database.
- Đăng nhập bằng tài khoản quản trị, chạy `03_SQL_SERVER/01_Tao_CSDL.sql`.
- Chạy `02_Tao_User_SQL.sql` trong **SQLCMD Mode**, cung cấp biến `LabPassword` bằng mật khẩu tự đặt. Có thể khai báo tạm `:setvar LabPassword "MAT_KHAU_TU_DAT"` ở đầu cửa sổ query rồi thay giá trị trước khi chạy. Không lưu mật khẩu thật vào bài nộp.
- Script tạo login `lab4_user`, user trong `LAB4_DHSocket` và cấp SELECT/INSERT trên `dbo.EventHistory`. Nếu login đã tồn tại thì script không đổi mật khẩu cũ.
- Run Project → Kết nối SQL Server: server `127.0.0.1`, port `14333`, database `LAB4_DHSocket`, user `lab4_user`, nhập mật khẩu vừa đặt rồi Test Connection.
- Mở các form từ chính menu đó để dùng chung cấu hình SQL và lưu lịch sử. Các form chạy riêng bằng Run File là các tiến trình khác nhau, không chia sẻ cấu hình đã nhập.
- Chạy `03_Kiem_Tra.sql` để đối chiếu lịch sử. Các script không xóa dữ liệu cũ.

**3. Chạy Alice – Bob và DESCS**

1. Alice → Generate, sau đó Bob → Generate.
2. Alice → Bob's Key Display; Bob → Alice's Key Display.
3. Cả hai → Make Secret Key, kiểm tra hai vân tay giống nhau.
4. Cả hai → Encrypt Secret Key để tạo khóa DES.
5. Mở DESCS, Open Alice's Key → nhập thông điệp → Encrypt. Open Bob's Key → Decrypt để kiểm tra. Save File/Open File dùng lưu và nạp bản mã.

Thư mục `data_lab4` được tạo khi chạy, nằm trong thư mục làm việc của chương trình. Chạy các form từ cùng project. Không cần chuẩn bị sẵn khóa; bài nộp không kèm `A.txt`/`B.txt` chứa khóa phiên.

**4. Chạy Socket**

- CLI: Run File `socket_Server.java` trước, sau đó Run File `socket_Client.java`. Gõ thông điệp vào Output phía Client; gõ `exit` để ngắt. Dừng Server bằng nút Stop đỏ trong Output.
- Giao diện: mở Socket Server → Start ở port `12345`; mở Socket Client → host `127.0.0.1`, port `12345` → Connect → nhập thông điệp → Send to Server.
- Dùng Disconnect rồi Stop trước khi đóng các form. Dừng Server CLI cũ trước khi Start Server giao diện, vì hai chương trình không thể cùng nghe cổng 12345.

**5. Chạy bộ test trong NetBeans**

- Nhấp phải project → **Test** (Test Project); hoặc Test Packages → `week_04` → nhấp phải một lớp → **Test File**.
- `KeyExchangeTest`: 3 ca trao đổi khóa, dẫn xuất khóa và lưu/đọc tệp trao đổi.
- `DESCSTest`: 3 ca mã hóa/giải mã tiếng Việt, IV ngẫu nhiên và kiểm tra độ dài khóa.
- `SocketProtocolTest`: 3 ca truyền TCP thật, khóa mới theo phiên và phát hiện bản mã bị sửa. Test tự chọn cổng trống, không dùng cố định 12345.
- `HistoryDaoTest`: 2 ca kết nối/đọc SQL. Cần bật SQL Server và tạo database/user trước; sẽ hiện hộp nhập mật khẩu `lab4_user` nếu chưa có biến môi trường `LAB4_DB_PASSWORD`. Test SQL không ghi hay xóa lịch sử.
- Khi dùng máy SQL khác, có thể đặt các biến `LAB4_DB_SERVER`, `LAB4_DB_PORT`, `LAB4_DB_NAME`, `LAB4_DB_USER`.
- Test tệp dùng tên riêng và chỉ dọn các tệp do chính test tạo; không ghi đè dữ liệu thực hành. Test không tự bấm toàn bộ giao diện.


