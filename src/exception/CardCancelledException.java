package exception;

/**
 * Thẻ đã bị hủy.
 *
 * Tình huống phát sinh (Bảng 1.8 – Chương 1):
 * Dùng thẻ đã hủy để check-in. Được ném bởi checkValid().
 *
 * Là ngoại lệ kiểm tra (checked exception) nên trình biên dịch buộc nơi gọi
 * phải bắt hoặc khai báo, nhờ vậy không lỗi nghiệp vụ nào bị bỏ sót.
 */
public class CardCancelledException extends Exception {

    private static final long serialVersionUID = 1L;

    public CardCancelledException(String message) {
        super(message);
    }

    public CardCancelledException(String message, Throwable cause) {
        super(message, cause);
    }
}
