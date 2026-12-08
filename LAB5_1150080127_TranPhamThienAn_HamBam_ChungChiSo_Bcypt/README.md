Họ và tên: Trần Phạm Thiên Ân 
MSSV: 1150080127 
Lớp: 1_ĐH_CNPM2 
Tên bài LAB: Lab 5 - Hàm băm, chứng chỉ X.509 và BCrypt

## Nội dung đã thực hiện

- Băm văn bản bằng MD5, SHA-1, SHA-256 và SHA-512; thử thay nội dung để so sánh kết quả.
- Băm tệp SHA-256, lưu tệp `.sha256` rồi kiểm tra MATCH/MISMATCH khi sửa và khôi phục nội dung.
- Tạo chứng chỉ X.509 tự ký cho `lab5.local`, lưu PEM và đọc lại bằng OpenSSL trên Mac.
- Băm mật khẩu bằng BCrypt; thử đúng/sai mật khẩu, salt mới và mật khẩu ngắn.
- Kết nối SQL Server, lưu lịch sử băm, thông tin chứng chỉ; đăng ký và đăng nhập tài khoản ứng dụng bằng BCrypt.
- Có menu để mở các phần và bộ test chức năng trong Test Packages.

## Kết quả thực hiện

- Project build thành công; 13 test tự động đều pass.
- MD5 của `abc` khớp mẫu; các hàm SHA có độ dài 40/64/128 ký tự HEX.
- Tệp ban đầu MATCH, sau khi sửa MISMATCH, khôi phục thì MATCH.
- Chứng chỉ dùng RSA 2048 bit, SHA256withRSA; đọc lại PEM khớp dữ liệu đã tạo.
- BCrypt xác minh đúng/sai mật khẩu; hai lần băm dùng salt khác nhau.
- Kiểm tra SQL: 6 dòng lịch sử băm, 2 tài khoản BCrypt và 1 dòng thông tin chứng chỉ.


## Các lưu ý để giảng viên kiểm tra hoặc chạy lại bài

1. Dùng JDK 17 hoặc 21, NetBeans 20 trở lên và Maven. Lần build đầu cần Internet để tải thư viện trong `pom.xml`.
2. NetBeans → File → Open Project → chọn `LAB5_HamBam` → Clean and Build → Run Project. Lớp chính: `week_05.frm_Menu`.
3. Chuẩn bị SQL Server, bật kết nối TCP với cổng máy chủ `14333`. Máy em dùng SQL Server trong Docker; trên Windows có thể dùng SQL Server và SSMS.
4. Đăng nhập bằng tài khoản quản trị, chạy `03_SQL_SERVER/01_TAO_CSDL.sql`.
5. Chạy `02_TAO_TAI_KHOAN.sql` trong **SQLCMD Mode**. Trước khi chạy, thêm dòng `:setvar LabPassword "MAT_KHAU_TU_DAT"` ở đầu cửa sổ truy vấn, thay phần trong dấu ngoặc kép bằng mật khẩu tự đặt. Đây là biến dùng tại máy chạy, không lưu mật khẩu thật vào repository. Nếu login `lab5_user` đã có thì script giữ nguyên mật khẩu cũ.
6. Trên menu → Kết nối SQL Server: server `127.0.0.1`, port `14333`, database `LAB5_HamBam`, user `lab5_user`, nhập mật khẩu vừa đặt rồi Test Connection. Sau đó mở các phần từ **cùng menu**. Run File các form riêng sẽ tạo chương trình riêng, không dùng chung cấu hình kết nối.
7. Làm các thao tác băm, tạo chứng chỉ và đăng ký tài khoản thử nghiệm rồi chạy `03_KIEM_TRA.sql` để xem ba bảng. Database mới tạo sẽ chưa có dữ liệu minh chứng của máy em. Username/mật khẩu BCrypt trên form là tài khoản ứng dụng, khác tài khoản SQL `lab5_user`.
8. Phần File Hash có thể chọn `DuLieuMau/hopdong.txt`, Verify Hash để thấy MATCH. Sửa nội dung, giữ nguyên `.sha256` rồi Verify lại để thấy MISMATCH.
9. Chứng chỉ mẫu chỉ có khóa công khai. Trên Mac/Linux có thể đọc bằng `openssl x509 -in DuLieuMau/lab5_certificate.crt -text -noout`; trên Windows có thể mở `.crt` hoặc dùng `certutil -dump`.

## Chạy bộ test

Trong NetBeans, nhấp phải project → **Test**. Chạy riêng một lớp bằng cách nhấp phải lớp trong **Test Packages → week_05 → Test File**. Có 4 lớp, tổng cộng 13 test:

- `HashUtilTest`: 4 test MD5/SHA.
- `FileHashUtilTest`: 3 test băm và kiểm tra tệp.
- `SSLUtilTest`: 3 test chứng chỉ.
- `BCryptUtilTest`: 3 test mật khẩu.

Các test này không cần SQL Server và chỉ tạo tệp trong thư mục tạm. Phần SQL được kiểm tra qua giao diện, script và kết quả JDBC ghi trong `KetQuaKiemThu.txt`.

Nếu chạy từ Terminal, vào thư mục `LAB5_HamBam`:

```sh
mvn clean test
mvn package
mvn org.codehaus.mojo:exec-maven-plugin:3.1.0:java -Dexec.mainClass=week_05.frm_Menu
```
