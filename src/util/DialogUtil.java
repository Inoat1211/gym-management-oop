package util;

import java.awt.Component;
import javax.swing.JOptionPane;
import javax.swing.UIManager;

/**
 * Hộp thoại thông báo dùng chung. Panel và Controller không gọi JOptionPane trực tiếp
 * mà đi qua lớp này để cách trình bày thống nhất.
 */
public final class DialogUtil {

    private static final String TITLE_INFO = "Thông báo";
    private static final String TITLE_ERROR = "Lỗi";
    private static final String TITLE_CONFIRM = "Xác nhận";

    // Nút tiếng Việt thay cho Yes/No mặc định; "Không" đứng sau và là nút mặc định.
    private static final String[] CONFIRM_OPTIONS = {"Có", "Không"};

    static {
        // Font của JOptionPane lấy từ UIConstants, không tự khởi tạo Font riêng.
        UIManager.put("OptionPane.messageFont", UIConstants.FONT_NORMAL);
        UIManager.put("OptionPane.buttonFont", UIConstants.FONT_NORMAL);
    }

    private DialogUtil() {
        // Lớp tiện ích, không tạo đối tượng.
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, TITLE_INFO, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showError(Component parent, String errorMessage) {
        JOptionPane.showMessageDialog(parent, errorMessage, TITLE_ERROR, JOptionPane.ERROR_MESSAGE);
    }

    /** @return true nếu người dùng bấm "Có"; đóng hộp thoại hoặc bấm "Không" đều trả về false. */
    public static boolean showConfirm(Component parent, String question) {
        int choice = JOptionPane.showOptionDialog(parent, question, TITLE_CONFIRM,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                CONFIRM_OPTIONS, CONFIRM_OPTIONS[1]);
        return choice == 0;
    }
}
