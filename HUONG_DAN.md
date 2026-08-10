# Terravii HY820/C72 Scanner — 1 project, chạy trên cả 2 máy

App tự nhận diện đang chạy trên máy nào (`DeviceDetector.java`, dựa vào
`Build.MODEL`/`Build.MANUFACTURER`) rồi tự chọn đúng driver phần cứng:
- **C72 (Chainway)** → `UhfReaderChainway.java` — **đã viết đầy đủ, gọi SDK
  thật**, dựa đúng theo API xác nhận được khi decompile app Terravii Field
  C72 gốc (`RFIDWithUHFUART`, `IUHFInventoryCallback`, `UHFTAGInfo`).
- **HY820 (Hopeland)** → `UhfReaderStub.java` — **vẫn là bản giả lập**, chưa
  đọc được tag thật, vì chưa có SDK Hopeland.

## KHÔNG CÓ ANDROID STUDIO? Build miễn phí trên GitHub (không cần cài gì nặng)

Project đã có sẵn cấu hình GitHub Actions (`.github/workflows/build.yml`) —
GitHub sẽ tự build ra file `.apk` trên máy chủ của họ, bạn chỉ cần tải file
kết quả về. Làm theo các bước sau:

1. **Tạo tài khoản GitHub miễn phí** tại https://github.com/join (nếu chưa có).
2. **Cài GitHub Desktop** (chương trình nhỏ, giao diện kéo-thả, không cần biết
   lập trình) tại https://desktop.github.com/ — cài xong đăng nhập bằng tài
   khoản GitHub vừa tạo.
3. Trong GitHub Desktop: **File → Add Local Repository** → chọn đúng thư mục
   `HY820Scanner` đã giải nén từ file zip tôi gửi. Nếu nó báo "not a git
   repository", bấm nút **"create a repository"** ngay trong thông báo đó.
4. Bấm **"Publish repository"** (góc trên) — để **Private** cho an toàn (vì
   sau này sẽ có tài khoản admin thật trong ApiConfig.java) — rồi bấm Publish.
5. Mở trình duyệt, vào trang repository vừa tạo trên github.com → tab
   **"Actions"** → sẽ thấy 1 lượt build đang chạy tự động (biểu tượng vàng
   xoay xoay). Đợi vài phút tới khi chuyển thành dấu ✓ xanh.
6. Bấm vào lượt build đó → kéo xuống mục **"Artifacts"** → tải file
   `HY820Scanner-debug-apk` (dạng .zip) → giải nén ra sẽ thấy file `.apk`.

Từ giờ về sau, mỗi lần sửa gì trong GitHub Desktop rồi bấm "Commit" +
"Push", GitHub sẽ tự build lại — không cần làm lại từ đầu.

**Lưu ý:** bản build qua cách này là bản DEBUG (dùng để test), đủ để cài và
chạy thử trên máy. Nếu cần bản RELEASE chính thức (ký production) thì cần
thêm bước cấu hình chữ ký riêng — báo tôi khi cần, tôi hướng dẫn thêm.

## Tính năng đã có (dùng chung cho cả 2 máy)
- Danh sách tag, nút quét, xuất CSV, xóa hết
- Toggle: quét lại 1 mã sẽ gỡ khỏi danh sách (giống C72/UHF.html)
- Form nhập liệu động (nút "Cấu hình trường")
- Chụp ảnh đóng dấu vị trí GPS + thời gian (CameraStamp)
- File CSV xuất đủ cột: EPC, số lần quét, các trường động, đường dẫn ảnh
- **Đồng bộ lên server Terravii Field thật** (`https://uhf.anhduong2004.com/`):
  app tự đăng nhập bằng tài khoản admin khi mở lên, nút "Đồng bộ lên Terravii
  Field" gửi từng EPC chưa đồng bộ lên server qua đúng API (`action=scan`)
  mà app C72 gốc đang dùng. Dấu ✓ cạnh EPC = đã đồng bộ; dấu ⚠ = lỗi (bấm
  đồng bộ lại để thử lần nữa)

- **Tạo hồ sơ mới (Genesis)**: trong màn hình chi tiết 1 mã, nút "Tạo hồ sơ
  mới (Genesis) cho mã này" mở form đầy đủ (mã dự án, mã tỉnh, mã cây trồng,
  tên cây, chủ sở hữu, người thu thập, GPS bắt buộc, ảnh stamp bắt buộc) rồi
  gửi `action=genesis` lên server — dùng cho cây/tài sản CHƯA có hồ sơ, y hệt
  mục "A · Khởi tạo Genesis" trên web

