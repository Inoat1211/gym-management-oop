package model;

import util.MoneyUtil;

import java.time.LocalDateTime;

/**
 * Lớp thực thể Giao dịch, tương ứng một dòng của bảng tbl_payment.
 *
 * Một đối tượng Payment có thể là hóa đơn thanh toán (mã HD001...) hoặc
 * phiếu hoàn tiền (mã HT001...), phân biệt bằng thuộc tính type.
 * Giao dịch đã ghi thì không bao giờ được sửa hay xóa, để giữ dấu vết doanh thu.
 */
public class Payment {

    // ===== Hai loại giao dịch, khớp ràng buộc chk_payment_type =====
    public static final String TYPE_PAYMENT = "PAYMENT"; // thu tiền, mã HD
    public static final String TYPE_REFUND  = "REFUND";  // hoàn tiền, mã HT

    // ===== Bốn hình thức, khớp ràng buộc chk_payment_method =====
    public static final String METHOD_CASH     = "CASH";     // tiền mặt
    public static final String METHOD_TRANSFER = "TRANSFER"; // chuyển khoản
    public static final String METHOD_CARD     = "CARD";     // quẹt thẻ ngân hàng
    public static final String METHOD_EWALLET  = "EWALLET";  // ví điện tử

    // ===== Thuộc tính =====
    private int id;                  // khóa chính, cơ sở dữ liệu tự tăng
    private String receiptCode;      // HD001 hoặc HT001
    private String cardId;           // thẻ gắn với giao dịch này
    private String type;             // PAYMENT hoặc REFUND
    private double amount;           // số tiền, luôn lớn hơn 0
    private String method;           // một trong bốn hình thức ở trên
    private LocalDateTime paidAt;    // thời điểm giao dịch
    private Integer originId;        // id của hóa đơn gốc; chỉ phiếu hoàn mới có, còn lại null
    private String note;             // ghi chú, có thể null

    // ===== Hàm dựng =====

    public Payment() {
    }

    /**
     * Hàm dựng dùng khi tạo giao dịch THU TIỀN mới.
     * Chưa có id vì cơ sở dữ liệu sẽ tự sinh, và originId luôn để null.
     */
    public Payment(String receiptCode, String cardId, double amount, String method, String note) {
        this.receiptCode = receiptCode;
        this.cardId = cardId;
        this.type = TYPE_PAYMENT;
        this.amount = amount;
        this.method = method;
        this.paidAt = LocalDateTime.now();
        this.originId = null;
        this.note = note;
    }

    /**
     * Hàm dựng dùng khi tạo PHIẾU HOÀN TIỀN.
     * Bắt buộc phải có originId trỏ về hóa đơn gốc, nếu không cơ sở dữ liệu
     * sẽ chặn vì vi phạm ràng buộc chk_payment_origin.
     */
    public Payment(String receiptCode, String cardId, double amount, String method,
                   int originId, String note) {
        this.receiptCode = receiptCode;
        this.cardId = cardId;
        this.type = TYPE_REFUND;
        this.amount = amount;
        this.method = method;
        this.paidAt = LocalDateTime.now();
        this.originId = originId;
        this.note = note;
    }

    /** Hàm dựng đầy đủ, dùng khi PaymentDAO đọc một dòng từ cơ sở dữ liệu lên. */
    public Payment(int id, String receiptCode, String cardId, String type, double amount,
                   String method, LocalDateTime paidAt, Integer originId, String note) {
        this.id = id;
        this.receiptCode = receiptCode;
        this.cardId = cardId;
        this.type = type;
        this.amount = amount;
        this.method = method;
        this.paidAt = paidAt;
        this.originId = originId;
        this.note = note;
    }

    // ===== Hàm tiện lợi =====

    /** Giao dịch này là thu tiền hay không. */
    public boolean isPayment() {
        return TYPE_PAYMENT.equals(type);
    }

    /** Giao dịch này là hoàn tiền hay không. */
    public boolean isRefund() {
        return TYPE_REFUND.equals(type);
    }

    /** Tên tiếng Việt của hình thức, dùng khi hiển thị trên bảng và trên hóa đơn. */
    public String getMethodName() {
        if (METHOD_CASH.equals(method)) {
            return "Tiền mặt";
        } else if (METHOD_TRANSFER.equals(method)) {
            return "Chuyển khoản";
        } else if (METHOD_CARD.equals(method)) {
            return "Quẹt thẻ ngân hàng";
        } else if (METHOD_EWALLET.equals(method)) {
            return "Ví điện tử";
        } else {
            return method;
        }
    }

    // ===== Getter và Setter =====

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getReceiptCode() {
        return receiptCode;
    }

    public void setReceiptCode(String receiptCode) {
        this.receiptCode = receiptCode;
    }

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public Integer getOriginId() {
        return originId;
    }

    public void setOriginId(Integer originId) {
        this.originId = originId;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    @Override
    public String toString() {
        // Chuỗi này hiện trong hộp chọn biên lai của InvoiceDialog nên phải ngăn cách
        // hàng nghìn bằng dấu chấm theo mục 3 của Quy ước, không in số trần.
        return receiptCode + " - " + MoneyUtil.format(amount) + " - " + getMethodName();
    }
}
