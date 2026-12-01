# Flappy Studio

<p align="left">
  <img src="app/src/main/res/drawable/img_flappy_icon.png" alt="Flappy Studio Icon" width="96" />
</p>

Game Flappy Bird cho phép thay đổi hình ảnh **con chim** và **vật cản** trực tiếp bằng ảnh trong thư viện của máy.

## Tính năng nổi bật

- Chọn ảnh từ thư viện máy cho **Con chim** và **Vật cản** qua Android Photo Picker (không yêu cầu quyền truy cập bộ nhớ rộng).
- Tùy chỉnh khung cắt chim (*Tròn*, *Bo góc*, *Nguyên ảnh*) và kiểu hiển thị vật cản (*Vừa khung*, *Xếp lặp*, *Kéo giãn*).
- Lưu kỷ lục và giao diện tùy chỉnh cục bộ bằng Jetpack DataStore.
- 3 mức độ khó (*Dễ*, *Chuẩn*, *Khó*), 4 chủ đề bầu trời (*Tự động*, *Ban ngày*, *Hoàng hôn*, *Ban đêm*) và âm thanh retro bật/tắt nhanh.

## Cách build file APK tự động trên GitHub

1. Tải toàn bộ mã nguồn dự án này lên repository GitHub của bạn (nhánh `main` hoặc `master`).
2. Mở tab **Actions** trên GitHub -> chọn workflow **Build Android APK** (tự chạy mỗi khi push code, hoặc nhấn **Run workflow** để chạy thủ công).
3. Sau khi workflow hoàn tất, tải file `FlappyStudio-debug-apk` ở mục **Artifacts** bên dưới trang kết quả để nhận file `app-debug.apk` cài trực tiếp lên điện thoại Android.
