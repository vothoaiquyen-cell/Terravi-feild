package com.terravii.hy820scanner;

import android.os.Build;

/**
 * Chọn đúng driver phần cứng dựa vào máy đang chạy, để 1 file .apk duy
 * nhất cài được và chạy đúng trên cả C72 (Chainway) lẫn HY820 (Hopeland).
 *
 * Build.MODEL / Build.MANUFACTURER lấy giá trị thật của từng dòng máy —
 * cần chỉnh lại chuỗi so khớp bên dưới cho đúng 100% với giá trị thật in
 * ra từ máy (có thể khác chút so với tên thương mại). Cách kiểm tra nhanh:
 * chạy `adb shell getprop ro.product.model` trên từng máy.
 */
public class DeviceDetector {

    public static UhfReader createReaderForCurrentDevice() {
        String model = Build.MODEL == null ? "" : Build.MODEL.toUpperCase();
        String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.toUpperCase();

        if (model.contains("C72") || manufacturer.contains("CHAINWAY")) {
            // Dùng reflection để KHÔNG bắt buộc UhfReaderChainway.java phải
            // compile được — nếu chưa thêm SDK Chainway vào app/libs/, class
            // này sẽ bị loại khỏi bản build (xem app/build.gradle), và ở
            // đây sẽ tự rơi về bản giả lập thay vì làm cả app lỗi build.
            try {
                Class<?> clazz = Class.forName("com.terravii.hy820scanner.UhfReaderChainway");
                return (UhfReader) clazz.getDeclaredConstructor().newInstance();
            } catch (Throwable t) {
                return new UhfReaderStub();
            }
        }

        if (model.contains("HY820") || model.contains("WING") || manufacturer.contains("HOPELAND")) {
            // Tương tự Chainway ở trên: dùng reflection để không bắt buộc
            // UhfReaderHopeland.java phải compile được nếu SDK Hopeland
            // chưa có trong app/libs/.
            try {
                Class<?> clazz = Class.forName("com.terravii.hy820scanner.UhfReaderHopeland");
                return (UhfReader) clazz.getDeclaredConstructor().newInstance();
            } catch (Throwable t) {
                return new UhfReaderStub();
            }
        }

        // Máy lạ / không nhận diện được -> dùng bản giả lập để không crash app
        return new UhfReaderStub();
    }
}
