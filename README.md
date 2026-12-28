# Góc Giải Đố (Water Sort 3D)

**Góc Giải Đố** là ứng dụng game giải đố offline trên Android, được xây dựng bằng **Kotlin**, **Jetpack Compose** và **Compose Canvas** (không dùng ảnh trong game, không game engine, không quảng cáo, không quyền `INTERNET`).

Bản đầu là trò **Water Sort 3D** (xếp nước phân loại). Bản v2 nâng cấp thành hub **4 trò giải đố** có chế độ chơi riêng, chơi Hành trình và mức Khó ngẫu nhiên.

## Ý tưởng

- **Water Sort 3D (gốc):** sắp xếp các lớp chất lỏng nhiều màu vào đúng từng ống nghiệm sao cho mỗi ống chỉ chứa **duy nhất một màu đầy đủ (4 lớp)** hoặc **để trống**. Hiệu ứng thủy tinh 3D giả lập, nhấc ống, nghiêng rót nước theo miệng ống, mặt nước luôn nằm ngang theo trọng lực.
- **Góc Giải Đố (v2):** gom thêm 3 trò puzzle (Nối Ống, Trượt Số, Tắt Đèn) và chế độ **Hành trình** 10 chương xen kẽ các trò, để người chơi không bị lặp một kiểu mãi.

## Tính năng chính (Water Sort 3D)

- **Đồ họa thủy tinh 3D giả lập (Compose Canvas)**:
  - Ống nghiệm trong suốt đáy tròn bán cầu, miệng loe 3D, dải phản sáng trắng bên trái, bóng mờ bên phải và vệt mặt nước (meniscus) nổi khối.
  - Bảng **10 màu phân biệt thân thiện với người mù màu** trên nền gradient tối dịu mắt.
  - Tự động sắp xếp thành **1 hoặc 2 hàng căn giữa** phù hợp mọi màn hình điện thoại dọc.
- **Hoạt ảnh mượt mà (~60 fps)**:
  - Nhấc ống mượt mà khoảng `30dp` khi chọn và hạ xuống khi bỏ chọn.
  - Rung ngang ngắn ở ống đích khi rót sai luật (không tính bước).
  - Chuỗi hoạt ảnh rót nước (~`900ms`): ống bay từ vị trí đang nhấc tới cạnh ống đích → nghiêng quanh miệng ống → dòng chảy rơi xuống → mức nước ống nguồn hạ xuống / ống đích dâng lên → quay về vị trí cũ.
  - Khi nghiêng, **mặt nước luôn nằm ngang** theo trọng lực (không xoay cứng theo ống) và lượng nước được giữ nguyên.
  - Tự động khóa thao tác chạm khi hoạt ảnh đang chạy.
- **10 màn chơi tăng dần độ khó (có số liệu kiểm chứng)**:
  - Từ **Màn 1** (2 màu + 2 ống rỗng) đến **Màn 10** (9 màu + 2 ống rỗng).
  - Số bước tối thiểu để thắng tăng dần: 7, 10, 13, 15, 18, 19, 21, 25, 26, 31.
  - Bộ giải **BFS** chứng minh màn giải được và tìm số bước tối thiểu; JUnit test kiểm tra cả hai.
- **Tiện ích**: **Hoàn tác (Undo)** không giới hạn, **Chơi lại (Restart)**, **Thêm ống** hỗ trợ (1 lần/màn), lưu tiến trình ngoại tuyến bằng Jetpack DataStore + `kotlinx.serialization` (màn cao nhất, kỷ lục bước, lịch sử điểm).

## Bản v2: Góc Giải Đố (4 trò + Hành trình)

Màn hình đầu tiên là **Góc Giải Đố** để chọn trò:

- **Xếp Nước** (water sort, trò chính của bài tập) có thêm:
  - **Chơi lại từ đầu**: khóa lại màn 2-10 và xóa kỷ lục 10 màn (có hộp thoại xác nhận). Lịch sử điểm vẫn giữ.
  - **Khó ngẫu nhiên**: mỗi ván là một màn mới 10 màu, 12 ống. Bộ giải BFS kiểm tra màn giải được và cần ít nhất 32 bước trước khi cho chơi; tạo màn chạy ở luồng nền, có giới hạn số lần thử nên không thể bị treo.
  - Chấm 1-3 sao theo số bước so với lời giải ngắn nhất.
- **Nối Ống**: xoay ô để nước chảy khắp lưới, không để đầu ống nào hở. Màn tạo từ cây khung ngẫu nhiên nên luôn có lời giải.
- **Trượt Số**: trượt dãy ô về đúng thứ tự. Màn được xáo bằng nước đi hợp lệ nên luôn giải được (có test kiểm tra tính chẵn lẻ).
- **Tắt Đèn**: chạm để đảo đèn hình chữ thập. Bộ giải đại số tuyến tính GF(2) tìm số lần bấm ít nhất để chấm sao.
- Mỗi trò có Hoàn tác, Chơi lại, số bước chuẩn, kỷ lục và chấm sao.

**Hành trình**: 10 chương × 5 màn, các trò xen kẽ nhau.

- Mỗi trò có thang độ khó 1-10 tính từ thông số của trò đó (Xếp nước: số màu và số bước tối thiểu; Nối ống: kích thước lưới; Trượt số: kích thước bảng và số lần xáo; Tắt đèn: kích thước và số lần bấm).
- Chương c có độ khó nền c. Bốn màn đầu là bốn trò khác nhau với độ lệch 0, +1, -1, +1 (đường cong răng cưa: sau màn khó có màn nhẹ hơn).
- Màn 5 ghép hai trò liền nhau, dùng chung số bước cho phép (gấp đôi tổng số bước chuẩn).
- Qua hết 5 màn và có ít nhất 9/15 sao mới mở chương sau.

