package com.terravii.hy820scanner;

/**
 * Cấu hình kết nối tới server Terravii Field thật.
 *
 * QUAN TRỌNG: điền đúng tài khoản admin (username/password) đang dùng để
 * đăng nhập trên web https://uhf.anhduong2004.com/ trước khi build app.
 * Đây là tài khoản quản trị dùng chung cho thiết bị hiện trường (giống
 * cách máy C72 đang dùng), theo đúng mô tả trên web:
 * "Nhân viên hiện trường dùng tài khoản quản trị (admin) trên máy C72
 * như bình thường."
 */
public class ApiConfig {
    public static final String BASE_URL = "https://uhf.anhduong2004.com/api.php";

    // TODO: điền tài khoản admin thật trước khi build
    public static final String ADMIN_USERNAME = "DIEN_USERNAME_ADMIN";
    public static final String ADMIN_PASSWORD = "DIEN_PASSWORD_ADMIN";

    /** Chuỗi nhận diện thiết bị gửi lên server, giống cách C72 làm
     * ("Chainway C72 Native"), để phân biệt log/nguồn dữ liệu. */
    public static final String DEVICE_LABEL = "Hopeland HY820 Native";
}
