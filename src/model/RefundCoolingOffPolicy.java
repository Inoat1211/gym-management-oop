package model;

import util.MoneyUtil;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Trường hợp B của Bảng 1.4 — HỦY SỚM.
 *
 * Điều kiện: hủy không quá 3 ngày sau ngày thanh toán VÀ thẻ chưa có lượt check-in nào.
 * Số tiền hoàn: 100% giá bán, vì hội viên gần như chưa dùng thẻ.
 *
 * Trường hợp A đã được xét trước nên lớp này không kiểm tra lại (xem ghi chú ở RefundPolicy).
 */
public class RefundCoolingOffPolicy implements RefundPolicy {

    /** Số ngày được hoàn đầy đủ tính từ ngày thanh toán, theo Bảng 1.4. */
    public static final int COOLING_OFF_DAYS = 3;

    @Override
    public boolean isApplicable(MembershipCard card, LocalDate today,
                                boolean hasCheckedIn, LocalDate paidDate) {
        if (hasCheckedIn || paidDate == null) {
            return false;
        }
        // Đếm số ngày từ ngày thanh toán đến ngày hủy; đúng 3 ngày vẫn được hoàn đầy đủ.
        long daysSincePaid = ChronoUnit.DAYS.between(paidDate, today);
        return daysSincePaid >= 0 && daysSincePaid <= COOLING_OFF_DAYS;
    }

    @Override
    public long calculateRefund(MembershipCard card, LocalDate today,
                                boolean hasCheckedIn, LocalDate paidDate) {
        return MoneyUtil.roundDownToThousand(card.getPrice());
    }
}
