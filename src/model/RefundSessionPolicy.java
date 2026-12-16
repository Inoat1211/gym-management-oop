package model;

import util.MoneyUtil;
import java.time.LocalDate;

/**
 * Trường hợp C của Bảng 1.4 — THẺ BUỔI.
 *
 * Điều kiện: thẻ thuộc loại SESSION (và không rơi vào A, B — do thứ tự xét bảo đảm).
 * Số tiền hoàn: số buổi còn lại nhân với đơn giá một buổi,
 *               trong đó đơn giá một buổi = giá bán chia số buổi ĐÃ MUA.
 *
 * Mục 1.4.7 nói rõ hai điều mà lớp này phải tôn trọng:
 *   - "Số buổi đã mua là số buổi của gói tại lúc bán, không tính buổi dư được cộng dồn
 *     khi gia hạn" nên mẫu số lấy getBoughtSessions(), không lấy số buổi hiện có.
 *   - "số buổi được tính hoàn không vượt quá số buổi đã mua" nên nếu thẻ được cộng dồn
 *     buổi dư lúc gia hạn, phần dư đó không được hoàn.
 */
public class RefundSessionPolicy implements RefundPolicy {

    @Override
    public boolean isApplicable(MembershipCard card, LocalDate today,
                                boolean hasCheckedIn, LocalDate paidDate) {
        return MembershipCard.TYPE_SESSION.equals(card.getCardType());
    }

    @Override
    public long calculateRefund(MembershipCard card, LocalDate today,
                                boolean hasCheckedIn, LocalDate paidDate) {
        Integer bought = card.getBoughtSessions();
        Integer remaining = card.getRemainingSessions();

        // Thiếu dữ liệu hoặc không còn buổi nào thì không hoàn đồng nào.
        if (bought == null || bought <= 0 || remaining == null || remaining <= 0) {
            return 0;
        }

        // Không hoàn quá số buổi đã mua, dù thẻ đang giữ thêm buổi dư từ lần gia hạn.
        int refundable = Math.min(remaining, bought);

        double pricePerSession = card.getPrice() / bought;
        double amount = refundable * pricePerSession;

        // Mục 1.4.7: tiền hoàn không bao giờ vượt quá giá bán của thẻ.
        amount = Math.min(amount, card.getPrice());

        return MoneyUtil.roundDownToThousand(amount);
    }
}
