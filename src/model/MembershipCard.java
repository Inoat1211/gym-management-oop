package model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import exception.CardCancelledException;
import exception.CardExpiredException;
import exception.InvalidDataException;
import exception.OutOfSessionException;

/**
 * Lớp trừu tượng Thẻ hội viên, tương ứng một dòng của bảng tbl_membership_card.
 *
 * Đây là lớp cha của bốn loại thẻ: SessionCard, MonthlyCard, YearlyCard, VipCard.
 * Bốn loại cùng có các thông tin chung ở lớp này (hội viên sở hữu, gói đã mua,
 * ngày bắt đầu, ngày hết hạn, giá bán), nhưng KHÁC NHAU ở ba điểm, nên ba điểm
 * đó được khai báo trừu tượng để mỗi lớp con tự quyết định:
 *
 *   1. checkValid(...) - điều kiện hợp lệ để được vào tập
 *   2. freezeCard(...) - có được bảo lưu hay không, tối đa bao nhiêu ngày
 *   3. getStatus(...)  - trạng thái hiện tại của thẻ
 *
 * Đó chính là tính kế thừa và tính đa hình của đồ án: cùng một lời gọi
 * card.checkValid(today), nhưng thẻ buổi chạy khác thẻ tháng.
 *
 * Lớp này KHÔNG có phương thức tính tiền hoàn. Theo Phụ lục A.3, việc đó
 * chuyển hẳn sang năm lớp chính sách RefundPolicy theo mẫu Strategy.
 */
public abstract class MembershipCard {

    // ===== Bốn mã loại thẻ, khớp ràng buộc chk_card_type trong cơ sở dữ liệu =====
    public static final String TYPE_SESSION = "SESSION";
    public static final String TYPE_MONTHLY = "MONTHLY";
    public static final String TYPE_YEARLY  = "YEARLY";
    public static final String TYPE_VIP     = "VIP";

    // ===== Năm trạng thái của thẻ, theo Bảng 1.3 của Chương 1 =====
    public static final String STATUS_CANCELLED   = "Đã hủy";
    public static final String STATUS_NOT_STARTED = "Chưa hiệu lực";
    public static final String STATUS_EXPIRED     = "Hết hạn";
    public static final String STATUS_OUT_OF_SESSION = "Hết buổi";
    public static final String STATUS_ACTIVE      = "Đang hiệu lực";

    // ===== Thuộc tính chung của mọi loại thẻ =====
    private String cardId;              // THE001, THE002...
    private String memberId;            // hội viên sở hữu thẻ
    private String planId;              // gói tập đã mua
    private LocalDate startDate;
    private LocalDate endDate;          // = startDate + thời hạn gói - 1 ngày
    private Integer boughtSessions;     // số buổi của gói lúc bán; chỉ thẻ buổi mới có
    private Integer remainingSessions;  // số buổi còn lại; chỉ thẻ buổi mới có
    private int frozenDaysUsed;         // tổng số ngày đã bảo lưu
    private String vipBenefit;          // mô tả quyền lợi; chỉ thẻ VIP mới có
    private double price;               // giá bán thực tế lúc mua, lưu cùng thẻ
    private boolean cancelled;          // thẻ đã bị hủy hay chưa
    private LocalDateTime cancelledAt;  // thời điểm hủy; null nếu chưa hủy
    private String cancelReason;        // lý do hủy; null nếu chưa hủy

    // ===== Hàm dựng =====

    protected MembershipCard() {
    }

    /** Hàm dựng đầy đủ, các lớp con gọi lên bằng super(...). */
    protected MembershipCard(String cardId, String memberId, String planId,
                             LocalDate startDate, LocalDate endDate,
                             Integer boughtSessions, Integer remainingSessions,
                             int frozenDaysUsed, String vipBenefit, double price,
                             boolean cancelled, LocalDateTime cancelledAt, String cancelReason) {
        this.cardId = cardId;
        this.memberId = memberId;
        this.planId = planId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.boughtSessions = boughtSessions;
        this.remainingSessions = remainingSessions;
        this.frozenDaysUsed = frozenDaysUsed;
        this.vipBenefit = vipBenefit;
        this.price = price;
        this.cancelled = cancelled;
        this.cancelledAt = cancelledAt;
        this.cancelReason = cancelReason;
    }

    // ===== Ba phương thức mỗi lớp con phải tự cài đặt =====

    /**
     * Kiểm tra thẻ có được phép vào tập vào ngày checkDate hay không.
     * KHÔNG trả về đúng hoặc sai, mà NÉM RA đúng ngoại lệ tương ứng, để màn
     * hình biết chính xác lý do mà báo cho lễ tân (mục 1.6.2 của Chương 1).
     */
    public abstract void checkValid(LocalDate checkDate)
            throws CardExpiredException, OutOfSessionException, CardCancelledException;

    /**
     * Bảo lưu thẻ thêm số ngày chỉ định.
     * Chỉ thẻ năm và thẻ VIP mới được bảo lưu; hai loại kia ném InvalidDataException.
     */
    public abstract void freezeCard(int days) throws InvalidDataException;

    /** Trả về một trong năm trạng thái ở Bảng 1.3, xét theo đúng thứ tự trong bảng. */
    public abstract String getStatus(LocalDate today);

    /** Mã loại thẻ, dùng khi ghi cơ sở dữ liệu và khi so sánh. */
    public abstract String getCardType();

    /** Tên tiếng Việt của loại thẻ, dùng khi hiển thị lên bảng và in hóa đơn. */
    public abstract String getCardTypeName();

    // ===== Phương thức dùng chung, lớp con không cần viết lại =====

