package dao;

import exception.CardCancelledException;
import exception.CardExpiredException;
import exception.InvalidDataException;
import exception.OutOfSessionException;
import model.CheckInLog;
import model.MembershipCard;
import model.SessionCard;
import util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng tbl_checkin_log.
 * Toàn bộ SQL của chức năng check-in/check-out nằm ở đây.
 * Kết nối lấy từ DBConnection (Singleton) và KHÔNG đóng.
 */
public class CheckInDAO {

    // Câu SELECT dùng chung: JOIN sang thẻ vì bảng log chỉ lưu card_id
    private static final String SELECT_LOG =
            "SELECT l.log_id, l.card_id, l.checkin_time, l.checkout_time, l.note "
          + "FROM tbl_checkin_log l "
          + "JOIN tbl_membership_card c ON c.card_id = l.card_id ";

    /**
     * Hội viên có lượt check-in HÔM NAY mà chưa check-out không?
     * Kiểm tra theo member_id (không theo thẻ) nên phải JOIN sang tbl_membership_card.
     * Dùng khoảng [đầu hôm nay, đầu ngày mai) thay cho DATE(checkin_time)
     * để MySQL dùng được chỉ mục idx_log_checkin_time.
     */
    public boolean hasActiveCheckInToday(String memberId) {
        // Viết hẳn câu SQL ra thay vì sửa chuỗi SELECT_LOG bằng replace():
        // nếu sau này ai đó đổi danh sách cột của SELECT_LOG thì replace() sẽ không
        // khớp nữa, câu lệnh vẫn chạy nhưng rs.getInt(1) đọc nhầm sang log_id,
        // khiến mọi lượt check-in đều bị chặn mà không báo lỗi gì.
        String sql = "SELECT COUNT(*) "
                + "FROM tbl_checkin_log l "
                + "JOIN tbl_membership_card c ON c.card_id = l.card_id "
                + "WHERE c.member_id = ? AND l.checkout_time IS NULL "
                + "AND l.checkin_time >= ? AND l.checkin_time < ?";
        LocalDate today = LocalDate.now();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, memberId);
            ps.setTimestamp(2, Timestamp.valueOf(today.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(today.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    /**
     * TRANSACTION: ghi lượt vào + trừ một buổi (nếu là thẻ buổi).
     * Hoặc cả hai cùng thành công, hoặc rollback cả hai.
     */
    public void checkIn(MembershipCard card, String note)
            throws CardExpiredException, OutOfSessionException,
                   CardCancelledException, InvalidDataException {

        // 1. Kiểm tra thẻ trước khi mở transaction (ném 1 trong 3 ngoại lệ)
        card.checkValid(LocalDate.now());

        // 2. Mục 1.4.8: hội viên đang có lượt chưa check-out hôm nay thì chặn
        if (hasActiveCheckInToday(card.getMemberId())) {
            throw new InvalidDataException(
                    "Hội viên đang có lượt chưa check-out hôm nay, hãy check-out lượt trước.");
        }

        Connection conn = conn();
        boolean isSession = card instanceof SessionCard;
        Integer sessionsBefore = isSession ? card.getRemainingSessions() : null;

        try {
            conn.setAutoCommit(false);

            // 3. Ghi lượt vào
            String insertLog = "INSERT INTO tbl_checkin_log (card_id, checkin_time, note) VALUES (?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertLog)) {
                ps.setString(1, card.getCardId());
                ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
                ps.setString(3, (note == null || note.isBlank()) ? null : note.trim());
                ps.executeUpdate();
            }

            // 4. Thẻ buổi: để SessionCard tự trừ (nó tự kiểm tra còn buổi), rồi ghi xuống DB
            if (isSession) {
                ((SessionCard) card).useOneSession();
                String updateSessions =
                        "UPDATE tbl_membership_card SET remaining_sessions = ? WHERE card_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateSessions)) {
                    ps.setInt(1, card.getRemainingSessions());
                    ps.setString(2, card.getCardId());
                    ps.executeUpdate();
                }
            }

            conn.commit();

        } catch (OutOfSessionException e) {
            rollbackQuietly(conn);
            restoreSessions(card, sessionsBefore);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            restoreSessions(card, sessionsBefore);
            throw dbError(e);
        } finally {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException e) {
                System.err.println("Không bật lại auto-commit: " + e.getMessage());
            }
        }
    }

