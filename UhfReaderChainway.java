package com.terravii.hy820scanner;

import android.content.Context;

import com.rscja.deviceapi.RFIDWithUHFUART;
import com.rscja.deviceapi.entity.UHFTAGInfo;
import com.rscja.deviceapi.interfaces.IUHFInventoryCallback;

/**
 * Implementation THẬT cho máy Chainway C72, dùng SDK chính hãng (com.rscja).
 *
 * API này được xác nhận chính xác từ việc decompile app Terravii Field
 * C72 gốc (RFIDWithUHFUART.getInstance/init/setInventoryCallback/
 * startInventoryTag/stopInventory/free, callback trả UHFTAGInfo có
 * getEPC()/getRssi()) — không phải đoán mò.
 *
 * ĐỂ BUILD ĐƯỢC PHẦN NÀY, cần thêm SDK Chainway vào project trước:
 * 1. Tải "UHF for Android Studio" hoặc "API_Ver..." tại:
 *    https://www.chainway.net/Support/Info/10  (mục Sdks)
 * 2. Giải nén, copy file .jar/.aar (chứa gói com.rscja.*) vào app/libs/
 * 3. Copy các file .so (libDeviceAPIQ.so, libDeviceAPIM.so...) vào
 *    app/src/main/jniLibs/arm64-v8a/ và armeabi-v7a/ tương ứng
 * 4. Mở app/build.gradle, bỏ comment dòng implementation tương ứng
 *
 * Nếu chưa thêm SDK, project sẽ KHÔNG compile được vì thiếu class
 * com.rscja.* — đây là điều bắt buộc, không thể bỏ qua.
 */
public class UhfReaderChainway implements UhfReader {

    private RFIDWithUHFUART reader;
    private boolean connected = false;

    @Override
    public void connect(Context context, ConnectionCallback callback) {
        try {
            reader = RFIDWithUHFUART.getInstance();
            boolean ok = reader.init(context);
            connected = ok;
            if (ok) {
                if (callback != null) callback.onConnected();
            } else {
                if (callback != null) callback.onFailed("RFIDWithUHFUART.init() trả về false");
            }
        } catch (Exception e) {
            connected = false;
            if (callback != null) callback.onFailed(e.getMessage());
        }
    }

    @Override
    public void disconnect() {
        if (reader != null) {
            reader.free();
        }
        connected = false;
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    @Override
    public void startInventory(TagCallback callback) {
        if (reader == null || !connected) return;
        reader.setInventoryCallback(new IUHFInventoryCallback() {
            @Override
            public void callback(UHFTAGInfo info) {
                if (info == null || callback == null) return;
                String epc = info.getEPC();
                int rssi = 0;
                try {
                    // getRssi() trả String (ví dụ "-45"), parse an toàn
                    rssi = (int) Double.parseDouble(info.getRssi());
                } catch (Exception ignored) {
                }
                callback.onTagRead(epc, rssi);
            }
        });
        reader.startInventoryTag();
    }

    @Override
    public void stopInventory() {
        if (reader == null) return;
        reader.stopInventory();
    }
}
