package model;

import java.time.LocalDate;

/**
 * Kết quả kiểm tra tình trạng của một thẻ, gói lại để giao diện hiển thị.
 *
 * Lớp này KHÔNG tương ứng bảng nào trong cơ sở dữ liệu (Bảng 3.11). Nó chỉ là
 * cái hộp đựng năm thông tin mà màn hình Check-in phải hiện ngay khi lễ tân
 * chọn một thẻ, theo mục 1.4.8 của Chương 1: trạng thái, ngày hết hạn, số ngày
 * còn lại, số buổi còn lại và số lượt đã tập trong tháng.
 *
 * Có lớp này thì CheckInController gom đủ năm thứ một lần rồi đưa sang panel,
 * thay vì panel phải đi hỏi từng chỗ.
 */
public class CardStatus {

    // ===== Thuộc tính, đúng năm trường theo Bảng 3.3 =====
    private String status;             // một trong năm trạng thái của Bảng 1.3
    private LocalDate endDate;         // ngày hết hạn của thẻ
    private long remainingDays;        // số ngày còn lại, lấy từ card.getRemainingDays(today)
    private Integer remainingSessions; // số buổi còn lại; null với thẻ không giới hạn buổi
    private int monthVisits;           // số lượt đã tập trong tháng, do CheckInDAO đếm

    // ===== Hàm dựng =====

    public CardStatus() {
    }

    public CardStatus(String status, LocalDate endDate, long remainingDays,
                      Integer remainingSessions, int monthVisits) {
        this.status = status;
        this.endDate = endDate;
        this.remainingDays = remainingDays;
        this.remainingSessions = remainingSessions;
        this.monthVisits = monthVisits;
    }

    // ===== Hàm tiện lợi =====

    /**
     * Thẻ có đang ở trạng thái cho phép vào tập hay không.
     * Màn hình dùng hàm này để tô khung màu xanh hay màu đỏ.
     */
    public boolean isActive() {
        return MembershipCard.STATUS_ACTIVE.equals(status);
    }

    // ===== Getter và Setter =====

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public long getRemainingDays() {
        return remainingDays;
    }

    public void setRemainingDays(long remainingDays) {
        this.remainingDays = remainingDays;
    }

    public Integer getRemainingSessions() {
        return remainingSessions;
    }

    public void setRemainingSessions(Integer remainingSessions) {
        this.remainingSessions = remainingSessions;
    }

    public int getMonthVisits() {
        return monthVisits;
    }

    public void setMonthVisits(int monthVisits) {
        this.monthVisits = monthVisits;
    }

    @Override
    public String toString() {
        return status + " - hết hạn " + endDate;
    }
}
