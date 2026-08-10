package com.terravii.hy820scanner;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Màn hình chi tiết 1 mã EPC: nhập các trường động (theo FieldsConfig) +
 * chụp ảnh đóng dấu vị trí/thời gian.
 *
 * Lưu ý: dữ liệu được truyền qua static reference đơn giản (TagStore) thay
 * vì Intent extras phức tạp, vì TagItem không cần Serializable/Parcelable
 * cho bản scaffold này. Khi ghép vào app thật, có thể đổi sang cách khác.
 */
public class TagDetailActivity extends AppCompatActivity {

    public static TagItem currentTag; // set bởi MainActivity trước khi mở màn hình này

    private File pendingPhotoFile;
    private ImageView photoPreview;
    private final Map<String, EditText> fieldInputs = new LinkedHashMap<>();

    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && pendingPhotoFile != null) {
                    CameraStampHelper.stampImage(this, pendingPhotoFile, currentTag.epc);
                    currentTag.photoPath = pendingPhotoFile.getAbsolutePath();
                    showPhotoPreview();
                    Toast.makeText(this, "Đã lưu ảnh đóng dấu", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            grantResults -> launchCamera());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tag_detail);

        if (currentTag == null) {
            finish();
            return;
        }

        TextView epcText = findViewById(R.id.detailEpcText);
        epcText.setText(currentTag.epc);

        LinearLayout fieldsContainer = findViewById(R.id.fieldsContainer);
        photoPreview = findViewById(R.id.photoPreview);
        Button photoButton = findViewById(R.id.takePhotoButton);
        Button saveButton = findViewById(R.id.saveDetailButton);
        Button createGenesisButton = findViewById(R.id.createGenesisButton);

        List<String> fieldNames = FieldsConfig.getFieldNames(this);
        for (String name : fieldNames) {
            TextView label = new TextView(this);
            label.setText(name);
            label.setTextColor(getColor(R.color.text_secondary));
            label.setTextSize(13f);

            EditText input = new EditText(this);
            input.setText(currentTag.customFields.getOrDefault(name, ""));
            input.setTextColor(getColor(R.color.text_primary));

            fieldsContainer.addView(label);
            fieldsContainer.addView(input);
            fieldInputs.put(name, input);
        }

        showPhotoPreview();

        photoButton.setOnClickListener(v -> requestCameraAndLocationThenCapture());

        createGenesisButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, GenesisActivity.class);
            intent.putExtra("epc", currentTag.epc);
            startActivity(intent);
        });

        saveButton.setOnClickListener(v -> {
            for (Map.Entry<String, EditText> entry : fieldInputs.entrySet()) {
                currentTag.customFields.put(entry.getKey(), entry.getValue().getText().toString());
            }
            Toast.makeText(this, "Đã lưu", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void showPhotoPreview() {
        if (currentTag.photoPath != null) {
            Bitmap bmp = BitmapFactory.decodeFile(currentTag.photoPath);
            if (bmp != null) {
                photoPreview.setImageBitmap(bmp);
                photoPreview.setVisibility(ImageView.VISIBLE);
            }
        }
    }

    private void requestCameraAndLocationThenCapture() {
        String[] needed = {
                Manifest.permission.CAMERA,
                Manifest.permission.ACCESS_FINE_LOCATION
        };
        boolean allGranted = true;
        for (String p : needed) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                allGranted = false;
                break;
            }
        }
        if (allGranted) {
            launchCamera();
        } else {
            permissionLauncher.launch(needed);
        }
    }

    private void launchCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Cần quyền Camera để chụp ảnh", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            pendingPhotoFile = CameraStampHelper.createImageFile(this);
            Intent intent = CameraStampHelper.getCaptureIntent(this, pendingPhotoFile);
            cameraLauncher.launch(intent);
        } catch (IOException e) {
            Toast.makeText(this, "Lỗi tạo file ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
