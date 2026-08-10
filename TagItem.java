package com.terravii.hy820scanner;

import java.util.LinkedHashMap;
import java.util.Map;

public class TagItem {
    public final String epc;
    public int scanCount;
    public long lastSeenAt;

    /** Giá trị các trường nhập liệu động, key = tên trường cấu hình trong FieldsConfig. */
    public final Map<String, String> customFields = new LinkedHashMap<>();

    /** Đường dẫn ảnh đã đóng dấu vị trí/thời gian (null nếu chưa chụp). */
    public String photoPath;

    /** Trạng thái đồng bộ lên server Terravii Field thật (api.php). */
    public boolean synced = false;
    public String syncError; // null nếu chưa thử hoặc đã thành công

    public TagItem(String epc) {
        this.epc = epc;
        this.scanCount = 1;
        this.lastSeenAt = System.currentTimeMillis();
    }

    public boolean hasExtraData() {
        if (photoPath != null) return true;
        for (String v : customFields.values()) {
            if (v != null && !v.trim().isEmpty()) return true;
        }
        return false;
    }
}
