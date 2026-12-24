# DT002 · Xây dựng quy trình mã hóa lai AES-GCM kết hợp RSA-OAEP cho trao đổi tệp

- **Sinh viên:** Trần Phạm Thiên Ân — MSSV: `1150080127` — Lớp: `11_ĐH_CNPM2`
- **Học phần:** An toàn và Bảo mật Hệ thống thông tin
- **Giảng viên hướng dẫn:** ThS. Phạm Trọng Huynh

## Tổng quan

Dự án triển khai quy trình mã hóa lai giữa hai đầu gửi nhận độc lập (**Alice** và **Bob**) chạy trên Java 21:

- **Mã hóa dữ liệu:** `AES-256-GCM` (mặc định, gói `SECP v1`) và `ChaCha20-Poly1305` (đối chứng, gói `SECP v2`); khóa phiên mới 256 bit, nonce 96 bit, tag xác thực 128 bit.
- **Bọc khóa phiên:** `RSA-2048-OAEP` (`SHA-256`, `MGF1-SHA-256`, label rỗng).
- **Xác thực người gửi:** lớp phong bì chữ ký `SSP2` dùng `RSA-2048-PSS` (`SHA-256`, `MGF1-SHA-256`, salt 32 byte); khóa công khai đối tác được ghim sau khi đối chiếu vân tay SHA-256 trên SPKI DER.
- **Tùy chọn biến thể:** nén `GZIP` trước khi mã hóa (có giới hạn giải nén tối đa 20 MiB).


## Yêu cầu môi trường

- **JDK 21**
- **Apache Maven 3.9+**
- **Python 3.9+**
- **OpenSSL / LibreSSL** (cho kiểm thử liên thông OAEP trong JUnit)

## Cài đặt và chạy chương trình

### 1. Chạy toàn bộ kiểm thử JUnit (168 tests)

```sh
mvn clean test
```

### 2. Khởi chạy demo hai đầu Alice và Bob

Khởi tạo bộ khóa thử nghiệm cục bộ **một lần duy nhất** (nhập mật khẩu ẩn tối thiểu 12 ký tự):

```sh
python3 scripts/final_demo.py init
```

Chạy đồng thời hai tiến trình với hai kho khóa riêng biệt:

```sh
python3 scripts/final_demo.py run
```

- **Alice (người gửi):** `http://127.0.0.1:8081`
- **Bob (người nhận):** `http://127.0.0.1:8082`
- Nhấn `Ctrl+C` ở cửa sổ terminal để dừng cả hai đầu.

Luồng sử dụng nhanh:
1. Ở cả Alice và Bob, xuất chứng thư `.cer` công khai, đối chiếu vân tay SHA-256 rồi nhập chứng thư đối tác.
2. Trên Alice, chọn tệp cần gửi, chọn thuật toán (`AES-256-GCM` hoặc `ChaCha20-Poly1305`), tùy chọn nén `GZIP`, bấm **Mã hóa & ký** rồi tải file `.secpkg`.
3. Trên Bob, tải file `.secpkg` lên, bấm **Kiểm tra chữ ký** rồi **Xác minh & giải mã**, đối chiếu mã SHA-256 của tệp khôi phục.
4. Có thể mở tab **Kiểm chứng NIST** để chạy trực tiếp 140 ca đối chiếu vector chuẩn NIST ACVP.


## Kết quả chính (`artifacts/corpus-20261208T013158Z/`)

- **140/140** vector NIST ACVP đạt (120 ca `AES-256-GCM` + 20 ca `KTS-OAEP SHA-256`).
- **168/168** bài kiểm thử JUnit 5 đạt (`BUILD SUCCESS`).
- **14/14** nhóm kiểm tra HTTP/Chrome đạt.
- **48/48** ca kiểm thử an toàn khớp kỳ vọng (gồm cả `replay` và `nonce-reuse` để minh họa giới hạn).
- **31/32** tệp công khai giữ lại sau loại trùng SHA-256 (`Calgary/pic` trùng `Canterbury/ptt5`); **930** phép đo AEAD thô + **3.720** phép đo toàn pipeline = **4.650** lượt khôi phục đúng từng byte.

