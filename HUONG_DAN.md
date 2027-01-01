# Chi Tiêu: cài và dùng

App đọc thông báo của VCB Digibank, VietinBank iPay, MoMo rồi tự ghi sổ. Dữ liệu chỉ nằm trên máy, app không xin quyền Internet.

## 1. Cài lên Pixel 9 Pro

GitHub tự build APK mỗi khi mã nguồn thay đổi, tệp nằm ở mục **Releases** của kho.

Play Protect chặn cài app có quyền đọc thông báo từ trình duyệt, trình quản lý file, ứng dụng nhắn tin. Hai cách cài còn lại:

- **Obtainium**: cài ứng dụng Obtainium, dán địa chỉ kho GitHub, bấm cài. Một số dự án khác ghi nhận cách này chạy được; cần thử trên máy thật.
- **Cáp USB**: bật Gỡ lỗi USB, chạy `adb install -r ChiTieu.apk` trên máy tính, rồi tắt Gỡ lỗi USB và Tùy chọn cho nhà phát triển ngay. App ngân hàng sẽ tự thoát nếu còn bật.

Muốn build trên máy tính thì mở thư mục này bằng Android Studio và bấm **Run**. Bản build tại máy dùng khóa ký khác, không cài đè lên bản từ GitHub được.

## 2. Bật lần đầu

1. Mở app, cho phép gửi thông báo.
2. Chạm **Mở quyền**, bật Chi Tiêu. Nếu máy báo "Cài đặt bị hạn chế", làm theo hướng dẫn ngay trong app.
3. **Cài đặt → Thử đọc một thông báo giả**. Khoảng 3 giây sau phải hiện "Đọc đúng".
4. Bật thông báo biến động số dư trong app VCB và VietinBank.
5. Chuyển thử 1.000đ từ mỗi ngân hàng và trả thử một khoản nhỏ bằng MoMo.
6. Nhập ngân sách, khoản cố định và hạn mức từng nhóm.

Nếu Pixel dừng app chạy nền: **Cài đặt → Ứng dụng → Chi Tiêu → Mức sử dụng pin → Không hạn chế**.

## 3. App tính thế nào

- Chỉ loại **Chi** được cộng vào tổng. Thu, chuyển nội bộ và "không tính" thì không.
- Ngân hàng chuyển tiền sang MoMo không phải là chi. Khoản chi nằm ở thông báo MoMo. Hai thông báo cùng số tiền, cách nhau dưới 3 phút (nạp ví: 10 phút) thì tự ghép; không thấy cặp thì app hỏi.
- Thông báo MoMo có nhiều số tiền khác nhau luôn phải chờ bạn kiểm tra.
- VCB và VietinBank có hai khoản ngược chiều, cùng số tiền, cách nhau dưới 10 phút: app hỏi có phải chuyển nội bộ không, và vẫn tính là chi cho tới khi bạn trả lời.
- Hôm nay còn được tiêu = (ngân sách − khoản cố định chưa trả − đã chi trước hôm nay) ÷ số ngày còn lại − đã chi hôm nay.
- Thông báo có mã OTP, mã PIN, mật khẩu bị bỏ ngay, không lưu.
- Mốc 2, 3 và 10 phút là mức thử. Sau 2 tuần dùng, xem lại các khoản app hỏi sai để chỉnh trong `BoMay.java`.

## 4. Giữ dữ liệu

Sao lưu hằng tuần trong **Cài đặt → Sao lưu** và lưu tệp ra Google Drive. Tệp sao lưu không mã hóa, nên đừng chia sẻ.
Giữ tệp khóa ký và mật khẩu khóa ở nơi an toàn, ngoài GitHub. Mất khóa thì bản sau phải gỡ app cũ mới cài được, và dữ liệu sẽ mất nếu chưa sao lưu.

## 5. Sửa app

| Muốn sửa | Tệp |
|---|---|
| Mẫu thông báo ngân hàng, MoMo | `app/src/main/java/com/lincoln/chitieu/DocThongBao.java` |
| Luật ghép, chống đếm trùng | `.../BoMay.java` |
| Lưu trữ | `.../KhoSqlite.java` |
| Thông báo hỏi nhóm | `.../ThongBao.java` |
| Giao diện | `app/src/main/assets/app.js`, `kieu.css` |

Thử phần lõi trên máy tính (cần JDK 17 trở lên), chạy trong thư mục `ChiTieu`:

```
javac -encoding UTF-8 -d kiem-thu/ra app/src/main/java/com/lincoln/chitieu/GiaoDich.java app/src/main/java/com/lincoln/chitieu/Kho.java app/src/main/java/com/lincoln/chitieu/DocThongBao.java app/src/main/java/com/lincoln/chitieu/BoMay.java kiem-thu/ChayThu.java
java -cp kiem-thu/ra com.lincoln.chitieu.ChayThu
```

Kết quả đúng là `67 đúng, 0 sai`.

Thử cả app trên máy ảo Android: trên GitHub vào **Actions → Thử trên máy ảo → Run workflow**, hoặc đẩy lên nhánh `thu-may-ao`. Kết quả đúng là `0 mục sai`.
