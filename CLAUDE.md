# Chi Tiêu (Android, Java thuần + WebView)

- Chỉ dùng API có sẵn của Android, không thêm thư viện ngoài nếu chưa hỏi Lincoln.
- Không thêm quyền INTERNET. Không lưu OTP, số dư, số tài khoản.
- `DocThongBao` và `BoMay` không được import `android.*`, để chạy thử được bằng `kiem-thu/ChayThu.java`. Sửa hai tệp này thì thêm ca thử và chạy lại (lệnh trong HUONG_DAN.md).
- Chữ từ thông báo là dữ liệu không tin cậy: trong `app.js` chỉ chèn bằng `h(...)`/textContent, không dùng innerHTML.
- Đổi cấu trúc bảng: tăng số phiên bản trong `KhoSqlite` và viết `onUpgrade`, không xóa bảng cũ.
- Mẫu VCB, VietinBank lấy từ nguồn công khai; mẫu MoMo là phỏng đoán. Ưu tiên mẫu thật Lincoln gửi.
