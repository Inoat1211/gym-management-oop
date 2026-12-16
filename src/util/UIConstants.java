package util;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

/**
 * Hằng số giao diện dùng chung cho cả nhóm: font, màu, định dạng ngày giờ.
 * Mọi Panel/Dialog lấy font và màu từ đây, không tự new Font/Color riêng.
 */
public final class UIConstants {

    // Phải khai báo TRƯỚC các Font bên dưới vì các Font dùng nó khi khởi tạo.
    private static final String FONT_FAMILY = chooseFontFamily();

    public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 20);
    public static final Font FONT_NORMAL = new Font(FONT_FAMILY, Font.PLAIN, 14);

    public static final Color COLOR_SIDEBAR = new Color(30, 41, 59);
    public static final Color COLOR_BG = new Color(245, 247, 250);

    // Màu của khung tình trạng thẻ và cột trạng thái trên bảng thẻ, theo mục 3.5 của
    // Chương 3: xanh khi thẻ "Đang hiệu lực", đỏ khi không, xám khi chưa chọn thẻ nào.
    // Dùng chung cho CheckInPanel và CardPanel để hai màn hình không lệch màu nhau.
    public static final Color COLOR_STATUS_OK    = new Color(21, 128, 61);
    public static final Color COLOR_STATUS_ERROR = new Color(220, 38, 38);
    public static final Color COLOR_STATUS_NONE  = new Color(100, 116, 139);

    /** Ngày hiển thị: dd/MM/yyyy. */
    public static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Ngày giờ chi tiết: dd/MM/yyyy HH:mm:ss (giờ vào/giờ ra, thời điểm giao dịch). */
    public static final DateTimeFormatter DATETIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    /** Ngày giờ rút gọn: dd/MM/yyyy HH:mm (dùng trên hóa đơn, theo Phụ lục C.3). */
    public static final DateTimeFormatter DATETIME_SHORT_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private UIConstants() {
        // Lớp tiện ích, không tạo đối tượng.
    }

    /** Ưu tiên Segoe UI; máy không có (macOS/Linux) thì dùng SansSerif. */
    private static String chooseFontFamily() {
        try {
            String[] families = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            if (Arrays.asList(families).contains("Segoe UI")) {
                return "Segoe UI";
            }
        } catch (RuntimeException | Error e) {
            // Môi trường không có đồ họa/font: dùng font logic mặc định bên dưới.
        }
        return Font.SANS_SERIF;
    }
}
