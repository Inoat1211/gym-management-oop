package util;

/**
 * Lưu vai trò hiện tại của phiên làm việc ở MỘT nơi dùng chung, để cả MainFrame lẫn
 * các Controller cùng đọc được (Controller không thấy biến riêng trong MainFrame).
 * Ba vai trò: "MEMBER", "RECEPTIONIST", "MANAGER".
 */
public final class SessionContext {

    private static final String ROLE_MEMBER = "MEMBER";
    private static final String ROLE_RECEPTIONIST = "RECEPTIONIST";
    private static final String ROLE_MANAGER = "MANAGER";

    // Mặc định là vai trò hạn chế nhất; MainFrame sẽ đặt lại theo hộp chọn cbRole.
    private static volatile String currentRole = ROLE_MEMBER;

    private SessionContext() {
        // Lớp tiện ích, không tạo đối tượng.
    }

    /** @param role "MEMBER", "RECEPTIONIST" hoặc "MANAGER"; giá trị khác là lỗi lập trình nên ném IllegalArgumentException. */
    public static void setCurrentRole(String role) {
        if (!ROLE_MEMBER.equals(role) && !ROLE_RECEPTIONIST.equals(role) && !ROLE_MANAGER.equals(role)) {
            throw new IllegalArgumentException("Vai trò không hợp lệ: " + role);
        }
        currentRole = role;
    }

    public static String getCurrentRole() {
        return currentRole;
    }

    public static boolean isManager() {
        return ROLE_MANAGER.equals(currentRole);
    }

    public static boolean isMember() {
        return ROLE_MEMBER.equals(currentRole);
    }
}