    /**
     * Số ngày còn lại của thẻ tính đến ngày today.
     *
     * Đếm từ ngày kế tiếp của today cho đến hết ngày hết hạn, đúng theo định
     * nghĩa ở mục 1.4.7 của Chương 1. Nhờ vậy cùng một hàm dùng được cho cả
     * hai việc: hiện "số ngày còn lại" trên màn hình check-in (mục 1.4.8) và
     * tính tiền hoàn của thẻ năm, thẻ VIP (trường hợp E, Bảng 1.4).
     *
     * Trả về 0 khi hôm nay chính là ngày hết hạn, và số âm khi thẻ đã quá hạn.
     *
     * Kiểm chứng bằng ví dụ của mục 1.4.7: thẻ năm bắt đầu 01/11/2026 nên hết
     * hạn 31/10/2027; hủy ngày 20/11/2026 thì hàm này trả về 345 ngày.
     */
    public long getRemainingDays(LocalDate today) {
        return ChronoUnit.DAYS.between(today, endDate);
    }

    /** Kiểm tra thẻ ở thời điểm hiện tại. Gọi lại bản nhận tham số ngày ở trên. */
    public void checkValid()
            throws CardExpiredException, OutOfSessionException, CardCancelledException {
        checkValid(LocalDate.now());
    }

    /**
     * Phần kiểm tra GIỐNG NHAU ở cả bốn loại thẻ: đã hủy chưa, đã tới ngày bắt
     * đầu chưa, đã quá hạn chưa. Để protected nên chỉ các lớp con trong cây thẻ
     * gọi được, bên ngoài không thấy. Mỗi lớp con gọi hàm này trước rồi mới
     * kiểm tra thêm phần riêng của mình, nhờ vậy không phải chép đi chép lại.
     *
     * Thứ tự kiểm tra bám đúng Bảng 1.3: đã hủy, chưa hiệu lực, rồi hết hạn.
     */
    protected void checkCommonValidity(LocalDate checkDate)
            throws CardExpiredException, CardCancelledException {
        if (cancelled) {
            throw new CardCancelledException(
                    "Thẻ " + cardId + " đã bị hủy nên không dùng để vào tập được.");
        }
        if (checkDate.isBefore(startDate)) {
            throw new CardExpiredException(
                    "Thẻ " + cardId + " chưa đến ngày bắt đầu. Thẻ có hiệu lực từ ngày "
                            + startDate + ".");
        }
        if (checkDate.isAfter(endDate)) {
            throw new CardExpiredException(
                    "Thẻ " + cardId + " đã hết hạn từ ngày " + endDate + ".");
        }
    }

    /**
     * Phần xác định trạng thái GIỐNG NHAU ở cả bốn loại thẻ, tương ứng ba dòng
     * đầu của Bảng 1.3. Trả về null nghĩa là chưa rơi vào ba trạng thái đó,
     * lớp con sẽ xét tiếp phần riêng của mình.
     */
    protected String getCommonStatus(LocalDate today) {
        if (cancelled) {
            return STATUS_CANCELLED;
        }
        if (today.isBefore(startDate)) {
            return STATUS_NOT_STARTED;
        }
        if (today.isAfter(endDate)) {
            return STATUS_EXPIRED;
        }
        return null;
    }

    /**
     * Phần kiểm tra chung trước khi bảo lưu, dùng cho thẻ năm và thẻ VIP.
     * Theo mục 1.4.6: thẻ phải còn hạn, chưa bị hủy, và mỗi lần tối thiểu 1 ngày.
     */
    protected void checkCommonFreezeRules(int days) throws InvalidDataException {
        if (cancelled) {
            throw new InvalidDataException(
                    "Thẻ " + cardId + " đã bị hủy nên không bảo lưu được.");
        }
        if (LocalDate.now().isAfter(endDate)) {
            throw new InvalidDataException(
                    "Thẻ " + cardId + " đã hết hạn nên không bảo lưu được.");
        }
        if (days < 1) {
            throw new InvalidDataException("Số ngày bảo lưu tối thiểu là 1 ngày.");
        }
    }

    /**
     * Cộng số ngày bảo lưu vào ngày hết hạn và cộng dồn vào số ngày đã dùng,
     * theo mục 1.4.6. Chỉ gọi sau khi đã kiểm tra hợp lệ xong.
     */
    protected void applyFreeze(int days) {
        this.endDate = this.endDate.plusDays(days);
        this.frozenDaysUsed = this.frozenDaysUsed + days;
    }

    // ===== Getter và Setter =====

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
    }

    public String getMemberId() {
        return memberId;
    }

    public void setMemberId(String memberId) {
        this.memberId = memberId;
    }

    public String getPlanId() {
        return planId;
    }

    public void setPlanId(String planId) {
        this.planId = planId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public Integer getBoughtSessions() {
        return boughtSessions;
    }

    public void setBoughtSessions(Integer boughtSessions) {
        this.boughtSessions = boughtSessions;
    }

    public Integer getRemainingSessions() {
        return remainingSessions;
    }

    public void setRemainingSessions(Integer remainingSessions) {
        this.remainingSessions = remainingSessions;
    }

    public int getFrozenDaysUsed() {
        return frozenDaysUsed;
    }

    public void setFrozenDaysUsed(int frozenDaysUsed) {
        this.frozenDaysUsed = frozenDaysUsed;
    }

    public String getVipBenefit() {
        return vipBenefit;
    }

    public void setVipBenefit(String vipBenefit) {
        this.vipBenefit = vipBenefit;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public void setCancelReason(String cancelReason) {
        this.cancelReason = cancelReason;
    }

    /** Dùng khi in ra console lúc gỡ lỗi và khi đổ thẻ vào JComboBox. */
    @Override
    public String toString() {
        return cardId + " - " + getCardTypeName() + " - hết hạn " + endDate;
    }
}
