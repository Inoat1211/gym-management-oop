package exception;

/**
 * Thẻ không còn hiệu lực theo ngày.
 *
 * Tình huống phát sinh (Bảng 1.8 – Chương 1):
 * Thẻ chưa đến ngày bắt đầu hoặc đã quá ngày hết hạn. Thông báo phải nêu rõ là trường hợp nào.
 *
 * Là ngoại lệ kiểm tra (checked exception) nên trình biên dịch buộc nơi gọi
 * phải bắt hoặc khai báo, nhờ vậy không lỗi nghiệp vụ nào bị bỏ sót.
 */
public class CardExpiredException extends Exception {

    private static final long serialVersionUID = 1L;

    public CardExpiredException(String message) {
        super(message);
    }

    public CardExpiredException(String message, Throwable cause) {
        super(message, cause);
    }
}