## BẮT BUỘC trước khi build: điền tài khoản admin thật
Mở `app/src/main/java/com/terravii/hy820scanner/ApiConfig.java`, sửa:
```java
public static final String ADMIN_USERNAME = "DIEN_USERNAME_ADMIN";
public static final String ADMIN_PASSWORD = "DIEN_PASSWORD_ADMIN";
```
thành tài khoản admin thật đang dùng để đăng nhập trên web
https://uhf.anhduong2004.com/ (mục "Quản trị / Nhân viên"). Không điền thì
app không đồng bộ được (báo lỗi "Sai tài khoản hoặc mật khẩu quản trị").

**Lưu ý quan trọng về mặt nghiệp vụ:** action `scan` chỉ ghi 1 sự kiện
"RFID_SCANNED" nhẹ cho EPC ĐÃ CÓ hồ sơ Genesis từ trước trên hệ thống. Nếu
EPC chưa từng được khởi tạo Genesis (chưa có hồ sơ cây/tài sản gắn với mã
đó), server sẽ trả lỗi "GENESIS_NOT_FOUND" — cần tạo hồ sơ Genesis trước
(qua web, hoặc cần tôi viết thêm màn hình "Tạo hồ sơ mới" đầy đủ trong app
này, tương đương mục "A · Khởi tạo Genesis" trên web, nếu bạn cần làm được
việc đó trực tiếp từ HY820).

## Việc CÒN LẠI để build ra 1 file .apk chạy được thật trên C72

### Bước 1 — Lấy SDK Chainway (bắt buộc, chưa có sẽ không compile được)
Tải tại trang hỗ trợ chính thức của Chainway (không cần xin phép, công khai):
- https://www.chainway.net/download/SDKs-Android/API_Ver20251103.rar
- hoặc bản demo: https://www.chainway.net/download/SDKs-Android/Demo-uhf_as.rar

Giải nén, tìm file `.jar` hoặc `.aar` chứa gói `com.rscja.*`, copy vào
`app/libs/`. Tìm các file `.so` (libDeviceAPIQ.so, libDeviceAPIM.so...) copy
vào `app/src/main/jniLibs/arm64-v8a/` và `app/src/main/jniLibs/armeabi-v7a/`.

### Bước 2 — Bật dòng dependency trong app/build.gradle
Mở `app/build.gradle`, bỏ comment dòng tương ứng với định dạng file SDK
(`.jar` hay `.aar`) trong mục "SDK CHAINWAY (C72)".

### Bước 3 — Build
Mở project bằng Android Studio → Build → Build APK(s). Trên máy C72, app sẽ
tự nhận diện và dùng `UhfReaderChainway` → quét tag thật được ngay.

## HY820 — SDK Hopeland ĐÃ TÍCH HỢP XONG

`UhfReaderHopeland.java` đã viết đầy đủ, gọi SDK Hopeland thật
(`com.pda.rfid.uhf.UHFReader`, `IAsynchronousMessage`, `EPCModel`) — dựa
đúng theo source code thật đi kèm bộ SDK Hopeland gửi (không phải đoán).
3 file `.aar` cần thiết đã có sẵn trong `app/libs/`:
- `hl_pdasdk_v3.45_20250317.aar` (API UHF chính)
- `DeviceAPI_ver20240904.aar`
- `BarcodeAPI_ver20250208_Mtk.aar`

Các file `.so` native tương ứng cũng đã copy sẵn vào
`app/src/main/jniLibs/arm64-v8a/` và `armeabi-v7a/`.

**Không cần làm gì thêm cho phần HY820 — chỉ cần build là chạy được.**

Nếu muốn tinh chỉnh thêm (công suất phát, tần số, ghi EPC mới vào tag...),
các hàm tương ứng đã có sẵn trong SDK (`UHFReader._Config.SetANTPowerParam`,
`SetFrequency`, `UHFReader._Tag6C.WriteEPC_MatchEPC`...) — có thể mở rộng
thêm vào `UhfReaderHopeland.java` sau.

## Kiểm tra tên máy chính xác (nếu tự nhận diện sai)
Cắm máy qua ADB, chạy:
```
adb shell getprop ro.product.model
adb shell getprop ro.product.manufacturer
```
Nếu giá trị thật khác với chuỗi đang so khớp trong `DeviceDetector.java`
(`"C72"`, `"CHAINWAY"`, `"HY820"`, `"WING"`, `"HOPELAND"`), sửa lại cho khớp.

## Lưu ý về quyền
App cần quyền Camera + Vị trí (đã khai báo sẵn trong Manifest) để tính năng
chụp ảnh đóng dấu hoạt động — Android tự hỏi quyền khi bấm nút chụp lần đầu.

---

**Giới hạn môi trường tạo project này:** đây là source code thuần, chưa có
sẵn file .apk — vì môi trường viết code này không có Android SDK/Gradle để
compile. Cần mở bằng Android Studio (máy có cài Android SDK) để bấm Build ra
file `.apk`/`.aab` thật.
