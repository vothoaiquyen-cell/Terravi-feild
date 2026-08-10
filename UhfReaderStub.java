package com.terravii.hy820scanner;

import android.content.Context;

/**
 * Bản giả lập: KHÔNG đọc được tag thật.
 * Dùng để build và test giao diện trong lúc chờ SDK thật từ Hopeland.
 *
 * onConnected() vẫn được gọi (báo giả là "kết nối thành công") để bạn
 * test được luồng UI, nhưng startInventory() sẽ không bao giờ trả về tag nào.
 *
 * Khi có SDK thật, XÓA file này (hoặc giữ lại để fallback) và tạo
 * UhfReaderHopeland.java implement UhfReader, gọi API thật bên trong.
 */
public class UhfReaderStub implements UhfReader {

    private boolean connected = false;

    @Override
    public void connect(Context context, ConnectionCallback callback) {
        // TODO: thay bằng code khởi tạo module thật, ví dụ:
        //   RFIDReader.getInstance().init(context)
        // (tên class/method chính xác sẽ biết được sau khi có SDK)
        connected = true;
        if (callback != null) callback.onConnected();
    }

    @Override
    public void disconnect() {
        connected = false;
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    @Override
    public void startInventory(TagCallback callback) {
        // TODO: thay bằng code bắt đầu quét thật, ví dụ:
        //   RFIDReader.getInstance().startInventoryTag()
        //   RFIDReader.getInstance().setInventoryCallback(...)
        // Bản stub này cố tình không trả tag nào để không gây nhầm lẫn
        // với dữ liệu thật.
    }

    @Override
    public void stopInventory() {
        // TODO: thay bằng code dừng quét thật, ví dụ:
        //   RFIDReader.getInstance().stopInventory()
    }
}
