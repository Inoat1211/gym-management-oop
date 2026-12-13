package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import exception.CardCancelledException;
import exception.CardExpiredException;
import exception.InvalidDataException;
import exception.OutOfSessionException;

/**
 * Thẻ năm (mã loại YEARLY), ví dụ gói "Thẻ năm".
 *
 * Theo Bảng 1.1 của Chương 1: tập không giới hạn số buổi trong thời hạn,
 * và ĐƯỢC BẢO LƯU tối đa 15 ngày tính tổng trong suốt thời hạn của thẻ.
 */
public class YearlyCard extends MembershipCard {

    /** Hạn mức bảo lưu của thẻ năm, theo Bảng 1.1 và mục 1.4.6. */
    public static final int MAX_FREEZE_DAYS = 15;

    public YearlyCard() {
        super();
    }

    public YearlyCard(String cardId, String memberId, String planId,
                      LocalDate startDate, LocalDate endDate,
                      int frozenDaysUsed, double price,
                      boolean cancelled, LocalDateTime cancelledAt, String cancelReason) {
        super(cardId, memberId, planId, startDate, endDate,
                null, null, frozenDaysUsed, null, price,
                cancelled, cancelledAt, cancelReason);
    }

    /** Thẻ năm chỉ cần còn trong thời hạn, không xét số buổi. */
    @Override
    public void checkValid(LocalDate checkDate)
            throws CardExpiredException, OutOfSessionException, CardCancelledException {
        checkCommonValidity(checkDate);
    }

    /**
     * Bảo lưu thẻ năm, tối đa 15 ngày tính tổng.
     * Khi hợp lệ thì cộng số ngày vào ngày hết hạn và cộng dồn vào số ngày đã dùng.
     */
    @Override
    public void freezeCard(int days) throws InvalidDataException {
        // Ba kiểm tra chung: chưa hủy, còn hạn, tối thiểu 1 ngày.
        checkCommonFreezeRules(days);

        int daysLeft = MAX_FREEZE_DAYS - getFrozenDaysUsed();
        if (days > daysLeft) {
            throw new InvalidDataException(
                    "Thẻ năm chỉ được bảo lưu tối đa " + MAX_FREEZE_DAYS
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
        return TYPE_YEARLY;
    }

    @Override
    public String getCardTypeName() {
        return "Thẻ năm";
    }
}
