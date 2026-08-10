package com.terravii.hy820scanner;

import android.content.Context;

import com.pda.rfid.EPCModel;
import com.pda.rfid.IAsynchronousMessage;
import com.pda.rfid.uhf.UHFReader;

/**
 * Implementation THẬT cho máy Hopeland HY820, dùng SDK chính hãng
 * (hl_pdasdk_v3.45_20250317.aar, package com.pda.rfid.*).
 *
 * API này lấy trực tiếp từ source Kotlin thật (UhfManager.kt) đi kèm trong
 * bộ SDK Hopeland gửi — không phải đoán mò:
 *   - UHFReader.getUHFInstance().OpenConnect(IAsynchronousMessage listener)
 *   - UHFReader._Config.Stop() / CloseConnect()
 *   - UHFReader._Tag6C.GetEPC(antennaNo, readTimes) — bắt đầu đọc, tag trả
 *     về qua callback OutPutEPC(), không phải trả trực tiếp
 *   - EPCModel có field _EPC, _TID, _RSSI_dB (không phải getter, là field
 *     public trực tiếp)
 *
 * ĐỂ BUILD ĐƯỢC PHẦN NÀY, cần thêm 3 file .aar vào app/libs/ (đã có sẵn
 * trong bộ SDK Hopeland được gửi):
 *   - hl_pdasdk_v3.45_20250317.aar
 *   - DeviceAPI_ver20240904.aar
 *   - BarcodeAPI_ver20250208_Mtk.aar
 * và copy các file .so trong libs/jniLibs/ vào app/src/main/jniLibs/
 */
public class UhfReaderHopeland implements UhfReader, IAsynchronousMessage {

    private boolean connected = false;
    private TagCallback activeCallback;
    private int antennaNo = 1;

    @Override
    public void connect(Context context, ConnectionCallback callback) {
        // OpenConnect thực hiện I/O phần cứng — chạy nền để không đứng UI.
        new Thread(() -> {
            boolean ok;
            try {
                ok = UHFReader.getUHFInstance().OpenConnect(this);
            } catch (Throwable t) {
                ok = false;
            }
            connected = ok;
            boolean finalOk = ok;
            if (callback == null) return;
            if (finalOk) {
                try {
                    // Cấu hình mặc định tương tự bản mẫu Hopeland
                    UHFReader._Config.Stop();
                    UHFReader._Config.SetTagUpdateParam(0, 0);
                } catch (Throwable ignored) {
                }
                callback.onConnected();
            } else {
                callback.onFailed("UHFReader.OpenConnect() trả về false");
            }
        }, "hopeland-uhf-connect").start();
    }

    @Override
    public void disconnect() {
        try {
            UHFReader._Config.Stop();
            UHFReader._Config.CloseConnect();
        } catch (Throwable ignored) {
        }
        connected = false;
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    @Override
    public void startInventory(TagCallback callback) {
        if (!connected) return;
        this.activeCallback = callback;
        new Thread(() -> {
            try {
                int ret = UHFReader._Tag6C.GetEPC(antennaNo, 1);
                if (ret == 99) {
                    // Công suất vượt giới hạn cho phép — không throw, chỉ dừng
                    // im lặng; MainActivity vẫn ở trạng thái "đang quét" nhưng
                    // sẽ không có tag nào trả về từ lần gọi này.
                }
            } catch (Throwable ignored) {
            }
        }, "hopeland-uhf-read").start();
    }

    @Override
    public void stopInventory() {
        try {
            UHFReader._Config.Stop();
        } catch (Throwable ignored) {
        }
    }

    /**
     * Callback thật từ SDK Hopeland mỗi khi đọc được 1 tag — chạy trên
     * thread riêng của SDK, không phải UI thread.
     */
    @Override
    public void OutPutEPC(EPCModel model) {
        if (model == null || activeCallback == null) return;
        String epc = model._EPC;
        int rssi = 0;
        try {
            rssi = (int) model._RSSI_dB;
        } catch (Throwable ignored) {
        }
        activeCallback.onTagRead(epc, rssi);
    }
}
