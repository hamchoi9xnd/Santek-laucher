# Santek Native Launcher (Build APK online bằng GitHub Actions)

## Hướng dẫn 4 bước lấy file APK (không cần cài Android Studio)
1. Giải nén file `SantekLauncher_GitHubActions.zip`.
2. Lên **github.com**, tạo 1 repository mới (ví dụ: `SantekLauncher`).
3. Upload toàn bộ các file và thư mục bên trong `SantekLauncher` (nhớ giữ nguyên thư mục ẩn `.github/workflows/build.yml`).
4. Vào tab **Actions** trên GitHub -> chọn workflow **Build Santek APK** -> bấm **Run workflow** (hoặc nó tự chạy ngay khi push) -> đợi ~2 phút -> tải file **SantekLauncher-APK** (`app-debug.apk`) về USB và cài lên màn Santek MTK.
