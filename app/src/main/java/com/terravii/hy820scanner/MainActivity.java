package com.terravii.hy820scanner;

import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    // Đổi sang UhfReaderHopeland() khi có SDK thật, xem UhfReader.java
    private final UhfReader reader = DeviceDetector.createReaderForCurrentDevice();
    private final ApiClient apiClient = new ApiClient();

    private final Map<String, TagItem> tagMap = new LinkedHashMap<>();
    private final List<TagItem> tagList = new ArrayList<>();
    private TagAdapter adapter;

    private int totalScans = 0;
    private int removedCount = 0;

    private TextView statusText;
    private TextView statsText;
    private Button scanButton;
    private boolean scanning = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        statsText = findViewById(R.id.statsText);
        scanButton = findViewById(R.id.scanButton);
        Button exportButton = findViewById(R.id.exportButton);
        Button clearButton = findViewById(R.id.clearButton);
        Button syncButton = findViewById(R.id.syncButton);
        RecyclerView recyclerView = findViewById(R.id.tagRecyclerView);
        Button fieldSettingsButton = findViewById(R.id.fieldSettingsButton);

        adapter = new TagAdapter(tagList, item -> {
            TagDetailActivity.currentTag = item;
            startActivity(new Intent(this, TagDetailActivity.class));
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        scanButton.setOnClickListener(v -> toggleScan());
        exportButton.setOnClickListener(v -> exportCsv());
        clearButton.setOnClickListener(v -> clearAll());
        fieldSettingsButton.setOnClickListener(v ->
                startActivity(new Intent(this, FieldSettingsActivity.class)));
        syncButton.setOnClickListener(v -> syncAllPending());

        updateStats();
        connectReader();
        loginToServer();
    }

    private void loginToServer() {
        statusText.setText(statusText.getText() + " | Đang đăng nhập server...");
        apiClient.login(ApiConfig.ADMIN_USERNAME, ApiConfig.ADMIN_PASSWORD, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(org.json.JSONObject response) {
                Toast.makeText(MainActivity.this, "Đã đăng nhập server Terravii Field", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(MainActivity.this,
                        "Không đăng nhập được server: " + message + " (kiểm tra ApiConfig.java)",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Đồng bộ lần lượt tất cả các tag chưa gửi thành công lên server. */
    private void syncAllPending() {
        if (!apiClient.isLoggedIn()) {
            Toast.makeText(this, "Chưa đăng nhập server, thử lại...", Toast.LENGTH_SHORT).show();
            loginToServer();
            return;
        }
        List<TagItem> pending = new ArrayList<>();
        for (TagItem item : tagList) if (!item.synced) pending.add(item);
        if (pending.isEmpty()) {
            Toast.makeText(this, "Không có mã nào cần đồng bộ", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Đang đồng bộ " + pending.size() + " mã...", Toast.LENGTH_SHORT).show();
        syncNext(pending, 0);
    }

    private void syncNext(List<TagItem> pending, int index) {
        if (index >= pending.size()) {
            adapter.notifyDataSetChanged();
            Toast.makeText(this, "Đồng bộ xong", Toast.LENGTH_SHORT).show();
            return;
        }
        TagItem item = pending.get(index);
        apiClient.syncScan(item.epc, null, null, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(org.json.JSONObject response) {
                item.synced = true;
                item.syncError = null;
                syncNext(pending, index + 1);
            }

            @Override
            public void onError(String message) {
                item.syncError = message;
                syncNext(pending, index + 1);
            }
        });
    }

    private void connectReader() {
        statusText.setText("Đang kết nối đầu đọc...");
        reader.connect(this, new UhfReader.ConnectionCallback() {
            @Override
            public void onConnected() {
                runOnUiThread(() -> statusText.setText(
                        "Đã kết nối (CHẾ ĐỘ GIẢ LẬP - chưa gắn SDK thật)"));
            }

            @Override
            public void onFailed(String reason) {
                runOnUiThread(() -> statusText.setText("Lỗi kết nối: " + reason));
            }
        });
    }

    private void toggleScan() {
        scanning = !scanning;
        if (scanning) {
            scanButton.setText("Dừng quét");
            reader.startInventory(this::onTagRead);
        } else {
            scanButton.setText("Bắt đầu quét");
            reader.stopInventory();
        }
    }

    /**
     * Hành vi toggle: quét lại 1 tag đã có trong danh sách sẽ GỠ tag đó ra
     * (giống UHF.html bản C72), thay vì tăng số đếm.
     */
    private void onTagRead(String epc, int rssi) {
        runOnUiThread(() -> {
            totalScans++;
            if (tagMap.containsKey(epc)) {
                TagItem existing = tagMap.remove(epc);
                tagList.remove(existing);
                removedCount++;
                Toast.makeText(this, "Đã gỡ mã: " + epc, Toast.LENGTH_SHORT).show();
            } else {
                TagItem item = new TagItem(epc);
                tagMap.put(epc, item);
                tagList.add(0, item);
            }
            adapter.notifyDataSetChanged();
            updateStats();
        });
    }

    private void updateStats() {
        statsText.setText(String.format(
                "Tổng lượt quét: %d   |   Trong danh sách: %d   |   Đã gỡ: %d",
                totalScans, tagList.size(), removedCount));
    }

    private void clearAll() {
        tagMap.clear();
        tagList.clear();
        totalScans = 0;
        removedCount = 0;
        adapter.notifyDataSetChanged();
        updateStats();
    }

    private void exportCsv() {
        if (tagList.isEmpty()) {
            Toast.makeText(this, "Danh sách rỗng, không có gì để xuất", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            File dir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
            File file = new File(dir, "hy820_scan_" + System.currentTimeMillis() + ".csv");
            FileWriter writer = new FileWriter(file);
            List<String> fieldNames = FieldsConfig.getFieldNames(this);
            StringBuilder header = new StringBuilder("EPC,So_lan_quet");
            for (String f : fieldNames) header.append(",").append(csvEscape(f));
            header.append(",Duong_dan_anh\n");
            writer.append(header);

            for (TagItem item : tagList) {
                StringBuilder row = new StringBuilder();
                row.append(csvEscape(item.epc)).append(",").append(item.scanCount);
                for (String f : fieldNames) {
                    row.append(",").append(csvEscape(item.customFields.getOrDefault(f, "")));
                }
                row.append(",").append(csvEscape(item.photoPath == null ? "" : item.photoPath));
                row.append("\n");
                writer.append(row);
            }
            writer.flush();
            writer.close();
            Toast.makeText(this, "Đã lưu: " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Toast.makeText(this, "Lỗi xuất file: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String csvEscape(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Cập nhật lại danh sách phòng khi vừa quay về từ TagDetailActivity
        // (đã sửa field động / chụp ảnh cho 1 tag).
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        reader.disconnect();
    }
}
