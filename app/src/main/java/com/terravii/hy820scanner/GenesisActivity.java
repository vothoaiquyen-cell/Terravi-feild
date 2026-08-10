package com.terravii.hy820scanner;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.util.Base64;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.List;

/**
 * Tạo hồ sơ Genesis mới cho 1 EPC chưa có hồ sơ trên hệ thống — tương
 * đương mục "A · Khởi tạo Genesis" trên web. Các trường bắt buộc lấy đúng
 * theo kiểm tra trong api.php (action=genesis):
 *   - projectCode, provinceCode + cropCode (để server tự sinh mã PUC/Lô),
 *     hoặc regionId + lotId nhập tay
 *   - commonName (tên cây), assetOwner (chủ sở hữu), collector (người thu
 *     thập dữ liệu)
 *   - latitude/longitude (GPS)
 *   - photo (ảnh stamp, bắt buộc — dùng lại CameraStampHelper)
 */
public class GenesisActivity extends AppCompatActivity {

    private String epc;
    private Double latitude, longitude;
    private File stampedPhotoFile;
    private final ApiClient apiClient = new ApiClient();

    private EditText projectCodeInput, provinceCodeInput, cropCodeInput,
            commonNameInput, scientificNameInput, assetOwnerInput, collectorInput,
            plantedDateInput;
    private Spinner environmentSpinner;
    private TextView gpsStatusText, photoStatusText;

    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && stampedPhotoFile != null) {
                    CameraStampHelper.stampImage(this, stampedPhotoFile, epc);
                    photoStatusText.setText("Đã chụp ảnh stamp ✓");
                }
            });

    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            grants -> {});

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_genesis);

        epc = getIntent().getStringExtra("epc");
        TextView epcText = findViewById(R.id.genesisEpcText);
        epcText.setText("EPC: " + epc);

        projectCodeInput = findViewById(R.id.projectCodeInput);
        provinceCodeInput = findViewById(R.id.provinceCodeInput);
        cropCodeInput = findViewById(R.id.cropCodeInput);
        commonNameInput = findViewById(R.id.commonNameInput);
        scientificNameInput = findViewById(R.id.scientificNameInput);
        assetOwnerInput = findViewById(R.id.assetOwnerInput);
        collectorInput = findViewById(R.id.collectorInput);
        plantedDateInput = findViewById(R.id.plantedDateInput);
        environmentSpinner = findViewById(R.id.environmentSpinner);
        gpsStatusText = findViewById(R.id.gpsStatusText);
        photoStatusText = findViewById(R.id.photoStatusText);

        environmentSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"PILOT", "TEST", "PRODUCTION"}));

        Button gpsButton = findViewById(R.id.captureGpsButton);
        Button photoButton = findViewById(R.id.capturePhotoButton);
        Button submitButton = findViewById(R.id.submitGenesisButton);

        gpsButton.setOnClickListener(v -> captureGps());
        photoButton.setOnClickListener(v -> capturePhoto());
        submitButton.setOnClickListener(v -> submit());

        loginThenReady();
    }

    private void loginThenReady() {
        apiClient.login(ApiConfig.ADMIN_USERNAME, ApiConfig.ADMIN_PASSWORD, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) { }

            @Override
            public void onError(String message) {
                Toast.makeText(GenesisActivity.this,
                        "Không đăng nhập được server: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void captureGps() {
        String[] needed = {Manifest.permission.ACCESS_FINE_LOCATION};
        if (ContextCompat.checkSelfPermission(this, needed[0]) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(needed);
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        Location best = null;
        try {
            List<String> providers = lm.getProviders(true);
            for (String p : providers) {
                Location loc = lm.getLastKnownLocation(p);
                if (loc != null && (best == null || loc.getAccuracy() < best.getAccuracy())) best = loc;
            }
        } catch (SecurityException ignored) {
        }
        if (best != null) {
            latitude = best.getLatitude();
            longitude = best.getLongitude();
            gpsStatusText.setText(String.format("GPS: %.6f, %.6f (sai số %.0fm)",
                    latitude, longitude, best.getAccuracy()));
        } else {
            gpsStatusText.setText("Chưa bắt được GPS — thử lại ở nơi thoáng, hoặc đợi vài giây rồi bấm lại");
        }
    }

    private void capturePhoto() {
        String[] needed = {Manifest.permission.CAMERA};
        if (ContextCompat.checkSelfPermission(this, needed[0]) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(needed);
            return;
        }
        try {
            stampedPhotoFile = CameraStampHelper.createImageFile(this);
            Intent intent = CameraStampHelper.getCaptureIntent(this, stampedPhotoFile);
            cameraLauncher.launch(intent);
        } catch (IOException e) {
            Toast.makeText(this, "Lỗi tạo file ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void submit() {
        String projectCode = text(projectCodeInput);
        String provinceCode = text(provinceCodeInput);
        String cropCode = text(cropCodeInput);
        String commonName = text(commonNameInput);
        String assetOwner = text(assetOwnerInput);
        String collector = text(collectorInput);

        if (projectCode.isEmpty()) { toast("Thiếu Mã dự án"); return; }
        if (commonName.isEmpty()) { toast("Thiếu Tên cây"); return; }
        if (assetOwner.isEmpty()) { toast("Thiếu Chủ sở hữu/chủ quản lý tài sản"); return; }
        if (collector.isEmpty()) { toast("Thiếu Người thu thập dữ liệu"); return; }
        if (latitude == null || longitude == null) { toast("Chưa có GPS — bấm 'Lấy vị trí GPS' trước"); return; }
        if (stampedPhotoFile == null || !stampedPhotoFile.exists()) { toast("Chưa có ảnh stamp — bấm 'Chụp ảnh' trước"); return; }
        if (provinceCode.isEmpty() || cropCode.isEmpty()) {
            toast("Thiếu Mã tỉnh hoặc Mã cây trồng — cần để server sinh mã PUC/Lô chuẩn");
            return;
        }

        String photoBase64;
        try {
            photoBase64 = "data:image/jpeg;base64," + encodeFileToBase64(stampedPhotoFile);
        } catch (IOException e) {
            toast("Lỗi đọc ảnh: " + e.getMessage());
            return;
        }

        JSONObject body = new JSONObject();
        try {
            body.put("action", "genesis");
            body.put("epc", epc);
            body.put("projectCode", projectCode);
            body.put("provinceCode", provinceCode);
            body.put("cropCode", cropCode);
            body.put("commonName", commonName);
            body.put("scientificName", text(scientificNameInput));
            body.put("assetOwner", assetOwner);
            body.put("collector", collector);
            body.put("plantedDate", text(plantedDateInput));
            body.put("environment", environmentSpinner.getSelectedItem().toString());
            body.put("latitude", latitude);
            body.put("longitude", longitude);
            body.put("photo", photoBase64);
            body.put("device", ApiConfig.DEVICE_LABEL);
            body.put("appVersion", "Terravii HY820 1.0");
        } catch (Exception e) {
            toast("Lỗi tạo dữ liệu gửi: " + e.getMessage());
            return;
        }

        Toast.makeText(this, "Đang tạo hồ sơ Genesis...", Toast.LENGTH_SHORT).show();
        apiClient.send(body, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                Toast.makeText(GenesisActivity.this, "Đã tạo hồ sơ Genesis thành công", Toast.LENGTH_LONG).show();
                finish();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(GenesisActivity.this, "Lỗi: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String encodeFileToBase64(File file) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] data = new byte[4096];
            int n;
            while ((n = fis.read(data)) != -1) buffer.write(data, 0, n);
        }
        return Base64.encodeToString(buffer.toByteArray(), Base64.NO_WRAP);
    }

    private String text(EditText e) {
        return e.getText().toString().trim();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
