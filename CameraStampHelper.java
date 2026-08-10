package com.terravii.hy820scanner;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Chụp ảnh qua camera có sẵn của máy, rồi đóng dấu vị trí GPS + thời gian
 * lên góc ảnh — giống tính năng "CameraStamp" của bản C72 gốc.
 *
 * Dùng LocationManager thuần (không cần Google Play Services) để tương
 * thích tốt hơn với các máy rugged Android không có GMS đầy đủ.
 */
public class CameraStampHelper {

    /** Tạo file trống trong bộ nhớ app để camera ghi ảnh vào đó. */
    public static File createImageFile(Context context) throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (dir != null && !dir.exists()) dir.mkdirs();
        return File.createTempFile("STAMP_" + timeStamp + "_", ".jpg", dir);
    }

    /** Tạo Intent mở camera hệ thống, lưu ảnh chụp vào photoFile. */
    public static Intent getCaptureIntent(Context context, File photoFile) {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        Uri photoUri = FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".fileprovider",
                photoFile);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        return intent;
    }

    /**
     * Đóng dấu vị trí GPS (nếu có quyền + bắt được vị trí) và thời gian lên
     * góc dưới-trái của ảnh, ghi đè lại file gốc.
     */
    @SuppressLint("MissingPermission")
    public static void stampImage(Context context, File photoFile, String epc) {
        Bitmap original = BitmapFactory.decodeFile(photoFile.getAbsolutePath());
        if (original == null) return;

        Bitmap mutable = original.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(mutable);

        String locationText = "Vị trí: không xác định";
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            Location loc = getLastKnownLocation(context);
            if (loc != null) {
                locationText = String.format(Locale.getDefault(),
                        "Vị trí: %.6f, %.6f", loc.getLatitude(), loc.getLongitude());
            }
        }

        String timeText = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date());
        String epcText = "EPC: " + epc;

        float textSize = mutable.getWidth() * 0.03f;
        Paint bgPaint = new Paint();
        bgPaint.setColor(Color.argb(160, 0, 0, 0));

        Paint textPaint = new Paint();
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(textSize);
        textPaint.setAntiAlias(true);

        String[] lines = {epcText, locationText, timeText};
        float padding = textSize * 0.6f;
        float lineHeight = textSize * 1.3f;
        float boxHeight = lineHeight * lines.length + padding * 2;
        float boxTop = mutable.getHeight() - boxHeight;

        canvas.drawRect(0, boxTop, mutable.getWidth(), mutable.getHeight(), bgPaint);
        for (int i = 0; i < lines.length; i++) {
            float y = boxTop + padding + lineHeight * (i + 1) - (lineHeight - textSize) / 2;
            canvas.drawText(lines[i], padding, y, textPaint);
        }

        try (FileOutputStream out = new FileOutputStream(photoFile)) {
            mutable.compress(Bitmap.CompressFormat.JPEG, 90, out);
        } catch (IOException e) {
            // Bỏ qua lỗi ghi file — ảnh gốc (chưa đóng dấu) vẫn còn nguyên nếu lỗi.
        }
    }

    private static Location getLastKnownLocation(Context context) {
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return null;
        List<String> providers = lm.getProviders(true);
        Location best = null;
        for (String provider : providers) {
            Location loc;
            try {
                loc = lm.getLastKnownLocation(provider);
            } catch (SecurityException e) {
                continue;
            }
            if (loc == null) continue;
            if (best == null || loc.getAccuracy() < best.getAccuracy()) {
                best = loc;
            }
        }
        return best;
    }
}
