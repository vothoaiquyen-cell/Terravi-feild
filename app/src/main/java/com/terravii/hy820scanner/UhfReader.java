package com.terravii.hy820scanner;

import android.content.Context;

/**
 * Lớp trừu tượng hóa phần cứng đọc UHF.
 *
 * Hiện tại chỉ có UhfReaderStub (không làm gì cả, dùng để build/test UI).
 * Khi có SDK thật của Hopeland cho máy HY820, tạo 1 class mới implement
 * interface này, ví dụ UhfReaderHopeland.java, gọi API thật của SDK bên trong,
 * rồi đổi dòng khởi tạo trong MainActivity từ:
 *      UhfReader reader = new UhfReaderStub();
 * thành:
 *      UhfReader reader = new UhfReaderHopeland();
 *
 * Không cần sửa gì khác trong MainActivity hay UI.
 */
public interface UhfReader {

    interface ConnectionCallback {
        void onConnected();
        void onFailed(String reason);
    }

    interface TagCallback {
        /**
         * Gọi mỗi khi đọc được 1 tag.
         * @param epc  mã EPC của tag (dạng hex string)
         * @param rssi cường độ tín hiệu (có thể truyền 0 nếu SDK không hỗ trợ)
         */
        void onTagRead(String epc, int rssi);
    }

    /** Mở kết nối / khởi tạo module UHF bên trong máy. */
    void connect(Context context, ConnectionCallback callback);

    /** Đóng kết nối, giải phóng tài nguyên. */
    void disconnect();

    boolean isConnected();

    /** Bắt đầu quét liên tục (thường gọi khi nhấn giữ trigger). */
    void startInventory(TagCallback callback);

    /** Dừng quét (thường gọi khi thả trigger). */
    void stopInventory();
}
