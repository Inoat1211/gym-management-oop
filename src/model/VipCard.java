package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import exception.CardCancelledException;
import exception.CardExpiredException;
import exception.InvalidDataException;
import exception.OutOfSessionException;

/**
 * Thẻ VIP (mã loại VIP), ví dụ gói "Thẻ VIP".
 *
 * Theo Bảng 1.1 của Chương 1: tập không giới hạn số buổi trong thời hạn,
 * ĐƯỢC BẢO LƯU tối đa 30 ngày, và có thêm quyền lợi riêng (khăn tập, nước
 * uống miễn phí, tủ đồ riêng, 2 buổi huấn luyện viên, 2 lượt dẫn khách mỗi
 * tháng). Quyền lợi được lưu dưới dạng chữ ở thuộc tính vipBenefit của lớp cha.
 */
public class VipCard extends MembershipCard {

    /** Hạn mức bảo lưu của thẻ VIP, theo Bảng 1.1 và mục 1.4.6. */
    public static final int MAX_FREEZE_DAYS = 30;

    public VipCard() {
        super();
    }

    public VipCard(String cardId, String memberId, String planId,
                   LocalDate startDate, LocalDate endDate,
                   int frozenDaysUsed, String vipBenefit, double price,
                   boolean cancelled, LocalDateTime cancelledAt, String cancelReason) {
        super(cardId, memberId, planId, startDate, endDate,
                null, null, frozenDaysUsed, vipBenefit, price,
                cancelled, cancelledAt, cancelReason);
    }

    /** Thẻ VIP chỉ cần còn trong thời hạn, không xét số buổi. */
    @Override
    public void checkValid(LocalDate checkDate)
            throws CardExpiredException, OutOfSessionException, CardCancelledException {
        checkCommonValidity(checkDate);
    }

    /**
     * Bảo lưu thẻ VIP, tối đa 30 ngày tính tổng.
     * Cách làm giống thẻ năm, chỉ khác hạn mức.
     */
    @Override
    public void freezeCard(int days) throws InvalidDataException {
        checkCommonFreezeRules(days);

        int daysLeft = MAX_FREEZE_DAYS - getFrozenDaysUsed();
        if (days > daysLeft) {
            throw new InvalidDataException(
                    "Thẻ VIP chỉ được bảo lưu tối đa " + MAX_FREEZE_DAYS
                            + " ngày. Thẻ này đã dùng " + getFrozenDaysUsed()
                            + " ngày, chỉ còn " + daysLeft + " ngày.");
        }

        applyFreeze(days);
    }

    @Override
    public String getStatus(LocalDate today) {
        String commonStatus = getCommonStatus(today);
        if (commonStatus != null) {
            return commonStatus;
        }
        return STATUS_ACTIVE;
    }

    @Override
    public String getCardType() {
        return TYPE_VIP;
    }

    @Override
    public String getCardTypeName() {
        return "Thẻ VIP";
    }
}
