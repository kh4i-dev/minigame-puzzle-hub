# Nhật ký thực hiện — Water Sort 3D

**Sinh viên:** Trần Văn Khải — **MSSV:** K235480106035 — **Lớp:** K59.KTP
**Học phần:** Phát triển ứng dụng trên thiết bị di động (Android)
**Ngày thực hiện:** 27/12/2026

---

## Bước 1. Ý tưởng ban đầu và các yêu cầu đặt ra

Ý tưởng: làm một **game giải đố xếp nước phân loại (water sort puzzle)** theo phong cách **3D giả lập**, chạy **hoàn toàn offline** (không backend, không API, không quyền `INTERNET`) để nộp bài tập vibe coding.

Các yêu cầu đặt ra với AI:

- Ngôn ngữ **Kotlin**, giao diện **Jetpack Compose**, toàn bộ đồ họa game vẽ bằng **Compose Canvas** (không dùng ảnh, không game engine).
- Vẽ ống nghiệm **bo tròn đáy, miệng loe**, các **lớp nước màu**, hiệu ứng **nhấc ống** khi chọn và **nghiêng ống khi rót** (mặt nước luôn nằm ngang theo trọng lực).
- **10 màn chơi tăng dần độ khó** (từ 2 màu đến 9 màu + 2 ống rỗng), đếm số bước đi.
- Nút **Hoàn tác (Undo)**, **Chơi lại (Restart)**, thêm **1 ống rỗng hỗ trợ** mỗi màn.
- Lưu **màn cao nhất** và **lịch sử điểm** trên máy (DataStore).
- Toàn bộ UI tiếng Việt.

Quá trình trao đổi ý tưởng với AI (được đề xuất thêm các ý tưởng quiz ôn tập, Pomodoro nhưng chốt chọn water sort):

![Trao đổi ý tưởng với AI](images/01-y-tuong-prompt.png)

## Bước 2. Trao đổi với công cụ AI và prompt cuối cùng

Sau khi chốt ý tưởng, tôi yêu cầu AI viết lại thành một **prompt hoàn chỉnh bằng tiếng Anh** (AI sinh thuật ngữ kỹ thuật và unit test chính xác hơn), chia thành từng mục rõ ràng để AI Studio không bỏ sót yêu cầu.

Prompt cuối cùng dùng cho Google AI Studio (trích):

```text
Build a complete, offline Android game project: a 3D-looking water sort puzzle.
Tech: Kotlin, Jetpack Compose, all game graphics drawn with Compose Canvas
(no images, no game engine, no internet, no ads, no analytics, no INTERNET permission).

PROJECT SETUP (must open and build in Android Studio without edits):
- Gradle Kotlin DSL (settings.gradle.kts, build.gradle.kts, app/build.gradle.kts),
  version catalog libs.versions.toml.
- Recent stable AGP and Kotlin with the Compose compiler plugin, Compose BOM, Material 3.
- compileSdk 37, targetSdk 37, minSdk 24. Package: com.khai.watersort. App name: "Water Sort 3D"
- Include gradle/wrapper/gradle-wrapper.properties, gradle.properties, .gitignore for Android.
- Architecture: single Activity, MVVM (ViewModel + StateFlow), Navigation Compose.
  Keep game logic in pure Kotlin classes with no Android imports so it can be unit tested.
- Score history: highest level reached at the top, then a list of completed games,
  newest first; button to clear history with a confirm dialog. All UI text in Vietnamese.

ALSO GENERATE
- README.md in Vietnamese: app name, idea, main features, how to build and run
  in Android Studio, screenshot placeholders, author section.
- Unit tests for pour rules, win check, undo, and level solvability.
```

## Bước 3. Sinh mã nguồn bằng Google AI Studio

Dán prompt trên vào **Google AI Studio → Build an Android app**. Gemini sinh toàn bộ dự án trong khoảng **6 phút 45 giây**: cấu hình project, logic game thuần Kotlin + **bộ giải BFS** kèm unit test kiểm chứng cả 10 màn đều giải được, lưu tiến trình DataStore, vẽ ống 3D bằng Canvas, 4 màn hình tiếng Việt, README và test.

![AI Studio sinh code](images/02-aistudio-sinh-code.png)

## Bước 4. Push mã nguồn lên GitHub

Từ AI Studio dùng tính năng **GitHub sync**, tạo repo **`kh4i-dev/minigame-puzzle-hub`** và đẩy mã nguồn lên. Sau đó tiếp tục cập nhật **nhánh `v2`** (sửa build, độ khó màn chơi và hiệu ứng nghiêng ống).

![Push mã nguồn lên GitHub](images/03-push-github.png)

## Bước 5. Pull (clone) về máy và biên dịch ra APK

Clone repo về thư mục bài tập `E:\HOC TAP\Bai-Tap\minigame-puzzle-hub`, checkout nhánh `v2`. Trên máy cài **Android SDK** (platform 37, build-tools 36.0.0), tạo `debug.keystore` cho signing debug (AI Studio không sinh được file nhị phân này), rồi biên dịch bằng **Gradle** — cùng hệ build mà Android Studio dùng:

```bash
git clone https://github.com/kh4i-dev/minigame-puzzle-hub
./gradlew assembleDebug
```

Kết quả **BUILD SUCCESSFUL**, APK debug ~18.9 MB tại `app/build/outputs/apk/debug/app-debug.apk`.

![Biên dịch APK bằng Gradle](images/04-android-studio-build.png)

## Bước 6. Chạy thử ứng dụng trên máy ảo

Cài APK lên máy ảo **MuMu Player** (Android 15) qua `adb install -r`, kết nối `127.0.0.1:16384`, mở app `com.khai.watersort`:

![App chạy trên máy ảo MuMu](images/05-app-chay-tren-dien-thoai.png)

Demo điều khiển chơi game trực tiếp trên máy ảo (nhấn Bắt đầu chơi, chọn — rót nước giữa các ống):

![Demo chơi game trên MuMu](images/06-demo-choi-game.gif)

## Bước 7 (cập nhật). Nâng cấp v2: Góc Giải Đố

Sau khi bản Water Sort 3D chạy ổn, tiếp tục trao đổi với AI để nâng cấp thành **Góc Giải Đố** gồm **4 trò** (Xếp Nước, Nối Ống, Trượt Số, Tắt Đèn), thêm chế độ **Hành trình** 10 chương, **Khó ngẫu nhiên** cho Xếp Nước, nút **Chơi lại từ đầu** và rung nhẹ khi rót/thắng. Các thay đổi nằm trên nhánh `v2` rồi được gộp vào `main`; bản APK được build lại và cài lên máy ảo MuMu để chụp ảnh.

![Góc Giải Đố - trang chủ](images/screenshot_home.png)

![4 trò trong Góc Giải Đố](images/screenshot_home_games.png)

![Chế độ Hành trình](images/screenshot_journey.png)

![Chọn màn chơi Xếp Nước](images/screenshot_levels.png)

![Đang chơi Xếp Nước](images/screenshot_game.png)

| Nối Ống | Trượt Số | Tắt Đèn |
| :---: | :---: | :---: |
| ![Nối Ống](images/screenshot_pipes.png) | ![Trượt Số](images/screenshot_slide.png) | ![Tắt Đèn](images/screenshot_lights.png) |

![Lịch sử điểm](images/screenshot_history.png)
