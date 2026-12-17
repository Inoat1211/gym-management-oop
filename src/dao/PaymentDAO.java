package dao;

import model.Payment;
import util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng tbl_payment (giao dịch thu tiền và hoàn tiền).
 *
 * QUY TẮC BẤT BIẾN: lớp này KHÔNG có hàm sửa hay xóa giao dịch.
 * Giao dịch đã ghi là dấu vết doanh thu; sai thì hủy thẻ, hoàn tiền rồi bán lại.
 *
 * Khác mọi DAO khác: insert() nhận Connection từ bên ngoài, vì nó chạy BÊN TRONG
 * transaction của CardDAO (đăng ký / gia hạn / hủy thẻ). Các hàm còn lại tự lấy
 * kết nối từ DBConnection và không đóng nó.
 */
public class PaymentDAO {

    private static final String SELECT_PAYMENT =
            "SELECT p.id, p.receipt_code, p.card_id, p.type, p.amount, p.method, "
          + "p.paid_at, p.origin_id, p.note FROM tbl_payment p ";

    /**
     * Sinh số biên lai kế tiếp: HD001, HD002... cho PAYMENT; HT001... cho REFUND.
     * Tách phần số, lấy MAX rồi cộng 1 (không so sánh chuỗi để khỏi sai khi qua 999).
     * Hai dãy HD và HT sinh độc lập nhau vì lọc theo cột type.
     */
    public String generateNextReceiptCode(String type) {
        String prefix = Payment.TYPE_REFUND.equals(type) ? "HT" : "HD";
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(receipt_code, 3) AS UNSIGNED)), 0) "
                   + "FROM tbl_payment WHERE type = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, Payment.TYPE_REFUND.equals(type)
                        ? Payment.TYPE_REFUND : Payment.TYPE_PAYMENT);
                try (ResultSet rs = ps.executeQuery()) {
                    int next = rs.next() ? rs.getInt(1) + 1 : 1;
                    return String.format(prefix + "%03d", next);
                }
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    /**
     * Ghi một giao dịch bằng kết nối đang mở do CardDAO truyền vào.
     * Không commit, không rollback, không đóng kết nối: CardDAO lo việc đó.
     * Vì vậy SQLException KHÔNG được nuốt: ném RuntimeException để CardDAO
     * bắt được và rollback cả thẻ lẫn giao dịch.
     *
     * Sau khi ghi, id tự tăng được gán ngược vào payment. Phiếu hoàn tiền cần id
     * của hóa đơn gốc làm origin_id (ràng buộc chk_payment_origin).
     */
    public void insert(Connection conn, Payment payment) {
        String sql = "INSERT INTO tbl_payment "
                   + "(receipt_code, card_id, type, amount, method, paid_at, origin_id, note) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, payment.getReceiptCode());
            ps.setString(2, payment.getCardId());
            ps.setString(3, payment.getType());
            ps.setDouble(4, payment.getAmount());
            ps.setString(5, payment.getMethod());
            ps.setTimestamp(6, Timestamp.valueOf(
                    payment.getPaidAt() != null ? payment.getPaidAt() : LocalDateTime.now()));
            // PAYMENT: origin_id phải NULL; REFUND: bắt buộc có
            if (payment.getOriginId() == null) {
                ps.setNull(7, Types.INTEGER);
            } else {
                ps.setInt(7, payment.getOriginId());
            }
            ps.setString(8, (payment.getNote() == null || payment.getNote().isBlank())
                    ? null : payment.getNote().trim());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    payment.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public Payment findByReceiptCode(String receiptCode) {
        String sql = SELECT_PAYMENT + "WHERE p.receipt_code = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, receiptCode);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? mapPayment(rs) : null;
                }
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    /** Các giao dịch của một thẻ: một thu, và một hoàn nếu thẻ bị hủy có hoàn tiền. */
    public List<Payment> findByCardId(String cardId) {
        String sql = SELECT_PAYMENT + "WHERE p.card_id = ? ORDER BY p.paid_at";
        List<Payment> result = new ArrayList<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cardId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        result.add(mapPayment(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
        return result;
    }

    /**
     * Tìm giao dịch theo khoảng ngày, loại giao dịch và hội viên.
     * Tham số null hoặc rỗng nghĩa là không lọc theo điều kiện đó.
     * type: "PAYMENT", "REFUND"; "ALL"/null/rỗng là tất cả.
     * Việc ép vai trò Lễ tân chỉ xem hôm nay là của controller/panel, không phải DAO.
     */
    public List<Payment> search(LocalDate from, LocalDate to, String type, String memberKeyword) {
        StringBuilder sql = new StringBuilder(SELECT_PAYMENT)
                .append("JOIN tbl_membership_card c ON c.card_id = p.card_id ")
                .append("JOIN tbl_member m ON m.member_id = c.member_id WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();

        if (from != null) {
            sql.append("AND p.paid_at >= ? ");
            params.add(Timestamp.valueOf(from.atStartOfDay()));
        }
        if (to != null) {
            sql.append("AND p.paid_at < ? ");
            params.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
        }
        if (Payment.TYPE_PAYMENT.equals(type) || Payment.TYPE_REFUND.equals(type)) {
            sql.append("AND p.type = ? ");
            params.add(type);
        }
        if (memberKeyword != null && !memberKeyword.isBlank()) {
            sql.append("AND (m.member_id = ? OR m.full_name LIKE ? OR m.phone LIKE ?) ");
            String like = "%" + memberKeyword.trim() + "%";
            params.add(memberKeyword.trim());
            params.add(like);
            params.add(like);
        }
        sql.append("ORDER BY p.paid_at DESC");

        List<Payment> result = new ArrayList<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        result.add(mapPayment(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
        return result;
    }

    /** Tổng tiền thu (PAYMENT) hoặc hoàn (REFUND) của một tháng, theo ngày giao dịch. */
    public long sumAmount(int month, int year, String type) {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM tbl_payment "
                   + "WHERE type = ? AND paid_at >= ? AND paid_at < ?";
        LocalDate first = LocalDate.of(year, month, 1);
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, type);
                ps.setTimestamp(2, Timestamp.valueOf(first.atStartOfDay()));
                ps.setTimestamp(3, Timestamp.valueOf(first.plusMonths(1).atStartOfDay()));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getLong(1) : 0L;
                }
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    // ------------------------------------------------------------------

    private Payment mapPayment(ResultSet rs) throws SQLException {
        // origin_id có thể NULL: getInt trả 0 nên phải hỏi wasNull()
        int origin = rs.getInt("origin_id");
        Integer originId = rs.wasNull() ? null : origin;
        return new Payment(
                rs.getInt("id"),
                rs.getString("receipt_code"),
                rs.getString("card_id"),
                rs.getString("type"),
                rs.getDouble("amount"),
                rs.getString("method"),
                rs.getTimestamp("paid_at").toLocalDateTime(),
                originId,
                rs.getString("note"));
    }

    private RuntimeException dbError(SQLException e) {
        System.err.println("[PaymentDAO] " + e.getMessage());
        return new RuntimeException("Lỗi cơ sở dữ liệu: " + e.getMessage(), e);
    }
}
