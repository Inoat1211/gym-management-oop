package model;

/**
 * Kết quả của một lần hủy thẻ kèm hoàn tiền.
 *
 * Lớp này KHÔNG tương ứng bảng nào trong cơ sở dữ liệu. Nó chỉ là cái hộp để
 * CardDAO.cancelCardWithRefund(...) gói kết quả lại rồi trả về một lần cho
 * tầng trên, thay vì phải trả nhiều giá trị rời rạc.
 *
 * Màn hình hủy thẻ cần biết đủ ba điều: hoàn bao nhiêu tiền, áp dụng quy tắc
 * nào trong năm trường hợp A đến E, và số phiếu hoàn tiền là bao nhiêu.
 */
public class RefundResult {

    // ===== Thuộc tính =====
    private String cardId;            // thẻ vừa bị hủy
    private double refundAmount;      // số tiền hoàn, có thể bằng 0
    private String appliedCase;       // "A", "B", "C", "D" hoặc "E"
    private String ruleDescription;   // câu giải thích để hiện cho Quản lý xem
    private String refundReceiptCode; // HT001...; null khi số tiền hoàn bằng 0

    // ===== Hàm dựng =====

    public RefundResult() {
    }

    public RefundResult(String cardId, double refundAmount, String appliedCase,
                        String ruleDescription, String refundReceiptCode) {
        this.cardId = cardId;
        this.refundAmount = refundAmount;
        this.appliedCase = appliedCase;
        this.ruleDescription = ruleDescription;
        this.refundReceiptCode = refundReceiptCode;
    }

    // ===== Hàm tiện lợi =====

    /**
     * Lần hủy này có phát sinh tiền hoàn hay không.
     * Khi trả về false thì hệ thống vẫn hủy thẻ nhưng phải hiện cảnh báo
     * "không hoàn tiền" và bắt Quản lý xác nhận lại, theo mục 1.4.7.
     */
    public boolean hasRefund() {
        return refundAmount > 0;
    }

    // ===== Getter và Setter =====

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
    }

    public double getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(double refundAmount) {
        this.refundAmount = refundAmount;
    }

    public String getAppliedCase() {
        return appliedCase;
    }

    public void setAppliedCase(String appliedCase) {
        this.appliedCase = appliedCase;
    }

    public String getRuleDescription() {
        return ruleDescription;
    }

    public void setRuleDescription(String ruleDescription) {
        this.ruleDescription = ruleDescription;
    }

    public String getRefundReceiptCode() {
        return refundReceiptCode;
    }

    public void setRefundReceiptCode(String refundReceiptCode) {
        this.refundReceiptCode = refundReceiptCode;
    }

    @Override
    public String toString() {
        return "Hủy thẻ " + cardId + ", trường hợp " + appliedCase
                + ", hoàn " + (long) refundAmount + " đồng";
    }
}
