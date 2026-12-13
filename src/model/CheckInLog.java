package model;

import java.time.LocalDateTime;

/**
 * Lớp thực thể Lượt đến tập, tương ứng một dòng của bảng tbl_checkin_log.
 *
 * Mỗi lần hội viên vào phòng tập sinh ra một dòng với giờ vào. Giờ ra ban đầu
 * để trống, chỉ được điền khi hội viên check-out. Vì vậy checkoutTime CÓ THỂ
 * NULL, và mọi chỗ dùng nó đều phải kiểm tra null trước.
 */
public class CheckInLog {

    // ===== Thuộc tính =====
    private int logId;                    // khóa chính, cơ sở dữ liệu tự tăng
    private String cardId;                // thẻ đã dùng để vào
    private LocalDateTime checkinTime;    // giờ vào, luôn có
    private LocalDateTime checkoutTime;   // giờ ra, null nghĩa là đang ở trong phòng tập
    private String note;                  // ghi chú, có thể null

    // ===== Hàm dựng =====

    public CheckInLog() {
    }

    /**
     * Hàm dựng dùng khi ghi một lượt vào mới.
     * Chưa có logId vì cơ sở dữ liệu tự sinh, và chưa có giờ ra.
     */
    public CheckInLog(String cardId, String note) {
        this.cardId = cardId;
        this.checkinTime = LocalDateTime.now();
        this.checkoutTime = null;
        this.note = note;
    }

    /** Hàm dựng đầy đủ, dùng khi CheckInDAO đọc một dòng từ cơ sở dữ liệu lên. */
    public CheckInLog(int logId, String cardId, LocalDateTime checkinTime,
                      LocalDateTime checkoutTime, String note) {
        this.logId = logId;
        this.cardId = cardId;
        this.checkinTime = checkinTime;
        this.checkoutTime = checkoutTime;
        this.note = note;
    }

    // ===== Hàm tiện lợi =====

    /** Lượt này đã check-out chưa. False nghĩa là hội viên vẫn đang trong phòng tập. */
    public boolean isCheckedOut() {
        return checkoutTime != null;
    }

    /** Chữ hiển thị ở cột trạng thái của bảng lượt tập. */
    public String getStatusText() {
        if (isCheckedOut()) {
            return "Đã ra";
        } else {
            return "Đang tập";
        }
    }

    // ===== Getter và Setter =====

    public int getLogId() {
        return logId;
    }

    public void setLogId(int logId) {
        this.logId = logId;
    }

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
    }

    public LocalDateTime getCheckinTime() {
        return checkinTime;
    }

    public void setCheckinTime(LocalDateTime checkinTime) {
        this.checkinTime = checkinTime;
    }

    public LocalDateTime getCheckoutTime() {
        return checkoutTime;
    }

    public void setCheckoutTime(LocalDateTime checkoutTime) {
        this.checkoutTime = checkoutTime;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    @Override
    public String toString() {
        return "Lượt " + logId + " - thẻ " + cardId + " - " + getStatusText();
    }
}
