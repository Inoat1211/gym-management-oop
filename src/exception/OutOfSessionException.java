package exception;

/**
 * Thẻ buổi đã hết buổi.
 *
 * Tình huống phát sinh (Bảng 1.8 – Chương 1):
 * Số buổi còn lại của thẻ buổi bằng 0.
 *
 * Là ngoại lệ kiểm tra (checked exception) nên trình biên dịch buộc nơi gọi
 * phải bắt hoặc khai báo, nhờ vậy không lỗi nghiệp vụ nào bị bỏ sót.
 */
public class OutOfSessionException extends Exception {

    private static final long serialVersionUID = 1L;

    public OutOfSessionException(String message) {
        super(message);
    }

    public OutOfSessionException(String message, Throwable cause) {
        super(message, cause);
    }
}
