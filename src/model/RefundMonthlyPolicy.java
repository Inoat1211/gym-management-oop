package model;

import java.time.LocalDate;

/**
 * Trường hợp D của Bảng 1.4 — THẺ THÁNG (gói 1 tháng, 3 tháng).
 *
 * Điều kiện: thẻ thuộc loại MONTHLY (và không rơi vào A, B — do thứ tự xét bảo đảm).
 * Số tiền hoàn: 0 đồng.
 *
 * Thẻ VẪN ĐƯỢC HỦY nếu Quản lý xác nhận; mục 1.4.7 yêu cầu lúc đó phải hiện cảnh báo
 * "không hoàn tiền" và hỏi xác nhận thêm một lần. Việc cảnh báo đó do CancelCardDialog
 * làm, dựa vào RefundResult.hasRefund() trả về false.
 */
public class RefundMonthlyPolicy implements RefundPolicy {

    @Override
    public boolean isApplicable(MembershipCard card, LocalDate today,
                                boolean hasCheckedIn, LocalDate paidDate) {
        return MembershipCard.TYPE_MONTHLY.equals(card.getCardType());
    }

    @Override
    public long calculateRefund(MembershipCard card, LocalDate today,
                                boolean hasCheckedIn, LocalDate paidDate) {
        return 0;
    }
}
