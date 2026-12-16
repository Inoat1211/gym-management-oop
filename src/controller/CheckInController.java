package controller;

import dao.CardDAO;
import dao.CheckInDAO;
import dao.MemberDAO;
import exception.CardCancelledException;
import exception.CardExpiredException;
import exception.InvalidDataException;
import exception.OutOfSessionException;
import model.CardStatus;
import model.CheckInLog;
import model.Member;
import model.MembershipCard;
import util.DialogUtil;
import util.SessionContext;
import util.Validator;

import java.awt.Component;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Bộ điều khiển cho màn hình Check-in/Check-out (UC-12, UC-13, UC-14, UC-15).
 *
 * Việc của lớp này:
 *   1. Kiểm tra vai trò (Hội viên không được thao tác).
 *   2. Kiểm tra dữ liệu nhập.
 *   3. Gọi DAO / model.
 *   4. BẮT ngoại lệ nghiệp vụ và đổi thành thông báo tiếng Việt qua DialogUtil.
 *
 * Lớp này KHÔNG chứa SQL (SQL nằm hết ở package dao).
 * Mỗi hàm thao tác trả về true/false: true là thành công để panel gọi refreshData().
 */
public class CheckInController {

    private final CheckInDAO checkInDAO = new CheckInDAO();
    private final CardDAO cardDAO = new CardDAO();
    private final MemberDAO memberDAO = new MemberDAO();

    // ------------------------------------------------------------------
    // Tìm thẻ (bước 2-3 của UC-12)
    // ------------------------------------------------------------------

    /**
     * Tìm các thẻ của hội viên từ MÃ THẺ (THE001) hoặc SỐ ĐIỆN THOẠI.
     * Dù nhập kiểu nào cũng trả về TẤT CẢ thẻ của hội viên đó, để lễ tân
     * chọn đúng thẻ hội viên đang dùng (luồng A3.1 của UC-12).
     * Không tìm thấy thì báo lỗi và trả về danh sách rỗng.
     */
    public List<MembershipCard> findCards(Component parent, String keyword) {
        try {
            requireStaff();
            Validator.requireNonEmpty(keyword, "Mã thẻ hoặc số điện thoại");
            String key = keyword.trim();

            String memberId;
            if (key.toUpperCase().startsWith("THE")) {
                MembershipCard card = cardDAO.findById(key.toUpperCase());
                if (card == null) {
                    DialogUtil.showError(parent, "Không tìm thấy thẻ " + key.toUpperCase() + ".");
                    return new ArrayList<>();
                }
                memberId = card.getMemberId();
            } else {
                Validator.validatePhone(key);
                List<Member> members = memberDAO.search(key);
                if (members.isEmpty()) {
                    DialogUtil.showError(parent, "Không tìm thấy hội viên có số điện thoại " + key + ".");
                    return new ArrayList<>();
                }
                // Số điện thoại là duy nhất nên đủ 10 số chỉ ra tối đa một hội viên
                memberId = members.get(0).getMemberId();
            }

            List<MembershipCard> cards = cardDAO.findByMemberId(memberId);
            if (cards.isEmpty()) {
                DialogUtil.showError(parent, "Hội viên này chưa có thẻ nào.");
            }
            return cards;

        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
        }
        return new ArrayList<>();
    }

    // ------------------------------------------------------------------
    // Tình trạng thẻ (UC-30), dựng đủ 5 thông tin của mục 1.4.8
    // ------------------------------------------------------------------

    /**
     * Dựng CardStatus cho thẻ vừa chọn: trạng thái, ngày hết hạn, số ngày còn lại,
     * số buổi còn lại (chỉ thẻ buổi) và số lượt đã tập trong THÁNG này.
     *
     * Số lượt trong tháng lấy từ CheckInDAO.countVisitsInMonth theo đúng Quy ước 4.3.
     * KHÔNG dùng countVisitsInLastDays cho việc này: hàm đó đếm 30 ngày gần nhất,
     * dành riêng cho gợi ý đổi gói khi gia hạn thẻ buổi ở mục 1.4.5.
     */
    public CardStatus buildCardStatus(MembershipCard card) {
        LocalDate today = LocalDate.now();
        Integer sessions = MembershipCard.TYPE_SESSION.equals(card.getCardType())
                ? card.getRemainingSessions() : null;
        int monthVisits = checkInDAO.countVisitsInMonth(
                card.getMemberId(), today.getMonthValue(), today.getYear());
        return new CardStatus(
                card.getStatus(today),
                card.getEndDate(),
                card.getRemainingDays(today),
                sessions,
                monthVisits);
    }

    // ------------------------------------------------------------------
    // Check-in (UC-12)
    // ------------------------------------------------------------------

