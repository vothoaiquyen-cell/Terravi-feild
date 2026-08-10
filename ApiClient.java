package com.terravii.hy820scanner;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.OutputStream;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Client gọi tới api.php thật (https://uhf.anhduong2004.com/api.php), theo
 * đúng giao thức action-based JSON mà app C72 gốc đang dùng (đọc được từ
 * source api.php): mỗi request là 1 POST JSON có trường "action", có token
 * sau khi đăng nhập.
 *
 * Dùng HttpURLConnection thuần (không thêm thư viện ngoài như Retrofit) để
 * project gọn nhẹ, dễ build. org.json có sẵn trong Android, không cần khai
 * báo dependency riêng.
 */
public class ApiClient {

    public interface ApiCallback {
        void onSuccess(JSONObject response);
        void onError(String message);
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private String sessionToken;

    public boolean isLoggedIn() {
        return sessionToken != null && !sessionToken.isEmpty();
    }

    /** Đăng nhập bằng tài khoản admin cố định (xem ApiConfig). */
    public void login(String username, String password, ApiCallback callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("action", "admin_login");
            body.put("username", username);
            body.put("password", password);
        } catch (JSONException e) {
            postError(callback, "Lỗi tạo request: " + e.getMessage());
            return;
        }
        post(body, response -> {
            String token = response.optString("token", "");
            if (!token.isEmpty()) {
                sessionToken = token;
            }
            return response;
        }, callback);
    }

    /**
     * Gửi 1 sự kiện quét EPC lên server (action=scan) — sự kiện nhẹ, chỉ ghi
     * nhận "đã quét thấy EPC này ở đâu, lúc nào", KHÔNG cần đủ ảnh/form như
     * Genesis. Yêu cầu EPC đã có hồ sơ Genesis từ trước trên hệ thống,
     * nếu chưa sẽ nhận lỗi "GENESIS_NOT_FOUND" — cần tạo hồ sơ trên web
     * trước, hoặc dùng syncGenesis()/các action khác cho quy trình đầy đủ.
     */
    public void syncScan(String epc, Double latitude, Double longitude, ApiCallback callback) {
        if (!isLoggedIn()) {
            postError(callback, "Chưa đăng nhập");
            return;
        }
        JSONObject body = new JSONObject();
        try {
            body.put("action", "scan");
            body.put("token", sessionToken);
            body.put("epc", epc);
            body.put("device", ApiConfig.DEVICE_LABEL);
            body.put("appVersion", "Terravii HY820 1.0");
            if (latitude != null) body.put("latitude", latitude);
            if (longitude != null) body.put("longitude", longitude);
        } catch (JSONException e) {
            postError(callback, "Lỗi tạo request: " + e.getMessage());
            return;
        }
        post(body, response -> response, callback);
    }

    /**
     * Gửi request bất kỳ (action tùy ý) đã tự chuẩn bị sẵn JSONObject, tự
     * động gắn token đăng nhập. Dùng cho các action phức tạp như "genesis"
     * (tạo hồ sơ mới) mà không cần thêm 1 hàm riêng cho từng action.
     */
    public void send(JSONObject body, ApiCallback callback) {
        if (!isLoggedIn()) {
            postError(callback, "Chưa đăng nhập");
            return;
        }
        try {
            body.put("token", sessionToken);
        } catch (JSONException e) {
            postError(callback, "Lỗi tạo request: " + e.getMessage());
            return;
        }
        post(body, response -> response, callback);
    }

    // ------------------------------------------------------------------

    private interface ResponseMapper {
        JSONObject map(JSONObject response);
    }

    private void post(JSONObject body, ResponseMapper mapper, ApiCallback callback) {
        executor.submit(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(ApiConfig.BASE_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(20000);
                conn.setDoOutput(true);

                byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload);
                }

                int status = conn.getResponseCode();
                InputStream is = (status >= 200 && status < 300)
                        ? conn.getInputStream() : conn.getErrorStream();
                String responseText = readAll(is);

                JSONObject json = new JSONObject(responseText);
                boolean ok = json.optBoolean("ok", false);
                if (ok) {
                    JSONObject mapped = mapper.map(json);
                    mainHandler.post(() -> callback.onSuccess(mapped));
                } else {
                    String msg = json.optString("message", "Lỗi không rõ (HTTP " + status + ")");
                    mainHandler.post(() -> callback.onError(msg));
                }
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError("Lỗi kết nối: " + e.getMessage()));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private String readAll(InputStream is) throws IOException {
        if (is == null) return "{}";
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[4096];
        int n;
        while ((n = is.read(data)) != -1) buffer.write(data, 0, n);
        return buffer.toString("UTF-8");
    }

    private void postError(ApiCallback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }
}
