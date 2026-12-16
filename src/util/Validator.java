package util;

import exception.InvalidDataException;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;

/**
 * Kiểm tra dữ liệu đầu vào theo Bảng 1.7 (Chương 1). Sai thì ném InvalidDataException
 * kèm thông báo nêu rõ trường nào sai, sai ở đâu; Controller bắt lại và hiện bằng DialogUtil.
 */
public final class Validator {

    // Các ngưỡng lấy đúng Bảng 1.7.
    private static final int NAME_MIN_LENGTH = 2;
    private static final int NAME_MAX_LENGTH = 100;
    private static final int MIN_AGE = 12;
    private static final double HEIGHT_MIN = 100;
    private static final double HEIGHT_MAX = 250;
    private static final double WEIGHT_MIN = 20;
    private static final double WEIGHT_MAX = 300;

    private static final Pattern NAME_PATTERN = Pattern.compile("[\\p{L}\\s]+");
    private static final Pattern PHONE_PATTERN = Pattern.compile("0\\d{9}");
    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+([.,]\\d+)?");
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");

    // STRICT + "uuuu": ngày không tồn tại như 31/02/2026 phải bị từ chối.
    // (Bộ SMART mặc định sẽ âm thầm đổi 31/02 thành 28/02.)
    private static final DateTimeFormatter DATE_PARSER =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    // Giờ nhập tay theo dạng dd/MM/yyyy HH:mm, đúng mục 3.5 của Chương 3 ("giờ theo giờ phút").
    private static final DateTimeFormatter DATETIME_PARSER =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private static final int TEXT_MAX_LENGTH = 255;

    private Validator() {
        // Lớp tiện ích, không tạo đối tượng.
    }

    public static void requireNonEmpty(String input, String fieldName) throws InvalidDataException {
        if (input == null || input.trim().isEmpty()) {
            throw new InvalidDataException(fieldName + " không được để trống.");
        }
    }

    // 2-100 ký tự, chỉ gồm chữ cái (kể cả tiếng Việt có dấu) và khoảng trắng.
    public static void validateFullName(String fullName) throws InvalidDataException {
        requireNonEmpty(fullName, "Họ tên");
        // Chuẩn hóa NFC để chữ có dấu gõ kiểu tổ hợp vẫn tính là 1 ký tự và vẫn là chữ cái.
        String name = Normalizer.normalize(fullName.trim(), Normalizer.Form.NFC);
        if (name.length() < NAME_MIN_LENGTH || name.length() > NAME_MAX_LENGTH) {
            throw new InvalidDataException("Họ tên phải từ " + NAME_MIN_LENGTH + " đến "
                    + NAME_MAX_LENGTH + " ký tự.");
        }
        if (!NAME_PATTERN.matcher(name).matches()) {
            throw new InvalidDataException("Họ tên chỉ được gồm chữ cái và khoảng trắng.");
        }
    }

    // Đúng 10 chữ số, bắt đầu bằng 0. Không trim: "0912 345 678" phải bị từ chối.
    public static void validatePhone(String phone) throws InvalidDataException {
        requireNonEmpty(phone, "Số điện thoại");
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new InvalidDataException("Số điện thoại phải gồm đúng 10 chữ số và bắt đầu bằng số 0.");
        }
    }

    // Parse dd/MM/yyyy. Việc "không ở tương lai" của ngày sinh do validateAge kiểm tra.
    public static LocalDate validateDate(String dateStr, String fieldName) throws InvalidDataException {
        requireNonEmpty(dateStr, fieldName);
        try {
            return LocalDate.parse(dateStr.trim(), DATE_PARSER);
        } catch (DateTimeParseException e) {
            throw new InvalidDataException(fieldName
                    + " không hợp lệ, phải là ngày có thật và đúng dạng dd/MM/yyyy (ví dụ 05/11/2026).");
        }
    }

    // Không ở tương lai và đủ 12 tuổi trở lên.
    public static void validateAge(LocalDate dob) throws InvalidDataException {
        if (dob == null) {
            throw new InvalidDataException("Ngày sinh không được để trống.");
        }
        LocalDate today = LocalDate.now();
        if (dob.isAfter(today)) {
            throw new InvalidDataException("Ngày sinh không được ở tương lai.");
        }
        if (Period.between(dob, today).getYears() < MIN_AGE) {
            throw new InvalidDataException("Hội viên phải từ " + MIN_AGE + " tuổi trở lên.");
        }
    }

    // 100 - 250 cm.
    public static double validateHeight(String heightStr) throws InvalidDataException {
        return parseInRange(heightStr, "Chiều cao", HEIGHT_MIN, HEIGHT_MAX, "cm");
    }

    // 20 - 300 kg.
    public static double validateWeight(String weightStr) throws InvalidDataException {
        return parseInRange(weightStr, "Cân nặng", WEIGHT_MIN, WEIGHT_MAX, "kg");
    }

    // Cho phép rỗng; nếu có nhập thì phải đúng định dạng email.
    public static void validateEmail(String email) throws InvalidDataException {
        if (email == null || email.trim().isEmpty()) {
            return;
        }
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new InvalidDataException("Email không đúng định dạng (ví dụ ten@example.com).");
        }
    }

    // Trường mô tả tùy chọn, tối đa 255 ký tự theo Bảng 1.7. Dùng chung cho ghi chú lượt tập,
    // mô tả quyền lợi của gói và mọi ô mô tả khác có cùng giới hạn; để trống là hợp lệ.
    public static void validateNote(String note) throws InvalidDataException {
        if (note == null) {
            return;
        }
        if (note.trim().length() > TEXT_MAX_LENGTH) {
            throw new InvalidDataException("Ghi chú tối đa " + TEXT_MAX_LENGTH + " ký tự.");
        }
    }

    // Ngày giờ nhập tay, dùng cho ô sửa giờ ra thủ công (UC-14). Hàm này chỉ kiểm tra
    // ĐỊNH DẠNG và trả về giá trị đã đọc được; còn hai quy tắc "không sớm hơn giờ vào"
    // và "không ở tương lai" của Bảng 1.7 do CheckInDAO.checkOut kiểm tra, vì chỉ nơi đó
    // mới biết giờ vào của lượt tập.
    public static LocalDateTime validateDateTime(String dateTimeStr, String fieldName)
            throws InvalidDataException {
        requireNonEmpty(dateTimeStr, fieldName);
        try {
            return LocalDateTime.parse(dateTimeStr.trim(), DATETIME_PARSER);
        } catch (DateTimeParseException e) {
            throw new InvalidDataException(fieldName
                    + " không hợp lệ, phải đúng dạng dd/MM/yyyy HH:mm (ví dụ 05/11/2026 18:30).");
        }
    }

    /**
     * Dùng chung cho chiều cao và cân nặng. Kiểm tra bằng regex trước khi parse vì
     * Double.parseDouble chấp nhận cả "170d", "NaN", "1e2"... là những thứ không phải số người dùng gõ.
     */
    private static double parseInRange(String text, String fieldName, double min, double max, String unit)
            throws InvalidDataException {
        requireNonEmpty(text, fieldName);
        String s = text.trim();
        if (!NUMBER_PATTERN.matcher(s).matches()) {
            throw new InvalidDataException(fieldName + " phải là số, không chứa chữ hay ký tự lạ.");
        }
        double value = Double.parseDouble(s.replace(',', '.'));
        if (value < min || value > max) {
            throw new InvalidDataException(String.format("%s phải từ %.0f đến %.0f %s.", fieldName, min, max, unit));
        }
        return value;
    }
}
