package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.CardFactory;
import model.MembershipCard;
import util.DBConnection;

public class ReportDAO {

    /**
     * Tính doanh thu thuần của tháng = tổng PAYMENT trừ tổng REFUND theo paid_at.
     */
    public long getNetRevenue(int month, int year) {
        String sql = "SELECT "
                   + "COALESCE(SUM(CASE WHEN type = 'PAYMENT' THEN amount ELSE 0 END), 0) - "
                   + "COALESCE(SUM(CASE WHEN type = 'REFUND' THEN amount ELSE 0 END), 0) AS net_revenue "
                   + "FROM tbl_payment "
                   + "WHERE MONTH(paid_at) = ? AND YEAR(paid_at) = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, month);
                ps.setInt(2, year);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getLong("net_revenue");
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi tính doanh thu thuần: " + e.getMessage());
        }
        return 0L;
    }

    /**
     * Đếm số thẻ bán mới trong tháng (tính theo ngày thanh toán PAYMENT, bỏ qua thẻ is_cancelled = 1).
     */
    public int countNewCards(int month, int year) {
        String sql = "SELECT COUNT(DISTINCT c.card_id) "
                   + "FROM tbl_membership_card c "
                   + "JOIN tbl_payment p ON c.card_id = p.card_id "
                   + "WHERE p.type = 'PAYMENT' "
                   + "AND MONTH(p.paid_at) = ? AND YEAR(p.paid_at) = ? "
                   + "AND c.is_cancelled = 0";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, month);
                ps.setInt(2, year);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi đếm thẻ bán mới: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Thống kê số thẻ mới và doanh thu theo từng loại thẻ trong tháng (dùng cho ô tổng quan và xuất CSV).
     */
    public Map<String, Object[]> getCardStatsByType(int month, int year) {
        String sql = "SELECT c.card_type, COUNT(DISTINCT c.card_id) AS card_count, "
                   + "COALESCE(SUM(p.amount), 0) AS total_amount "
                   + "FROM tbl_membership_card c "
                   + "JOIN tbl_payment p ON c.card_id = p.card_id "
                   + "WHERE p.type = 'PAYMENT' "
                   + "AND MONTH(p.paid_at) = ? AND YEAR(p.paid_at) = ? "
                   + "AND c.is_cancelled = 0 "
                   + "GROUP BY c.card_type";
        Map<String, Object[]> map = new LinkedHashMap<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, month);
                ps.setInt(2, year);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String type = rs.getString("card_type");
                        int count = rs.getInt("card_count");
                        double amount = rs.getDouble("total_amount");
                        map.put(type, new Object[]{count, amount});
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi thống kê theo loại thẻ: " + e.getMessage());
        }
        return map;
    }

    /**
     * Đếm tổng số lượt check-in trong tháng.
     */
    public int countVisits(int month, int year) {
        String sql = "SELECT COUNT(*) FROM tbl_checkin_log "
                   + "WHERE MONTH(checkin_time) = ? AND YEAR(checkin_time) = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, month);
                ps.setInt(2, year);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi đếm lượt đến tập: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Tìm khung giờ đông nhất (khoảng 2 tiếng) trong tháng, ví dụ: "17:00-19:00".
     */
    public String getBusiestHourRange(int month, int year) {
        String sql = "SELECT HOUR(checkin_time) AS h, COUNT(*) AS cnt "
                   + "FROM tbl_checkin_log "
                   + "WHERE MONTH(checkin_time) = ? AND YEAR(checkin_time) = ? "
                   + "GROUP BY HOUR(checkin_time)";
        int[] hourCounts = new int[24];
        boolean hasData = false;
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, month);
                ps.setInt(2, year);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int hour = rs.getInt("h");
                        int cnt = rs.getInt("cnt");
                        if (hour >= 0 && hour < 24) {
                            hourCounts[hour] = cnt;
                            hasData = true;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi tính khung giờ cao điểm: " + e.getMessage());
        }

        if (!hasData) {
            return "";
        }

        int bestStartHour = 0;
        int maxWindowVisits = -1;
        for (int h = 0; h <= 22; h++) {
            int windowVisits = hourCounts[h] + hourCounts[h + 1];
            if (windowVisits > maxWindowVisits) {
                maxWindowVisits = windowVisits;
                bestStartHour = h;
            }
        }
        return String.format("%02d:00-%02d:00", bestStartHour, bestStartHour + 2);
    }

    /**
     * Lấy danh sách thẻ cảnh báo gia hạn:
     * - Thẻ chưa hủy (is_cancelled = 0)
     * - Hết hạn trong 7 ngày tới (từ today đến today + 7 ngày)
     * - HOẶC thẻ buổi (SESSION) còn hạn nhưng số buổi còn lại <= 2 buổi.
     * Gọi CardFactory.createFromDatabase(...) với đúng 14 cột của tbl_membership_card.
     */
    public List<MembershipCard> findRenewAlerts(LocalDate today) {
        String sql = "SELECT card_id, member_id, plan_id, card_type, start_date, end_date, "
                   + "bought_sessions, remaining_sessions, frozen_days_used, vip_benefit, "
                   + "price, is_cancelled, cancelled_at, cancel_reason "
                   + "FROM tbl_membership_card "
                   + "WHERE is_cancelled = 0 "
                   + "AND end_date >= ? "
                   + "AND (end_date <= ? OR (card_type = 'SESSION' AND remaining_sessions <= 2)) "
                   + "ORDER BY end_date ASC, remaining_sessions ASC";
        List<MembershipCard> list = new ArrayList<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(today));
                ps.setDate(2, Date.valueOf(today.plusDays(7)));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String cardId = rs.getString("card_id");
                        String memberId = rs.getString("member_id");
                        String planId = rs.getString("plan_id");
                        String cardType = rs.getString("card_type");
                        LocalDate startDate = rs.getDate("start_date").toLocalDate();
                        LocalDate endDate = rs.getDate("end_date").toLocalDate();

                        int boughtVal = rs.getInt("bought_sessions");
                        Integer boughtSessions = rs.wasNull() ? null : boughtVal;

                        int remVal = rs.getInt("remaining_sessions");
                        Integer remainingSessions = rs.wasNull() ? null : remVal;

                        int frozenDaysUsed = rs.getInt("frozen_days_used");
                        String vipBenefit = rs.getString("vip_benefit");
                        double price = rs.getDouble("price");
                        boolean cancelled = rs.getBoolean("is_cancelled");

                        Timestamp cancelledTs = rs.getTimestamp("cancelled_at");
                        LocalDateTime cancelledAt = (cancelledTs != null) ? cancelledTs.toLocalDateTime() : null;
                        String cancelReason = rs.getString("cancel_reason");

                        MembershipCard card = CardFactory.createFromDatabase(
                                cardId, memberId, planId, cardType,
                                startDate, endDate, boughtSessions, remainingSessions,
                                frozenDaysUsed, vipBenefit, price,
                                cancelled, cancelledAt, cancelReason
                        );
                        list.add(card);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi tải cảnh báo gia hạn: " + e.getMessage());
        }
        return list;
    }

    /**
     * Top 5 hội viên đi tập chăm chỉ nhất trong tháng theo số lượt check-in.
     * Mỗi phần tử Object[] gồm: {member_id, full_name, phone, visit_count}
     */
    public List<Object[]> findTop5Members(int month, int year) {
        String sql = "SELECT m.member_id, m.full_name, m.phone, COUNT(l.log_id) AS visit_count "
                   + "FROM tbl_checkin_log l "
                   + "JOIN tbl_membership_card c ON l.card_id = c.card_id "
                   + "JOIN tbl_member m ON c.member_id = m.member_id "
                   + "WHERE MONTH(l.checkin_time) = ? AND YEAR(l.checkin_time) = ? "
                   + "GROUP BY m.member_id, m.full_name, m.phone "
                   + "ORDER BY visit_count DESC, m.member_id ASC "
                   + "LIMIT 5";
        List<Object[]> list = new ArrayList<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, month);
                ps.setInt(2, year);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new Object[]{
                            rs.getString("member_id"),
                            rs.getString("full_name"),
                            rs.getString("phone"),
                            rs.getInt("visit_count")
                        });
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi tải top 5 hội viên: " + e.getMessage());
        }
        return list;
    }

    /**
     * Lấy họ tên và số điện thoại hội viên theo memberId, để hiện trên bảng cảnh báo
     * gia hạn (mục 1.5.6 yêu cầu có số điện thoại để lễ tân gọi nhắc).
     *
     * @return mảng hai phần tử {họ tên, số điện thoại}; hội viên không tồn tại thì trả về hai chuỗi rỗng
     */
    public String[] getMemberNameAndPhone(String memberId) {
        String sql = "SELECT full_name, phone FROM tbl_member WHERE member_id = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, memberId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return new String[]{rs.getString("full_name"), rs.getString("phone")};
                    }
                }
            }
        } catch (SQLException e) {
            // Không được nuốt lỗi: nuốt thì bảng cảnh báo hiện tên rỗng mà không ai
            // biết là do lỗi cơ sở dữ liệu. Ném ra theo đúng quy ước mục 4.3.
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi lấy thông tin hội viên: " + e.getMessage());
        }
        return new String[]{"", ""};
    }

    /**
     * Lấy danh sách giao dịch thanh toán và hoàn tiền trong tháng (dùng để xuất báo cáo CSV).
     */
    public List<Object[]> findMonthlyPaymentsForCsv(int month, int year) {
        String sql = "SELECT p.receipt_code, p.type, p.card_id, m.full_name, p.amount, p.method, p.paid_at "
                   + "FROM tbl_payment p "
                   + "JOIN tbl_membership_card c ON p.card_id = c.card_id "
                   + "JOIN tbl_member m ON c.member_id = m.member_id "
                   + "WHERE MONTH(p.paid_at) = ? AND YEAR(p.paid_at) = ? "
                   + "ORDER BY p.paid_at ASC";
        List<Object[]> list = new ArrayList<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, month);
                ps.setInt(2, year);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Timestamp ts = rs.getTimestamp("paid_at");
                        list.add(new Object[]{
                            rs.getString("receipt_code"),
                            rs.getString("type"),
                            rs.getString("card_id"),
                            rs.getString("full_name"),
                            rs.getDouble("amount"),
                            rs.getString("method"),
                            ts != null ? ts.toLocalDateTime() : null
                        });
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi xuất danh sách giao dịch: " + e.getMessage());
        }
        return list;
    }

    /**
     * Lấy danh sách lượt đến tập trong tháng (dùng để xuất báo cáo CSV).
     */
    public List<Object[]> findMonthlyVisitsForCsv(int month, int year) {
        String sql = "SELECT l.log_id, l.card_id, m.full_name, l.checkin_time, l.checkout_time, l.note "
                   + "FROM tbl_checkin_log l "
                   + "JOIN tbl_membership_card c ON l.card_id = c.card_id "
                   + "JOIN tbl_member m ON c.member_id = m.member_id "
                   + "WHERE MONTH(l.checkin_time) = ? AND YEAR(l.checkin_time) = ? "
                   + "ORDER BY l.checkin_time ASC";
        List<Object[]> list = new ArrayList<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, month);
                ps.setInt(2, year);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Timestamp inTs = rs.getTimestamp("checkin_time");
                        Timestamp outTs = rs.getTimestamp("checkout_time");
                        list.add(new Object[]{
                            rs.getInt("log_id"),
                            rs.getString("card_id"),
                            rs.getString("full_name"),
                            inTs != null ? inTs.toLocalDateTime() : null,
                            outTs != null ? outTs.toLocalDateTime() : null,
                            rs.getString("note")
                        });
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi xuất danh sách lượt đến tập: " + e.getMessage());
        }
        return list;
    }
}
