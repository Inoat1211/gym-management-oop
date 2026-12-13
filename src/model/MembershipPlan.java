package model;

/**
 * Lớp thực thể Gói tập, tương ứng một dòng của bảng tbl_membership_plan.
 *
 * Gói tập giữ các con số thương mại: tên gói, thời hạn, số buổi, giá niêm yết,
 * mức ưu đãi. Còn cách thẻ hoạt động (điều kiện hợp lệ, bảo lưu, hoàn tiền)
 * là việc của bốn lớp thẻ trong cây MembershipCard, không phải của lớp này.
 */
public class MembershipPlan {

    // ===== Bốn mã loại thẻ hợp lệ, khớp với ràng buộc chk_plan_type trong CSDL =====
    public static final String TYPE_SESSION = "SESSION";
    public static final String TYPE_MONTHLY = "MONTHLY";
    public static final String TYPE_YEARLY  = "YEARLY";
    public static final String TYPE_VIP     = "VIP";

    // ===== Thuộc tính =====
    private String planId;         // GOI001, GOI002...
    private String planName;       // không trùng với gói khác đang bán
    private String cardType;       // một trong bốn mã ở trên
    private int durationDays;      // thời hạn, từ 1 đến 1095 ngày
    private Integer sessionCount;  // số buổi; chỉ thẻ buổi mới có, loại khác để null
    private double listPrice;      // giá niêm yết
    private int discountPercent;   // mức ưu đãi, từ 0 đến 50
    private String benefits;       // mô tả quyền lợi, có thể null
    private boolean onSale;        // true là đang bán, false là đã ngừng bán

    // ===== Hàm dựng =====

    public MembershipPlan() {
    }

    /** Hàm dựng đầy đủ, dùng khi PlanDAO đọc một dòng từ cơ sở dữ liệu lên. */
    public MembershipPlan(String planId, String planName, String cardType, int durationDays,
                          Integer sessionCount, double listPrice, int discountPercent,
                          String benefits, boolean onSale) {
        this.planId = planId;
        this.planName = planName;
        this.cardType = cardType;
        this.durationDays = durationDays;
        this.sessionCount = sessionCount;
        this.listPrice = listPrice;
        this.discountPercent = discountPercent;
        this.benefits = benefits;
        this.onSale = onSale;
    }

    // ===== Phép tính riêng của gói tập =====

    /**
     * Giá bán thực tế theo mục 1.4.2 của Chương 1:
     *     giá bán = giá niêm yết nhân với (1 trừ mức ưu đãi), làm tròn XUỐNG hàng nghìn.
     *
     * Ví dụ: thẻ năm niêm yết 6.000.000 ưu đãi 25% thì giá bán là 4.500.000.
     */
    public double getSellingPrice() {
        double priceAfterDiscount = listPrice * (100 - discountPercent) / 100.0;
        // Math.floor cắt bỏ phần lẻ, chia rồi nhân lại 1000 để làm tròn xuống hàng nghìn.
        return Math.floor(priceAfterDiscount / 1000) * 1000;
    }

    /** Gói này có phải thẻ buổi hay không. Chỉ thẻ buổi mới có số buổi. */
    public boolean isSessionPlan() {
        return TYPE_SESSION.equals(cardType);
    }

    // ===== Getter và Setter =====

    public String getPlanId() {
        return planId;
    }

    public void setPlanId(String planId) {
        this.planId = planId;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public String getCardType() {
        return cardType;
    }

    public void setCardType(String cardType) {
        this.cardType = cardType;
    }

    public int getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(int durationDays) {
        this.durationDays = durationDays;
    }

    public Integer getSessionCount() {
        return sessionCount;
    }

    public void setSessionCount(Integer sessionCount) {
        this.sessionCount = sessionCount;
    }

    public double getListPrice() {
        return listPrice;
    }

    public void setListPrice(double listPrice) {
        this.listPrice = listPrice;
    }

    public int getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(int discountPercent) {
        this.discountPercent = discountPercent;
    }

    public String getBenefits() {
        return benefits;
    }

    public void setBenefits(String benefits) {
        this.benefits = benefits;
    }

    public boolean isOnSale() {
        return onSale;
    }

    public void setOnSale(boolean onSale) {
        this.onSale = onSale;
    }

    /** Hiển thị trong JComboBox chọn gói khi bán thẻ. */
    @Override
    public String toString() {
        return planName + " - " + (long) getSellingPrice() + " đồng";
    }
}
