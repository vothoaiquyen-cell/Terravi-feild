package com.terravii.hy820scanner;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Quản lý danh sách tên các trường nhập liệu động (ví dụ: "Tên hàng",
 * "Số lượng", "Ghi chú"...) mà người dùng tự định nghĩa trong màn hình
 * Cấu hình trường. Lưu đơn giản dạng chuỗi phân cách bằng "||" trong
 * SharedPreferences — không cần thư viện JSON ngoài.
 */
public class FieldsConfig {

    private static final String PREFS = "hy820_fields_config";
    private static final String KEY_FIELDS = "field_names";
    private static final String SEP = "\\|\\|";
    private static final String JOIN_SEP = "||";

    public static List<String> getFieldNames(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_FIELDS, "Tên hàng||Số lượng||Ghi chú");
        if (raw.trim().isEmpty()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(raw.split(SEP)));
    }

    public static void saveFieldNames(Context context, List<String> names) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) sb.append(JOIN_SEP);
            sb.append(names.get(i).trim());
        }
        prefs.edit().putString(KEY_FIELDS, sb.toString()).apply();
    }
}
