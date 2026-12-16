package model;

import util.MoneyUtil;
import java.time.LocalDate;

/**
 * Trường hợp A của Bảng 1.4 — THẺ CHƯA BẮT ĐẦU.
 *
 * Điều kiện: hôm nay sớm hơn ngày bắt đầu của thẻ.
 * Số tiền hoàn: 100% giá bán, vì hội viên chưa dùng thẻ ngày nào.
 */
public class RefundNotStartedPolicy implements RefundPolicy {

    @Override
    public boolean isApplicable(MembershipCard card, LocalDate today,
                                boolean hasCheckedIn, LocalDate paidDate) {
        return today.isBefore(card.getStartDate());
    }

    @Override
    public long calculateRefund(MembershipCard card, LocalDate today,
                                boolean hasCheckedIn, LocalDate paidDate) {
        return MoneyUtil.roundDownToThousand(card.getPrice());
    }
}