Hoạt ảnh: ống nhấc lên bằng lò xo, nước sánh sềnh rồi lặng dần sau khi rót, giọt nước bắn ở chỗ dòng chảy chạm mặt nước, ô ống xoay có quán tính, nước lan dần từ nguồn, đèn lóe sáng khi bật, pháo giấy rơi theo trọng lực khi thắng.

## Cách build và chạy trong Android Studio

1. Mở Android Studio bản ổn định mới (hỗ trợ AGP 9.1 và Kotlin 2.4).
2. Chọn **File → Open** và trỏ đến thư mục gốc của dự án.
3. Đợi Gradle đồng bộ thư viện (khai báo trong `gradle/libs.versions.toml`).
4. Chọn máy ảo (AVD) hoặc điện thoại Android (`minSdk 24` trở lên).
5. Nhấn **Run ▶**.

Ghi chú về khóa ký (signing): AI Studio tự cấp file `debug.keystore` khi build trên web, nhưng file này không có trong repo. Bản cũ bắt buộc phải có file đó nên build trên máy cá nhân bị lỗi. Bản hiện tại chỉ dùng file khi nó tồn tại; nếu không có, Android Studio dùng khóa debug mặc định.

Chạy kiểm thử đơn vị:

```bash
./gradlew :app:testDebugUnitTest
```

## Ảnh chụp màn hình

| Trang chủ Góc Giải Đố | 4 trò trong Góc Giải Đố | Chơi Hành trình | Xếp Nước (trang chủ) |
| :---: | :---: | :---: | :---: |
| ![Home](images/screenshot_home.png) | ![4 trò](images/screenshot_home_games.png) | ![Hành trình](images/screenshot_journey.png) | ![Xếp Nước](images/screenshot_water_home.png) |

| Chọn màn Xếp Nước | Đang chơi Xếp Nước | Nối Ống | Trượt Số |
| :---: | :---: | :---: | :---: |
| ![Levels](images/screenshot_levels.png) | ![Game](images/screenshot_game.png) | ![Nối Ống](images/screenshot_pipes.png) | ![Trượt Số](images/screenshot_slide.png) |

| Tắt Đèn | Lịch sử điểm |
| :---: | :---: |
| ![Tắt Đèn](images/screenshot_lights.png) | ![History](images/screenshot_history.png) |

### Demo chơi game (MuMu)

![Demo chơi game trên MuMu](images/06-demo-choi-game.gif)

## Cấu trúc thư mục chính

```text
app/src/main/java/
└── com/khai/watersort/
    ├── MainActivity.kt              # Entry point Single Activity (edge-to-edge)
    ├── logic/                       # Logic Water Sort thuần Kotlin (không import Android)
    │   ├── Tube.kt
    │   ├── GameState.kt
    │   ├── GameEngine.kt
    │   ├── LevelData.kt
    │   ├── Levels.kt
    │   └── WaterSortSolver.kt
    ├── geometry/                    # Hình học thuần Kotlin: mặt nước nằm ngang khi ống nghiêng
    │   └── LiquidGeometry.kt
    ├── games/                       # Định danh game, sao, 3 trò mới + Hành trình
    │   ├── GameId.kt / Stars.kt
    │   ├── pipes/                   # Nối Ống (PipeModels/PipeGenerator/PipeLevels)
    │   ├── slide/                   # Trượt Số (SlideModels/SlideGenerator/SlideLevels)
    │   ├── lights/                  # Tắt Đèn (LightsModels/LightsGenerator/LightsLevels)
    │   └── journey/                 # Hành trình (JourneyModels/JourneyLevels)
    ├── data/                        # Lưu trữ ngoại tuyến Jetpack DataStore + JSON
    │   ├── ScoreEntry.kt
    │   ├── PlayerProgress.kt
    │   └── ProgressRepository.kt
    ├── viewmodel/                   # MVVM ViewModel + StateFlow
    │   ├── GameUiState.kt / GameViewModel.kt / ProgressViewModel.kt
    │   ├── PipeViewModel.kt / SlideViewModel.kt / LightsViewModel.kt
    │   └── JourneyViewModel.kt
    └── ui/
        ├── theme/                   # Bảng màu & Typography
        ├── components/              # Canvas 3D tubes, background, dialog
        ├── screens/                 # Hub, Journey, Home/Levels/Game (Water Sort), History
        │   └── ... (PipeScreen/SlideScreen/LightsScreen)
        └── WaterSortNavHost.kt      # Navigation Compose type-safe
app/src/test/java/com/khai/watersort/
├── logic/WaterSortLogicTest.kt      # Luật rót, thắng, hoàn tác, chơi lại, 10 màn giải được
├── logic/LevelDifficultyTest.kt     # Số bước tối thiểu tăng dần từ màn 1 tới màn 10
├── logic/RandomLevelsTest.kt        # Màn khó ngẫu nhiên giải được, không bị treo
├── games/MiniGamesLogicTest.kt      # Luật và màn chơi của Nối Ống, Trượt Số, Tắt Đèn
├── games/JourneyAndDifficultyTest.kt # Thang độ khó, chấm sao, bộ giải Tắt Đèn, mở khóa Hành trình
└── geometry/LiquidGeometryTest.kt   # Diện tích nước giữ nguyên khi nghiêng, góc rót hợp lý
```

## Tác giả

- **Họ tên:** Trần Văn Khải
- **Mã sinh viên:** K235480106035
- **Lớp:** K59.KTP
