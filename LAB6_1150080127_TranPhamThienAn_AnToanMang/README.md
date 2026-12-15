Họ và tên: **Trần Phạm Thiên Ân**  
MSSV: **1150080127**  
Lớp: **11_ĐH_CNPM2**  
Tên bài LAB: **Lab 6 - An toàn mạng và giám sát hệ thống**

## Nội dung đã thực hiện

- Tạo ba bậc web server, kiểm tra HTTP 200/404, trang HTML và đổi tiêu đề h1.
- Hỏi ARP gateway và đối chiếu IP/MAC với `arp -a`.
- Bắt TCP trên loopback, nhận biết S/SA/A và cổng tạm của client.
- Kiểm tra cổng 80, 443, 8080 trước/sau khi dừng web server.
- Bắt ping, đọc Type 8/0, sửa bản sao payload ICMP rồi tính lại độ dài/checksum; không phát gói đã sửa.
- Ghi ba mẫu giám sát hệ thống; gửi và nhận thật ba tin CPU/RAM qua Telegram. Có chạy thêm nhánh Local và giao diện Tkinter kiểm tra cổng.

## Kết quả thực hiện

- Server trả 200 cho `/`, `/admin` và 404 cho `/missing` ở bậc 2, 3; bậc 1 trả cùng nội dung 200.
- Gateway trong phản hồi ARP khớp dòng tương ứng của `arp -a`.
- TCP có S/SA/A của cặp cổng 61352 và 8080 trong ảnh.
- Cổng 8080 đổi từ OPEN sang CLOSED (refused) khi dừng server.
- Bản sao ICMP có payload `LAB6_MODIFIED`, IP len 41; lưu thành PCAP cục bộ.
- Ba tin Telegram nhận được khớp ba dòng Sent. Nhánh Local chỉ tạo bản tin tại máy, không gửi tin thật.

## Lưu ý để Giảng viên kiểm tra hoặc chạy lại

1. Dùng Python 3.12 và VS Code. Mở thư mục `Lab06_1150080127` sau khi giải nén. Cài thư viện trong `requirements.txt` vào môi trường ảo trên máy chạy.
2. Bản thực hành này dùng macOS, loopback `lo0` và libpcap. Windows dùng Npcap theo Word; các hàm chọn loopback vẫn có nhánh `npf_loopback`. File kiểm tra môi trường hiện kiểm tra libpcap của Mac.
3. Chạy lệnh từ thư mục chứa `requirements.txt`. Trên Mac:

```sh
python3.12 -m venv .venv
.venv/bin/python -m pip install -r requirements.txt
.venv/bin/python kiem_tra_moi_truong.py
```

Trên Windows dùng `py -3.12 -m venv .venv` và `.venv\Scripts\python.exe` thay cho `.venv/bin/python`.

4. Chạy web server ở Terminal A, giữ Terminal đó mở. Chạy các phần kiểm tra ở Terminal B. Dừng server cũ trước khi đổi bậc để tránh trùng cổng.

```sh
.venv/bin/python webserver/webserver-html.py
.venv/bin/python netcapture/network_capture.py
.venv/bin/python portscanner/port_scanner.py
```

5. Bắt ICMP: chạy `icmp/icmp_listen.py` trước, sau đó `ping -c 4 127.0.0.1` ở Terminal khác trên Mac; Windows dùng `ping -n 4 127.0.0.1`. Chạy `icmp/icmp_change.py` sau khi có gói gốc. Nếu chưa có PCAP gốc, chương trình dùng gói luyện tập ngoại tuyến; đó không phải gói bắt thật.
6. Trên Mac, bắt gói cần quyền BPF. Nếu bị Permission denied, dùng tài khoản có quyền để cấp quyền thích hợp hoặc chạy riêng script bắt gói bằng sudo với đúng Python của .venv. Không cần chạy toàn bộ VS Code bằng sudo.
7. ARP chỉ thử gateway của Wi-Fi gia đình/hotspot được phép. Mã có hỏi xác nhận trước khi chạy.
8. `monitor/monitor.py` tạo ba mẫu và tự ghi log trên máy chạy. Log, PCAP sẽ được sinh lại; chúng không có sẵn trong ZIP.
9. Telegram cần bot của người chạy. Gửi `/start` cho bot, chạy `monitor/get_chat_id.py`, `monitor/send_test.py`, rồi `monitor/monitor-bot.py`. Nhập token ở lời nhắc ẩn và Chat ID khi được hỏi. Không lưu các giá trị này vào mã nguồn.
10. Nếu không dùng Telegram, chạy `monitor/monitor-bot-offline.py` để tạo ba bản tin Local. Kết quả Local không chứng minh việc gửi/nhận Telegram thật.
11. Giao diện mở rộng: chạy `mo_rong/port_gui.py`, bấm Quét khi server bật và sau khi server dừng.
