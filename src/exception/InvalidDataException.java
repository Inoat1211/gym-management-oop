package exception;

/**
 * Dữ liệu không hợp lệ hoặc thao tác không được phép.
 *
 * Tình huống phát sinh (Bảng 1.8 – Chương 1):
 * Nhập sai định dạng hoặc ngoài miền giá trị; bảo lưu thẻ không được bảo lưu hoặc vượt hạn mức; xóa hội viên đã từng mua thẻ; hủy thẻ đã hết hạn hoặc đã hủy; gia hạn thẻ chưa hiệu lực hoặc đã hủy; chọn gói ngừng bán; xác minh hội viên không khớp; thao tác vượt quyền của vai trò hiện tại.
 *
 * Là ngoại lệ kiểm tra (checked exception) nên trình biên dịch buộc nơi gọi
 * phải bắt hoặc khai báo, nhờ vậy không lỗi nghiệp vụ nào bị bỏ sót.
 */
public class InvalidDataException extends Exception {

    private static final long serialVersionUID = 1L;

    public InvalidDataException(String message) {
        super(message);
    }

    public InvalidDataException(String message, Throwable cause) {
        super(message, cause);
    }
}
