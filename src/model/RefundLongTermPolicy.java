package model;

import util.MoneyUtil;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Trường hợp E của Bảng 1.4 — THẺ NĂM và THẺ VIP.
 *
 * Điều kiện: thẻ thuộc loại YEARLY hoặc VIP (và không rơi vào A, B — do thứ tự xét bảo đảm).
 * Số tiền hoàn: giá bán × (số ngày còn lại ÷ tổng số ngày hiệu lực) × 80%,
 *               tức là hoàn theo phần chưa dùng rồi trừ 20% phí xử lý.
 *
 * Hai con số trong công thức lấy đúng định nghĩa ở mục 1.4.7:
 *   - số ngày còn lại: từ ngày kế tiếp của ngày hủy đến hết ngày hết hạn,
 *     chính là card.getRemainingDays(today) đã cài sẵn ở lớp cha.
 *   - tổng số ngày hiệu lực: ngày hết hạn trừ ngày bắt đầu cộng 1, ĐÃ gồm cả số ngày
 *     bảo lưu, vì bảo lưu cộng thẳng vào ngày hết hạn nên nó tự nằm trong hiệu số này.
 *
 * Ví dụ kiểm chứng của mục 1.4.7: thẻ năm giá 4.500.000 đồng, bắt đầu 01/11/2026,
 * hủy ngày 20/11/2026 thì còn 345 trên tổng 365 ngày, tiền hoàn
 * 4.500.000 × 345 ÷ 365 × 80% = 3.402.739 đồng, làm tròn xuống thành 3.402.000 đồng.
 */
public class RefundLongTermPolicy implements RefundPolicy {

    /** Phí xử lý khi hủy thẻ dài hạn, tính theo phần trăm giá trị phần chưa dùng (Bảng 1.4). */
    public static final int REFUND_FEE_PERCENT = 20;

    @Override
    public boolean isApplicable(MembershipCard card, LocalDate today,
                                boolean hasCheckedIn, LocalDate paidDate) {
        String type = card.getCardType();
        return MembershipCard.TYPE_YEARLY.equals(type) || MembershipCard.TYPE_VIP.equals(type);
    }

    @Override
    public long calculateRefund(MembershipCard card, LocalDate today,
                                boolean hasCheckedIn, LocalDate paidDate) {
        long totalDays = countTotalDays(card);
        if (totalDays <= 0) {
            return 0;
        }

        // Thẻ đã hết hạn thì getRemainingDays trả về số âm; lúc đó không hoàn đồng nào.
        // (Mục 1.4.7 vốn đã cấm hủy thẻ hết hạn, đây chỉ là chặn cho chắc.)
        long remainingDays = Math.max(0, card.getRemainingDays(today));

        double unusedValue = card.getPrice() * remainingDays / totalDays;
        double amount = unusedValue * (100 - REFUND_FEE_PERCENT) / 100.0;

        // Mục 1.4.7: tiền hoàn không bao giờ vượt quá giá bán của thẻ.
        amount = Math.min(amount, card.getPrice());

        return MoneyUtil.roundDownToThousand(amount);
    }

    /**
     * Tổng số ngày hiệu lực của thẻ = ngày hết hạn − ngày bắt đầu + 1.
     * Để riêng ở đây chứ không thêm hàm vào MembershipCard, vì chỉ mỗi trường hợp E cần đến nó.
     */
    private long countTotalDays(MembershipCard card) {
        return ChronoUnit.DAYS.between(card.getStartDate(), card.getEndDate()) + 1;
    }
}
