package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import exception.InvalidDataException;

/**
 * Lớp tạo thẻ theo mẫu Simple Factory.
 *
 * Vấn đề nó giải quyết: có bốn loại thẻ ứng với bốn lớp khác nhau. Nếu chỗ nào
 * cần thẻ cũng tự viết lệnh chọn lớp thì mã bị lặp, và thêm loại thẻ mới phải
 * sửa nhiều nơi. Gom việc chọn lớp vào đúng một chỗ là lớp này.
 *
 * Hai phương thức, dùng cho hai tình huống khác nhau:
 *   - createNewCard(...)      : khi BÁN một thẻ mới, mọi con số lấy từ gói tập.
 *   - createFromDatabase(...) : khi ĐỌC một dòng từ cơ sở dữ liệu lên.
 *
 * Cả hai đều là phương thức tĩnh nên gọi thẳng CardFactory.createNewCard(...),
 * không cần tạo đối tượng CardFactory.
 *
 * Lớp này nằm ở package model nên KHÔNG được gọi PlanDAO để tự tra gói tập.
 * Gói tập phải do tầng gọi truyền vào.
 */
public class CardFactory {

    /** Hàm dựng để private vì lớp này chỉ gồm phương thức tĩnh, không ai tạo đối tượng của nó. */
    private CardFactory() {
    }

    /**
     * Tạo một thẻ MỚI từ gói tập mà hội viên chọn mua.
     *
     * Factory tự tính hai thứ theo mục 1.4.2 của Chương 1:
     *   - Ngày hết hạn = ngày bắt đầu + thời hạn của gói - 1 ngày
     *   - Giá bán      = giá niêm yết sau ưu đãi, làm tròn xuống nghìn
     *
     * Thẻ buổi được cấp đủ số buổi của gói. Thẻ VIP được chép mô tả quyền lợi
     * của gói sang. Thẻ mới luôn ở trạng thái chưa hủy và chưa bảo lưu ngày nào.
     */
    public static MembershipCard createNewCard(String cardId, String memberId,
            MembershipPlan plan, LocalDate startDate) throws InvalidDataException {

        // ===== Kiểm tra đầu vào =====
        if (plan == null) {
            throw new InvalidDataException("Chưa chọn gói tập.");
        }
        if (startDate == null) {
            throw new InvalidDataException("Chưa chọn ngày bắt đầu.");
        }
        if (startDate.isBefore(LocalDate.now())) {
            // Bảng 1.7: ngày bắt đầu không được sớm hơn ngày hiện tại.
            throw new InvalidDataException(
                    "Ngày bắt đầu không được là ngày đã qua.");
        }
        if (!plan.isOnSale()) {
            // Bảng 1.8: chọn gói đã ngừng bán là dữ liệu không hợp lệ.
            throw new InvalidDataException(
                    "Gói \"" + plan.getPlanName() + "\" đã ngừng bán, không đăng ký được.");
        }

        // ===== Tính các giá trị chung cho mọi loại thẻ =====
        LocalDate endDate = startDate.plusDays(plan.getDurationDays() - 1);
        double price = plan.getSellingPrice();
        String cardType = plan.getCardType();

        // ===== Chọn đúng lớp con để tạo =====
        if (MembershipCard.TYPE_SESSION.equals(cardType)) {
            Integer sessions = plan.getSessionCount();
            if (sessions == null || sessions < 1) {
                throw new InvalidDataException(
                        "Gói thẻ buổi \"" + plan.getPlanName() + "\" chưa khai số buổi.");
            }
            // Thẻ buổi: số buổi đã mua và số buổi còn lại ban đầu bằng nhau.
            return new SessionCard(cardId, memberId, plan.getPlanId(), startDate, endDate,
                    sessions, sessions, 0, price, false, null, null);

        } else if (MembershipCard.TYPE_MONTHLY.equals(cardType)) {
            return new MonthlyCard(cardId, memberId, plan.getPlanId(), startDate, endDate,
                    0, price, false, null, null);

        } else if (MembershipCard.TYPE_YEARLY.equals(cardType)) {
            return new YearlyCard(cardId, memberId, plan.getPlanId(), startDate, endDate,
                    0, price, false, null, null);

        } else if (MembershipCard.TYPE_VIP.equals(cardType)) {
            // Thẻ VIP: chép mô tả quyền lợi của gói sang thẻ.
            return new VipCard(cardId, memberId, plan.getPlanId(), startDate, endDate,
                    0, plan.getBenefits(), price, false, null, null);

        } else {
            throw new InvalidDataException(
                    "Loại thẻ không hợp lệ: " + cardType
                            + ". Chỉ nhận SESSION, MONTHLY, YEARLY hoặc VIP.");
        }
    }

    /**
     * Dựng lại đối tượng thẻ từ MỘT DÒNG đã đọc lên từ cơ sở dữ liệu.
     *
     * Mười bốn tham số, đúng bằng và đúng thứ tự 14 cột của tbl_membership_card,
     * để lúc viết CardDAO chỉ việc đọc từ trên xuống cho khỏi nhầm.
     *
     * Hàm này KHÔNG kiểm tra dữ liệu, vì dữ liệu đã nằm trong cơ sở dữ liệu và
     * đã qua các ràng buộc CHECK ở đó rồi.
     */
    public static MembershipCard createFromDatabase(String cardId, String memberId, String planId,
            String cardType, LocalDate startDate, LocalDate endDate,
            Integer boughtSessions, Integer remainingSessions, int frozenDaysUsed,
            String vipBenefit, double price,
            boolean cancelled, LocalDateTime cancelledAt, String cancelReason) {

        if (MembershipCard.TYPE_SESSION.equals(cardType)) {
            return new SessionCard(cardId, memberId, planId, startDate, endDate,
                    boughtSessions, remainingSessions, frozenDaysUsed, price,
                    cancelled, cancelledAt, cancelReason);

        } else if (MembershipCard.TYPE_MONTHLY.equals(cardType)) {
            return new MonthlyCard(cardId, memberId, planId, startDate, endDate,
                    frozenDaysUsed, price, cancelled, cancelledAt, cancelReason);

        } else if (MembershipCard.TYPE_YEARLY.equals(cardType)) {
            return new YearlyCard(cardId, memberId, planId, startDate, endDate,
                    frozenDaysUsed, price, cancelled, cancelledAt, cancelReason);

        } else if (MembershipCard.TYPE_VIP.equals(cardType)) {
            return new VipCard(cardId, memberId, planId, startDate, endDate,
                    frozenDaysUsed, vipBenefit, price, cancelled, cancelledAt, cancelReason);

        } else {
            // Dữ liệu trong cơ sở dữ liệu sai loại thẻ là lỗi kỹ thuật, không phải
            // lỗi người dùng nhập, nên ném RuntimeException theo quy ước mục 4.3.
            throw new RuntimeException(
                    "Lỗi cơ sở dữ liệu: thẻ " + cardId + " có loại thẻ lạ là " + cardType);
        }
    }
}
