package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import exception.CardCancelledException;
import exception.CardExpiredException;
import exception.InvalidDataException;
import exception.OutOfSessionException;

/**
 * Thẻ buổi (mã loại SESSION), ví dụ gói "Thẻ 1 ngày" và "Thẻ 10 buổi".
 *
 * Khác ba loại kia ở hai điểm, theo Bảng 1.1 của Chương 1:
 *   - Ngoài hạn ngày, thẻ còn phải CÒN BUỔI mới được vào tập.
 *   - KHÔNG được bảo lưu.
 */
public class SessionCard extends MembershipCard {

    public SessionCard() {
        super();
    }

    public SessionCard(String cardId, String memberId, String planId,
                       LocalDate startDate, LocalDate endDate,
                       Integer boughtSessions, Integer remainingSessions,
                       int frozenDaysUsed, double price,
                       boolean cancelled, LocalDateTime cancelledAt, String cancelReason) {
        super(cardId, memberId, planId, startDate, endDate,
                boughtSessions, remainingSessions, frozenDaysUsed, null, price,
                cancelled, cancelledAt, cancelReason);
    }

    /**
     * Thẻ buổi hợp lệ khi còn trong thời hạn VÀ còn buổi.
     * Thứ tự kiểm tra theo Bảng 1.3: đã hủy, chưa hiệu lực, hết hạn, rồi hết buổi.
     */
    @Override
    public void checkValid(LocalDate checkDate)
            throws CardExpiredException, OutOfSessionException, CardCancelledException {
        // Ba kiểm tra đầu giống mọi loại thẻ, để lớp cha làm.
        checkCommonValidity(checkDate);

        // Kiểm tra thứ tư, chỉ thẻ buổi mới có.
        if (getRemainingSessions() == null || getRemainingSessions() <= 0) {
            throw new OutOfSessionException(
                    "Thẻ " + getCardId() + " đã hết buổi tập.");
        }
    }

    /**
     * Trừ đúng một buổi khi hội viên check-in thành công.
     *
     * Việc trừ buổi được gói trong hàm này thay vì để nơi khác tự gán số buổi,
     * nhờ vậy phép kiểm tra "còn buổi hay không" không bao giờ bị bỏ sót.
     * CheckInDAO gọi hàm này bên trong giao dịch ghi lượt tập.
     */
    public void useOneSession() throws OutOfSessionException {
        if (getRemainingSessions() == null || getRemainingSessions() <= 0) {
            throw new OutOfSessionException(
                    "Thẻ " + getCardId() + " đã hết buổi tập.");
        }
        setRemainingSessions(getRemainingSessions() - 1);
    }

    /** Thẻ buổi không được bảo lưu, theo Bảng 1.1. */
    @Override
    public void freezeCard(int days) throws InvalidDataException {
        throw new InvalidDataException(
                "Thẻ buổi không được bảo lưu. Chỉ thẻ năm và thẻ VIP mới được bảo lưu.");
    }

    @Override
    public String getStatus(LocalDate today) {
        String commonStatus = getCommonStatus(today);
        if (commonStatus != null) {
            return commonStatus;
        }
        // Còn trong thời hạn nhưng hết buổi thì là trạng thái thứ tư.
        if (getRemainingSessions() == null || getRemainingSessions() <= 0) {
            return STATUS_OUT_OF_SESSION;
        }
        return STATUS_ACTIVE;
    }

    @Override
    public String getCardType() {
        return TYPE_SESSION;
    }

    @Override
    public String getCardTypeName() {
        return "Thẻ buổi";
    }
}
