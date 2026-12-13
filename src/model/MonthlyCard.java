package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import exception.CardCancelledException;
import exception.CardExpiredException;
import exception.InvalidDataException;
import exception.OutOfSessionException;

/**
 * Thẻ tháng (mã loại MONTHLY), ví dụ gói "Thẻ 1 tháng" và "Thẻ 3 tháng".
 *
 * Theo Bảng 1.1 của Chương 1: tập không giới hạn số buổi trong thời hạn,
 * chỉ cần còn hạn là vào được, và KHÔNG được bảo lưu.
 */
public class MonthlyCard extends MembershipCard {

    public MonthlyCard() {
        super();
    }

    public MonthlyCard(String cardId, String memberId, String planId,
                       LocalDate startDate, LocalDate endDate,
                       int frozenDaysUsed, double price,
                       boolean cancelled, LocalDateTime cancelledAt, String cancelReason) {
        // Thẻ tháng không có số buổi nên hai tham số buổi để null.
        super(cardId, memberId, planId, startDate, endDate,
                null, null, frozenDaysUsed, null, price,
                cancelled, cancelledAt, cancelReason);
    }

    /** Thẻ tháng chỉ cần còn trong thời hạn, không xét số buổi. */
    @Override
    public void checkValid(LocalDate checkDate)
            throws CardExpiredException, OutOfSessionException, CardCancelledException {
        checkCommonValidity(checkDate);
    }

    /** Thẻ tháng không được bảo lưu, theo Bảng 1.1. */
    @Override
    public void freezeCard(int days) throws InvalidDataException {
        throw new InvalidDataException(
                "Thẻ tháng không được bảo lưu. Chỉ thẻ năm và thẻ VIP mới được bảo lưu.");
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
        return TYPE_MONTHLY;
    }

    @Override
    public String getCardTypeName() {
        return "Thẻ tháng";
    }
}
