package exception;

/**
 * Dữ liệu bị trùng.
 *
 * Tình huống phát sinh (Bảng 1.8 – Chương 1):
 * Số điện thoại đã tồn tại trong hệ thống; tên gói trùng với gói khác đang bán.
 *
 * Là ngoại lệ kiểm tra (checked exception) nên trình biên dịch buộc nơi gọi
 * phải bắt hoặc khai báo, nhờ vậy không lỗi nghiệp vụ nào bị bỏ sót.
 */
public class DuplicateDataException extends Exception {

    private static final long serialVersionUID = 1L;

    public DuplicateDataException(String message) {
        super(message);
    }

    public DuplicateDataException(String message, Throwable cause) {
        super(message, cause);
    }
}
