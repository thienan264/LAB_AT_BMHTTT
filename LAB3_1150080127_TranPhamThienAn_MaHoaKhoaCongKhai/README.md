Họ và tên: Trần Phạm Thiên Ân
MSSV: 1150080127 
Lớp: 11_ĐH_CNPM2 
Tên bài LAB: Lab 3 - Mã hóa khóa công khai

## Nội dung đã thực hiện

- Tạo project Java Maven trong package `week_03`, có menu mở các form RSA, ECC, RSA + AES, ECDSA, kết nối SQL và xem lịch sử.
- Chạy RSA ở cửa sổ Output với hai cỡ khóa 2048 và 3072 bit, ghi bảng so sánh trong báo cáo.
- Thử RSA-OAEP, ECC dùng ECDH + HKDF + AES-GCM, hệ mã lai RSA + AES và chữ ký ECDSA.
- Thử lưu/nạp khóa, dùng sai khóa, sửa thông điệp và sửa bản mã.
- Kết nối database `LAB3_MaHoaKhoaCongKhai`, ghi và đọc `dbo.History`.
- Thêm bộ test chức năng trong Test Packages để có thể chạy lại bằng NetBeans.

## Kết quả thực hiện

- RSA 2048 và 3072 đều giải mã đúng `HELLO RSA`. Hai lần chạy ghi trong báo cáo tạo khóa lần lượt mất 302 ms và 492 ms; bản mã dài 344 và 512 ký tự Base64. Giới hạn bản rõ là 190 và 318 byte UTF-8.
- Mã hóa cùng `HELLO RSA` hai lần bằng cùng khóa cho hai bản mã khác nhau; giải mã lại đều đúng.
- ECC giải mã đúng `HELLO ECC`, nạp lại khóa thử nghiệm được; dùng sai khóa thì giải mã thất bại.
- RSA-AES mã hóa/giải mã được trên form. Ca test tự động kiểm tra nguyên văn **1.700 ký tự** và phát hiện dữ liệu AES-GCM bị sửa. Ảnh form chụp văn bản ngắn hơn, không dùng ảnh đó để khẳng định độ dài trên 1.000 ký tự.
- ECDSA xác minh `THONG DIEP A` là VALID; đổi thành `THONG DIEP B` hoặc đổi khóa xác minh thì INVALID.
- Ảnh truy vấn SQL lúc 10:38 ghi nhận 26 dòng lịch sử, có cả thao tác thành công và thất bại.
- Bộ test chạy đạt **17/17**, không lỗi, không thất bại, không bỏ qua. Project `clean package` thành công bằng JDK 21, Java release 17.

## Các lưu ý để thầy cô kiểm tra hoặc chạy lại bài

**1. Mở chương trình Java**

- Dùng JDK 17 hoặc 21 và NetBeans từ bản 20 trở lên. Mở project trong thư mục `LAB3_MaHoaKhoaCongKhai`.
- Clean and Build rồi Run Project. Lớp chính là `week_03.frm_Menu`.
- Bài 3.1: nhấp phải `RSADemo.java` → Run File. Nhập `2048` hoặc `3072`, sau đó nhập `HELLO RSA` vào cửa sổ Output.
- Các bài còn lại mở từ menu. Lần đầu Maven cần Internet để tải thư viện.

**2. Chuẩn bị SQL**

- Cần SQL Server đang chạy và có thể kết nối từ máy chạy Java. Môi trường em dùng là SQL Server trong Docker trên Mac, địa chỉ `127.0.0.1,14333`; Azure Data Studio dùng thay SSMS.
- Đăng nhập bằng tài khoản quản trị, chạy `03_SQL_SERVER/01_Tao_CSDL.sql`.
- Chạy `02_Tao_TaiKhoan_LAB.sql` bằng tài khoản quản trị trong **SQLCMD Mode** và cung cấp biến `LabPassword`. Trong cửa sổ query có thể khai báo tạm `:setvar LabPassword "MAT_KHAU_TU_DAT"` trước nội dung script, thay giá trị bằng mật khẩu tự đặt. Không lưu mật khẩu thật vào bài đưa lên GitHub.
- Script tạo login `lab3_user` và cấp SELECT/INSERT trên `dbo.History`. Nếu login đã có thì script giữ nguyên mật khẩu hiện tại.
- Mở form Kết nối SQL: server `127.0.0.1`, port `14333`, database `LAB3_MaHoaKhoaCongKhai`, user `lab3_user`, nhập mật khẩu vừa đặt rồi Test Connection.
- Kết nối trước khi thao tác để lưu lịch sử. Chạy `03_KiemTra_LichSu.sql` để đối chiếu dữ liệu và thống kê. Script không xóa lịch sử cũ.

**3. Chạy bộ test**

- NetBeans: nhấp phải project → **Test** (Test Project); hoặc vào Test Packages → `week_03` → nhấp phải lớp test → **Test File**.
- Có 5 lớp: `RSACipherTest` (5 ca), `ECCCipherTest` (3 ca), `RSA_AES_CipherTest` (3 ca), `ECCSignatureTest` (4 ca), `HistoryDaoTest` (2 ca).
- Bốn lớp test mật mã tự tạo khóa thử nghiệm và không cần SQL. Test lưu/nạp ECC dùng tệp tạm, không cần chuẩn bị khóa sẵn.
- `HistoryDaoTest` cần database và login đã được tạo ở bước 2. Khi chạy sẽ hiện hộp nhập mật khẩu `lab3_user`. Hai ca này chỉ kiểm tra kết nối/đọc lịch sử, không thêm hay xóa dòng nào.
- Nếu máy SQL có địa chỉ khác, có thể đặt biến môi trường `LAB3_DB_SERVER`, `LAB3_DB_PORT`, `LAB3_DB_NAME`, `LAB3_DB_USER`; mặc định là cấu hình của bài.
- Test kiểm tra các lớp xử lý; không tự bấm toàn bộ giao diện. Ảnh thực hành trong báo cáo minh chứng thao tác form và ghi lịch sử.

Chạy bằng Terminal tại thư mục project cũng được:

```sh
mvn clean package
```

Khi chạy Terminal không có giao diện để nhập mật khẩu, đặt biến môi trường `LAB3_DB_PASSWORD` trước khi chạy. Maven sinh kết quả ở `target/surefire-reports`; thư mục `target` không đưa vào Git.

**4. Khóa và mật khẩu**

- Khóa dùng trong ảnh và test là khóa thử nghiệm. Ảnh trong `ANH` đã che phần khóa riêng; không kèm tệp chứa khóa riêng.
- Mật khẩu SQL chỉ nhập khi chạy, không đặt sẵn trong mã Java hay script nộp.
- Mã thuật toán và form dựa trên bài hướng dẫn. `pom.xml` sửa định dạng địa chỉ XML khi copy và thêm JUnit; hai nhánh lỗi SIGN/VERIFY của form ECDSA bổ sung ghi lịch sử thất bại.
