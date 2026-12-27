# Water Sort 3D

**Water Sort 3D** là trò chơi giải đố xếp nước phân loại offline trên Android, được xây dựng hoàn toàn bằng **Kotlin**, **Jetpack Compose** và vẽ đồ họa 3D giả lập trực tiếp bằng **Compose Canvas** (không dùng hình ảnh trong game, không game engine, không quảng cáo, không quyền `INTERNET`).

## Ý tưởng

Người chơi sắp xếp các lớp chất lỏng nhiều màu vào đúng từng ống nghiệm sao cho mỗi ống chỉ chứa **duy nhất một màu đầy đủ (4 lớp)** hoặc **để trống**. Trò chơi mang lại trải nghiệm thư giãn với hiệu ứng thủy tinh phản sáng 3D, hoạt ảnh nhấc ống, nghiêng rót nước theo đầu miệng ống và dòng chảy mượt mà ~60 fps.

## Tính năng chính

- **Đồ họa thủy tinh 3D giả lập (Compose Canvas)**:
  - Ống nghiệm trong suốt đáy tròn bán cầu, miệng loe 3D, dải phản sáng trắng bên trái, bóng mờ bên phải và vệt mặt nước (meniscus) nổi khối.
  - Bảng **10 màu phân biệt thân thiện với người mù màu** trên nền gradient tối dịu mắt.
  - Tự động sắp xếp thành **1 hoặc 2 hàng căn giữa** phù hợp mọi màn hình điện thoại dọc.
- **Hoạt ảnh mượt mà (~60 fps)**:
  - Nhấc ống mượt mà khoảng `30dp` khi chọn và hạ xuống khi bỏ chọn.
  - Rung ngang ngắn ở ống đích khi rót sai luật (không tính bước).
  - Chuỗi hoạt ảnh rót nước (~`900ms`): ống bay từ vị trí đang nhấc tới cạnh ống đích → nghiêng quanh miệng ống → dòng chảy rơi xuống → mức nước ống nguồn hạ xuống / ống đích dâng lên → quay về vị trí cũ.
  - Khi nghiêng, **mặt nước luôn nằm ngang** theo trọng lực (không xoay cứng theo ống) và lượng nước được giữ nguyên. Góc nghiêng tự tính theo lượng nước: ống đầy nghiêng khoảng 50°, gần cạn nghiêng gần 90°, giống rót thật.
  - Tự động khóa thao tác chạm khi hoạt ảnh đang chạy.
- **10 màn chơi tăng dần độ khó (có số liệu kiểm chứng)**:
  - Từ **Màn 1** (2 màu + 2 ống rỗng) đến **Màn 10** (9 màu + 2 ống rỗng).
  - Số bước tối thiểu để thắng tăng dần qua từng màn: 7, 10, 13, 15, 18, 19, 21, 25, 26, 31.
  - Bộ giải **BFS** duyệt hết mọi trạng thái nên vừa chứng minh màn giải được, vừa tìm ra số bước tối thiểu; JUnit test kiểm tra lại cả hai điều này.
- **Tiện ích đầy đủ**:
  - **Hoàn tác (Undo)** không giới hạn kèm khôi phục số bước đi.
  - **Chơi lại (Restart)** đưa màn hiện tại về trạng thái ban đầu.
  - **Thêm ống (Add Tube)** thêm 1 ống rỗng hỗ trợ (dùng 1 lần mỗi màn).
  - **Lưu tiến trình ngoại tuyến** với Jetpack DataStore (Preferences) và `kotlinx.serialization` JSON: màn cao nhất đã mở khóa, kỷ lục bước đi từng màn, và lịch sử hoàn thành (mới nhất trước, có hộp thoại xác nhận khi xóa).
- **4 màn hình hoàn toàn tiếng Việt**: Trang chủ, Chọn màn, Chơi game, Lịch sử điểm.
- **Kiến trúc chuẩn**: Single Activity, MVVM (`ViewModel` + `StateFlow`), Navigation Compose type-safe, tách biệt hoàn toàn logic game thuần Kotlin để dễ dàng kiểm thử đơn vị.

## Cách build và chạy trong Android Studio

1. Mở Android Studio bản ổn định mới (hỗ trợ AGP 9.1 và Kotlin 2.4).
2. Chọn **File → Open** và trỏ đến thư mục gốc của dự án.
3. Đợi Gradle đồng bộ thư viện (khai báo trong `gradle/libs.versions.toml`).
4. Chọn máy ảo (AVD) hoặc điện thoại Android (`minSdk 24` trở lên).
5. Nhấn **Run ▶**.

Ghi chú về khóa ký (signing): AI Studio tự cấp file `debug.keystore` khi build trên web, nhưng file này không có trong repo. Bản cũ bắt buộc phải có file đó nên build trên máy cá nhân bị lỗi. Bản hiện tại chỉ dùng file khi nó tồn tại; nếu không có, Android Studio dùng khóa debug mặc định.

Chạy kiểm thử đơn vị (luật rót, điều kiện thắng, hoàn tác, độ khó tăng dần, cả 10 màn giải được, hình học mặt nước khi nghiêng):

```bash
./gradlew :app:testDebugUnitTest
```

## Ảnh chụp màn hình (Screenshot placeholders)

| Trang chủ | Chọn màn chơi | Đang chơi game | Lịch sử điểm |
| :---: | :---: | :---: | :---: |
| `![Home](docs/screenshot_home.png)` | `![Levels](docs/screenshot_levels.png)` | `![Game](docs/screenshot_game.png)` | `![History](docs/screenshot_history.png)` |

## Cấu trúc thư mục chính

```text
app/src/main/java/
└── com/khai/watersort/
    ├── MainActivity.kt              # Entry point Single Activity (edge-to-edge)
    ├── logic/                       # Logic thuần Kotlin (không import Android)
    │   ├── Tube.kt
    │   ├── GameState.kt
    │   ├── GameEngine.kt
    │   ├── LevelData.kt
    │   ├── Levels.kt
    │   └── WaterSortSolver.kt
    ├── geometry/                    # Hình học thuần Kotlin: mặt nước nằm ngang khi ống nghiêng
    │   └── LiquidGeometry.kt
    ├── data/                        # Lưu trữ ngoại tuyến Jetpack DataStore + JSON
    │   ├── ScoreEntry.kt
    │   ├── PlayerProgress.kt
    │   └── ProgressRepository.kt
    ├── viewmodel/                   # MVVM ViewModel + StateFlow
    │   ├── GameUiState.kt
    │   ├── GameViewModel.kt
    │   └── ProgressViewModel.kt
    └── ui/
        ├── theme/                   # Bảng màu & Typography (Outfit + Be Vietnam Pro)
        ├── components/              # Compose Canvas 3D tubes, background, win dialog
        ├── screens/                 # Home, Levels, Game, History
        └── WaterSortNavHost.kt      # Navigation Compose type-safe
app/src/test/java/com/khai/watersort/
├── logic/WaterSortLogicTest.kt      # Luật rót, thắng, hoàn tác, chơi lại, 10 màn giải được
├── logic/LevelDifficultyTest.kt     # Số bước tối thiểu tăng dần từ màn 1 tới màn 10
└── geometry/LiquidGeometryTest.kt   # Diện tích nước giữ nguyên khi nghiêng, góc rót hợp lý
```

## Tác giả

- **Họ tên:** Trần Văn Khải
- **Mã sinh viên:** K235480106035
- **Lớp:** K59.KTP