    /**
     * Check-in cho thẻ đã chọn. Trả về true nếu ghi được lượt vào.
     * Mỗi ngoại lệ của checkValid() được bắt riêng để báo đúng lý do.
     */
    public boolean checkIn(Component parent, MembershipCard card, String note) {
        try {
            requireStaff();
            if (card == null) {
                throw new InvalidDataException("Hãy chọn một thẻ trước khi check-in.");
            }
            Validator.validateNote(note);

            checkInDAO.checkIn(card, note);

            String msg = "Check-in thành công cho thẻ " + card.getCardId() + ".";
            if (MembershipCard.TYPE_SESSION.equals(card.getCardType())) {
                msg += " Số buổi còn lại: " + card.getRemainingSessions() + ".";
            }
            DialogUtil.showInfo(parent, msg);
            return true;

        } catch (CardCancelledException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (CardExpiredException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (OutOfSessionException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            // Lỗi kỹ thuật của CSDL: DAO đã ghi log, người dùng chỉ thấy thông báo chung
            DialogUtil.showError(parent, "Không thể ghi dữ liệu, vui lòng thử lại.");
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Check-out (UC-13)
    // ------------------------------------------------------------------

    /**
     * Check-out cho hội viên. Tìm lượt đang mở HÔM NAY theo HỘI VIÊN (không theo thẻ),
     * vì lễ tân có thể đang chọn thẻ khác thẻ lúc vào.
     * Không có lượt mở hôm nay thì ném lỗi; nếu còn lượt chưa đóng của ngày trước
     * thì gợi ý dùng chức năng sửa giờ ra (E5.1).
     */
    public boolean checkOut(Component parent, String memberId) {
        try {
            requireStaff();
            if (memberId == null || memberId.isBlank()) {
                throw new InvalidDataException("Hãy tìm và chọn hội viên trước khi check-out.");
            }

            LocalDate today = LocalDate.now();
            CheckInLog openToday = null;
            boolean hasOldOpen = false;
            for (CheckInLog log : checkInDAO.searchLogs(null, memberId)) {
                if (log.isCheckedOut() || !isOfMember(log, memberId)) {
                    continue;
                }
                if (log.getCheckinTime().toLocalDate().equals(today)) {
                    openToday = log;
                    break; // danh sách mới nhất lên đầu nên lượt đầu tiên là lượt cần tìm
                }
                hasOldOpen = true;
            }

            if (openToday == null) {
                String msg = "Hội viên không có lượt đang mở hôm nay.";
                if (hasOldOpen) {
                    msg += " Còn lượt chưa check-out của ngày trước, hãy dùng nút Sửa giờ ra.";
                }
                throw new InvalidDataException(msg);
            }

            LocalDateTime now = LocalDateTime.now();
            checkInDAO.checkOut(openToday.getLogId(), now);
            DialogUtil.showInfo(parent, "Check-out thành công. Giờ vào "
                    + openToday.getCheckinTime().toLocalTime().withNano(0)
                    + ", giờ ra " + now.toLocalTime().withNano(0) + ".");
            return true;

        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, "Không thể ghi dữ liệu, vui lòng thử lại.");
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Sửa giờ ra thủ công (UC-14)
    // ------------------------------------------------------------------

    /** Sửa giờ ra của một lượt (thường là lượt lễ tân quên check-out). */
    public boolean updateCheckoutTime(Component parent, int logId, String timeText) {
        try {
            requireStaff();
            LocalDateTime time = Validator.validateDateTime(timeText, "Giờ ra");
            checkInDAO.checkOut(logId, time);
            DialogUtil.showInfo(parent, "Đã cập nhật giờ ra.");
            return true;
        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, "Không thể ghi dữ liệu, vui lòng thử lại.");
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Xem lượt đến tập (UC-15)
    // ------------------------------------------------------------------

    public List<CheckInLog> findTodayLogs() {
        return checkInDAO.findTodayLogs();
    }

    public List<CheckInLog> searchLogs(LocalDate date, String memberKeyword) {
        return checkInDAO.searchLogs(date, memberKeyword);
    }

    /**
     * Nhãn "HV001 - Tên" cho cột Hội viên của bảng lượt tập.
     * CheckInLog chỉ lưu cardId, nên đi vòng: thẻ -> hội viên.
     */
    public String getMemberLabel(String cardId) {
        MembershipCard card = cardDAO.findById(cardId);
        if (card == null) {
            return "";
        }
        Member member = memberDAO.findById(card.getMemberId());
        return (member == null)
                ? card.getMemberId()
                : member.getMemberId() + " - " + member.getFullName();
    }

    // ------------------------------------------------------------------
    // Hàm hỗ trợ
    // ------------------------------------------------------------------

    /** Hội viên không được check-in/out; kiểm tra lại ở controller dù nút đã bị khóa (mục 1.4.9). */
    private void requireStaff() throws InvalidDataException {
        if (SessionContext.isMember()) {
            throw new InvalidDataException("Bạn không có quyền thực hiện thao tác này.");
        }
    }

    /** searchLogs khớp cả tên/số điện thoại theo LIKE, nên lọc lại cho chắc đúng hội viên. */
    private boolean isOfMember(CheckInLog log, String memberId) {
        MembershipCard card = cardDAO.findById(log.getCardId());
        return card != null && memberId.equals(card.getMemberId());
    }
}
