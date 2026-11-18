Họ và tên: Trần Phạm Thiên Ân  
MSSV: 1150080127  
Lớp: 11_ĐH_CNPM2  
Tên bài LAB: Lab 2 - Mã hóa đối xứng hiện đại

Nội dung đã thực hiện:

- Làm các form Java Swing cho DES, TripleDES, AES, RC4, Twofish và AES-CTR bằng NetBeans và Maven.
- Thêm chức năng đăng ký, đăng nhập và Ticket cho form AES. Thông tin tài khoản được lưu bằng salt và giá trị băm PBKDF2 trong SQL Server.
- Làm chức năng mở và lưu file bản mã. Với Twofish và AES-CTR, file lưu thêm IV hoặc nonce để mở lại được, không lưu khóa mã hóa chung file.
- Làm bài AES-CBC bằng Python với giao diện Tkinter.
- Nối các form vào menu chính, lưu và xem lịch sử thao tác trong SQL Server.
- Thêm bộ test chức năng cơ bản cho từng bài và kiểm tra lại trước khi nộp.

Kết quả thực hiện:

- Các thuật toán mã hóa và giải mã lại được dữ liệu thử. RC4 với Plaintext và Key cho đúng bản mã HEX BBF316E8D940AF0AD3.
- TripleDES báo lỗi khi khóa chỉ có 23 byte. AES-GCM báo lỗi xác thực khi sai khóa hoặc bản mã bị sửa.
- Đăng ký và đăng nhập được tài khoản sinhvien01; form AES hiển thị Ticket sau khi đăng nhập.
- Kết nối được database LAB2_MaHoaHienDai, ghi dữ liệu vào app_users và crypto_history, xem lại được trên form lịch sử và Azure Data Studio.
- Bộ test Java có 30 ca, chạy đạt 30/30, không có lỗi hay ca bị bỏ qua. Phần Python chạy self-test có sẵn trong bài và nhận được SELF-TEST OK.
- Kết quả, hình ảnh và phần nhận xét được trình bày trong [báo cáo Word](1150080127_TranPhamThienAn_LAB2_MaHoaHienDai.docx).

Các lưu ý cần thiết để giảng viên có thể kiểm tra hoặc chạy lại bài:

**1. Chạy chương trình Java**

- Cần JDK 17 hoặc 21, NetBeans từ bản 20 trở lên. Lần đầu cần Internet để Maven tải thư viện.
- Chuẩn bị SQL ở mục 2 trước lần build có chạy toàn bộ test, vì UserDaoTest cần database thật.
- Trong NetBeans chọn File → Open Project → mở thư mục LAB2_MaHoaHienDai → Clean and Build → Run Project.
- Lớp chạy chính là week_02.frm_Menu. Các file .form nằm cạnh .java để mở lại bằng GUI Builder.
- Nếu dùng Terminal, mở tại thư mục LAB2_MaHoaHienDai rồi chạy:

```sh
mvn clean package
mvn org.codehaus.mojo:exec-maven-plugin:3.1.0:java -Dexec.mainClass=week_02.frm_Menu
```

**2. Tạo database và tài khoản SQL**

- Cần Microsoft SQL Server đang chạy và mở kết nối TCP tại cổng 14333. Em dùng SQL Server 2022 Express trong Docker trên Mac, quản lý bằng Azure Data Studio. Có thể dùng SQL Server và SSMS trên Windows.
- Đăng nhập bằng tài khoản quản trị rồi chạy 03_SQL_SERVER/01_Tao_CSDL.sql để tạo LAB2_MaHoaHienDai, app_users và crypto_history.
- Chạy 02_Tao_Tai_Khoan_SQL.sql trong chế độ SQLCMD, cung cấp biến **LabPassword** bằng mật khẩu do người chạy tự đặt. Trên SSMS bật Query → SQLCMD Mode; trên Azure Data Studio bật Enable SQLCMD. Có thể khai báo biến bằng `:setvar LabPassword "<mật khẩu tự đặt>"` trong cửa sổ query khi thực thi, không ghi giá trị thật vào file nộp.
- Script 02 tạo login lab2_user và cấp quyền theo tài liệu. Nếu login đã tồn tại thì script giữ nguyên mật khẩu cũ.
- Trên form Kết nối SQL, điền Server 127.0.0.1, Port 14333, Database LAB2_MaHoaHienDai, User lab2_user và mật khẩu vừa đặt, sau đó Test Connection.
- Mật khẩu SQL không được lưu trong gói bài. Những giá trị khóa mã hóa minh họa trong test và ảnh là dữ liệu thử của bài thực hành, không phải mật khẩu đăng nhập SQL.
- Sau khi chạy bài, dùng 03_Kiem_Tra_Du_Lieu.sql để xem dữ liệu. Script tạo database không chèn sẵn tài khoản sinhvien01 hay các dòng lịch sử trong ảnh; muốn có dữ liệu thì Register và chạy các chức năng trong chương trình.

**3. Chạy bộ test Java trong NetBeans**

- Mở Test Packages → week_02 → nhấp phải file tương ứng → Test File; hoặc nhấp phải project → Test để chạy chung.
- UserDaoTest cần SQL Server và hai bảng đã tạo. Khi chạy, test hỏi mật khẩu SQL của lab2_user; nhập mật khẩu trên máy kiểm tra. Có thể cung cấp qua biến môi trường LAB2_DB_PASSWORD nếu chạy bằng Terminal.

- Nếu dùng Terminal:

```sh
mvn test
```

- Kết quả chi tiết được Maven sinh trong target/surefire-reports sau khi chạy.

**4. Chạy phần Python**

- Cần Python 3.10 trở lên có Tkinter. Với Python cài từ python.org, Tkinter thường đi kèm bộ cài; với Homebrew Python 3.12 trên Mac có thể cài bằng `brew install python-tk@3.12`.
- Mở Terminal tại LAB2_Python. Trên Mac:

```sh
python3.12 -m venv .venv
source .venv/bin/activate
python -m pip install cryptography
python aes_cbc_gui.py
```

- Trên Windows:

```bat
py -m venv .venv
.venv\Scripts\activate
python -m pip install cryptography
python aes_cbc_gui.py
```

- Chạy phần tự kiểm thử có sẵn của Python:

```sh
python aes_cbc_gui.py --self-test
```

- Kết quả đúng: `SELF-TEST OK`. Không cần file test Python riêng.