    /**
     * Ghi giờ ra. Dùng cho cả check-out thường lẫn sửa giờ ra thủ công (UC-14).
     * Giờ ra không được sớm hơn giờ vào và không ở tương lai (Bảng 1.7).
     */
    public void checkOut(int logId, LocalDateTime checkoutTime) throws InvalidDataException {
        if (checkoutTime == null) {
            throw new InvalidDataException("Giờ ra không được để trống.");
        }
        if (checkoutTime.isAfter(LocalDateTime.now())) {
            throw new InvalidDataException("Giờ ra không được ở tương lai.");
        }
        try {
            Connection conn = conn();
            LocalDateTime checkin;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT checkin_time FROM tbl_checkin_log WHERE log_id = ?")) {
                ps.setInt(1, logId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new InvalidDataException("Không tìm thấy lượt đến tập cần cập nhật.");
                    }
                    checkin = rs.getTimestamp("checkin_time").toLocalDateTime();
                }
            }
            if (checkoutTime.isBefore(checkin)) {
                throw new InvalidDataException("Giờ ra không được sớm hơn giờ vào.");
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE tbl_checkin_log SET checkout_time = ? WHERE log_id = ?")) {
                ps.setTimestamp(1, Timestamp.valueOf(checkoutTime));
                ps.setInt(2, logId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    /** Tất cả lượt đến tập trong ngày hôm nay, mới nhất lên đầu. */
    public List<CheckInLog> findTodayLogs() {
        return searchLogs(LocalDate.now(), null);
    }

    /**
     * Tìm lượt theo ngày và/hoặc theo hội viên (mã, tên hoặc số điện thoại).
     * date = null thì không lọc ngày; memberKeyword rỗng thì không lọc hội viên.
     */
    public List<CheckInLog> searchLogs(LocalDate date, String memberKeyword) {
        StringBuilder sql = new StringBuilder(SELECT_LOG)
                .append("JOIN tbl_member m ON m.member_id = c.member_id WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();

        if (date != null) {
            sql.append("AND l.checkin_time >= ? AND l.checkin_time < ? ");
            params.add(Timestamp.valueOf(date.atStartOfDay()));
            params.add(Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
        }
        if (memberKeyword != null && !memberKeyword.isBlank()) {
            sql.append("AND (m.member_id = ? OR m.full_name LIKE ? OR m.phone LIKE ?) ");
            String like = "%" + memberKeyword.trim() + "%";
            params.add(memberKeyword.trim());
            params.add(like);
            params.add(like);
        }
        sql.append("ORDER BY l.checkin_time DESC");

        List<CheckInLog> result = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapLog(rs));
                }
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
        return result;
    }

    /**
     * Số lượt đến tập của hội viên trong N ngày gần nhất (tính cả hôm nay).
     * Phục vụ gợi ý đổi gói khi gia hạn thẻ buổi (ngưỡng 11 lượt/30 ngày
     * được so sánh ở tầng controller, không phải ở đây).
     */
    public int countVisitsInLastDays(String memberId, int days) {
        String sql = "SELECT COUNT(*) FROM tbl_checkin_log l "
                + "JOIN tbl_membership_card c ON c.card_id = l.card_id "
                + "WHERE c.member_id = ? AND l.checkin_time >= ?";
        LocalDateTime from = LocalDate.now().minusDays(days - 1L).atStartOfDay();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, memberId);
            ps.setTimestamp(2, Timestamp.valueOf(from));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    /**
     * Số lượt đến tập của MỘT hội viên trong tháng đã chọn.
     * Dùng cho nhãn "số lượt đã tập trong tháng" ở khung tình trạng thẻ của màn hình
     * Check-in (mục 1.4.8, nhãn lblMonthVisits ở Bảng 3.13); CheckInController gọi hàm
     * này để điền trường monthVisits của CardStatus.
     *
     * Khác hai hàm đếm đã có: countVisitsInLastDays đếm 30 ngày gần nhất (phục vụ gợi ý
     * đổi gói ở mục 1.4.5), còn ReportDAO.countVisits đếm lượt của CẢ phòng tập.
     *
     * Dùng khoảng [ngày đầu tháng, ngày đầu tháng sau) thay cho MONTH()/YEAR()
     * để MySQL dùng được chỉ mục idx_log_checkin_time.
     */
    public int countVisitsInMonth(String memberId, int month, int year) {
        String sql = "SELECT COUNT(*) "
                + "FROM tbl_checkin_log l "
                + "JOIN tbl_membership_card c ON c.card_id = l.card_id "
                + "WHERE c.member_id = ? "
                + "AND l.checkin_time >= ? AND l.checkin_time < ?";
        LocalDate firstDay = LocalDate.of(year, month, 1);
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, memberId);
            ps.setTimestamp(2, Timestamp.valueOf(firstDay.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(firstDay.plusMonths(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    /**
     * Thẻ này đã từng có lượt check-in nào chưa?
     * Dùng cho trường hợp B của Bảng 1.4 ("thẻ chưa có lượt check-in nào" thì được hoàn
     * đầy đủ) và cho bước 8 của UC-26 ("Hệ thống xác định thẻ đã có lượt check-in hay chưa").
     * Xét theo MÃ THẺ, khác hasActiveCheckInToday xét theo mã hội viên.
     */
    public boolean hasAnyCheckIn(String cardId) {
        String sql = "SELECT COUNT(*) FROM tbl_checkin_log WHERE card_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, cardId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    // ------------------------------------------------------------------
    // Hàm hỗ trợ (private)
    // ------------------------------------------------------------------

    private CheckInLog mapLog(ResultSet rs) throws SQLException {
        // checkout_time có thể NULL (người đang tập) => phải kiểm tra trước khi đổi
        Timestamp out = rs.getTimestamp("checkout_time");
        LocalDateTime checkout = (out != null) ? out.toLocalDateTime() : null;
        return new CheckInLog(
                rs.getInt("log_id"),
                rs.getString("card_id"),
                rs.getTimestamp("checkin_time").toLocalDateTime(),
                checkout,
                rs.getString("note"));
    }

    private Connection conn() throws RuntimeException {
        try {
            return DBConnection.getInstance().getConnection();
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    private void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException e) {
            System.err.println("Rollback thất bại: " + e.getMessage());
        }
    }

    /** Rollback chỉ hoàn tác DB; đối tượng thẻ trong bộ nhớ phải tự trả lại số buổi. */
    private void restoreSessions(MembershipCard card, Integer before) {
        if (before != null) {
            card.setRemainingSessions(before);
        }
    }

    private RuntimeException dbError(SQLException e) {
        System.err.println("[CheckInDAO] " + e.getMessage());
        return new RuntimeException("Lỗi cơ sở dữ liệu: " + e.getMessage(), e);
    }
}
