package dao;

import exception.InvalidDataException;
import model.CardFactory;
import model.MembershipCard;
import model.Payment;
import model.RefundResult;
import util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO cho bảng tbl_membership_card. Toàn bộ SQL về thẻ hội viên nằm ở đây.
 * Kết nối lấy từ DBConnection (Singleton) và KHÔNG đóng.
 *
 * Lớp này giữ BA trong bốn giao dịch cơ sở dữ liệu của đồ án (mục 3.4 Chương 3):
 *   1. registerCardWithPayment — đăng ký thẻ kèm thanh toán
 *   2. renewCard              — gia hạn thẻ
 *   3. cancelCardWithRefund   — hủy thẻ kèm hoàn tiền
 * Cả ba theo cùng một khuôn: setAutoCommit(false) → chạy lệnh → commit;
 * lỗi thì rollback; khối finally luôn bật lại auto-commit.
 *
 * Lưu ý về TRẠNG THÁI thẻ: chỉ "Đã hủy" được lưu thành cột is_cancelled, bốn trạng thái
 * còn lại của Bảng 1.3 được TÍNH từ ngày tháng và số buổi. Vì vậy hàm search() lọc theo
 * trạng thái ở trong Java chứ không lọc bằng SQL — không có cột nào để WHERE cả.
 */
public class CardDAO {

    private final PaymentDAO paymentDAO = new PaymentDAO();

    // 14 cột, đúng thứ tự của tbl_membership_card, cũng là thứ tự tham số
    // mà CardFactory.createFromDatabase yêu cầu.
    private static final String COLUMNS =
            "card_id, member_id, plan_id, card_type, start_date, end_date, "
          + "bought_sessions, remaining_sessions, frozen_days_used, vip_benefit, price, "
          + "is_cancelled, cancelled_at, cancel_reason";

    private static final String SELECT_CARD = "SELECT " + COLUMNS + " FROM tbl_membership_card ";

    // ------------------------------------------------------------------
    // Sinh mã thẻ
    // ------------------------------------------------------------------

    /**
     * Mã thẻ kế tiếp dạng THE001. Tiền tố "THE" dài 3 ký tự nên cắt từ ký tự thứ 4.
     * Ép về số rồi mới lấy MAX, để THE999 lên THE1000 không bị so sánh sai như chuỗi
     * (quy tắc sinh mã ở mục 3 của Quy ước).
     */
    public String generateNextCardId() {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(card_id, 4) AS UNSIGNED)), 0) "
                   + "FROM tbl_membership_card";
        try (PreparedStatement ps = conn().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int next = rs.next() ? rs.getInt(1) + 1 : 1;
            return String.format("THE%03d", next);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    // ------------------------------------------------------------------
    // Đọc dữ liệu
    // ------------------------------------------------------------------

    /** Tất cả thẻ đã bán, sắp theo mã thẻ tăng dần. */
    public List<MembershipCard> findAll() {
        return query(SELECT_CARD + "ORDER BY CAST(SUBSTRING(card_id, 4) AS UNSIGNED)");
    }

    /** Một thẻ theo mã; không có thì trả về null. */
    public MembershipCard findById(String cardId) {
        try (PreparedStatement ps = conn().prepareStatement(SELECT_CARD + "WHERE card_id = ?")) {
            ps.setString(1, cardId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapCard(rs) : null;
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    /** Mọi thẻ của một hội viên, thẻ mới mua lên đầu (màn hình Check-in hay dùng thẻ mới nhất). */
    public List<MembershipCard> findByMemberId(String memberId) {
        List<MembershipCard> result = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(
                SELECT_CARD + "WHERE member_id = ? ORDER BY start_date DESC, card_id DESC")) {
            ps.setString(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapCard(rs));
                }
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
        return result;
    }

    /**
     * Tìm thẻ theo từ khóa (mã thẻ, tên hoặc số điện thoại hội viên), theo loại thẻ
     * và theo trạng thái. Tham số nào để null hoặc rỗng thì không lọc theo tiêu chí đó.
     *
     * Từ khóa và loại thẻ lọc bằng SQL. Riêng TRẠNG THÁI phải lọc trong Java, vì bốn
     * trong năm trạng thái của Bảng 1.3 không được lưu thành cột mà tính ra lúc chạy.
     *
     * @param statusFilter đúng một trong năm chuỗi của Bảng 1.3, ví dụ "Đang hiệu lực"
     */
    public List<MembershipCard> search(String keyword, String cardType, String statusFilter) {
        StringBuilder sql = new StringBuilder(
                "SELECT c.card_id, c.member_id, c.plan_id, c.card_type, c.start_date, c.end_date, "
              + "c.bought_sessions, c.remaining_sessions, c.frozen_days_used, c.vip_benefit, c.price, "
              + "c.is_cancelled, c.cancelled_at, c.cancel_reason "
              + "FROM tbl_membership_card c "
              + "JOIN tbl_member m ON m.member_id = c.member_id WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (c.card_id = ? OR m.full_name LIKE ? OR m.phone LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            params.add(keyword.trim());
            params.add(like);
            params.add(like);
        }
        if (cardType != null && !cardType.isBlank()) {
            sql.append("AND c.card_type = ? ");
            params.add(cardType.trim());
        }
        sql.append("ORDER BY CAST(SUBSTRING(c.card_id, 4) AS UNSIGNED)");

        List<MembershipCard> found = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    found.add(mapCard(rs));
                }
            }
        } catch (SQLException e) {
            throw dbError(e);
        }

        if (statusFilter == null || statusFilter.isBlank()) {
            return found;
        }
        LocalDate today = LocalDate.now();
        List<MembershipCard> filtered = new ArrayList<>();
        for (MembershipCard card : found) {
            if (statusFilter.equals(card.getStatus(today))) {
                filtered.add(card);
            }
        }
        return filtered;
    }

    // ------------------------------------------------------------------
    // Ghi dữ liệu không cần giao dịch
    // ------------------------------------------------------------------

    /**
     * Thêm một thẻ, KHÔNG mở giao dịch. Thực tế thẻ luôn được bán kèm thanh toán nên
     * nơi gọi thường dùng registerCardWithPayment; hàm này để dành cho việc nạp dữ liệu thử.
     */
    public void insert(MembershipCard card) {
        try {
            insertCard(conn(), card);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    /**
     * Cập nhật ngày hết hạn và số ngày đã bảo lưu sau khi bảo lưu thẻ (mục 1.4.6).
     * Việc cộng ngày và kiểm tra hạn mức do card.freezeCard(days) làm trước đó,
     * hàm này chỉ ghi kết quả xuống cơ sở dữ liệu.
     */
    public void updateFreeze(MembershipCard card) {
        String sql = "UPDATE tbl_membership_card SET end_date = ?, frozen_days_used = ? "
                   + "WHERE card_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(card.getEndDate()));
            ps.setInt(2, card.getFrozenDaysUsed());
            ps.setString(3, card.getCardId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    // ------------------------------------------------------------------
    // GIAO DỊCH 1: Đăng ký thẻ kèm thanh toán (UC-07)
    // ------------------------------------------------------------------

    /**
     * Ghi thẻ mới và giao dịch thu tiền trong MỘT giao dịch cơ sở dữ liệu:
     * hoặc cả hai cùng thành công, hoặc không việc nào được ghi (mục 1.4.5).
     *
     * Thẻ và phiếu thu do CardController dựng sẵn: thẻ qua CardFactory.createNewCard
     * (đã tính ngày hết hạn, giá bán, số buổi theo gói), phiếu thu qua hàm dựng của Payment
     * với mã hóa đơn lấy từ PaymentDAO.generateNextReceiptCode("PAYMENT").
     *
     * @return chính đối tượng thẻ vừa ghi, để nơi gọi mở hóa đơn ngay
     */
    public MembershipCard registerCardWithPayment(MembershipCard card, Payment payment)
            throws InvalidDataException {

        if (card == null || payment == null) {
            throw new InvalidDataException("Thiếu thông tin thẻ hoặc thông tin thanh toán.");
        }

        Connection conn = conn();
        try {
            conn.setAutoCommit(false);

            insertCard(conn, card);
            paymentDAO.insert(conn, payment);

            conn.commit();
            return card;

        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw dbError(e);
        } catch (RuntimeException e) {
            // PaymentDAO.insert ném RuntimeException khi lỗi; phải rollback cả thẻ vừa ghi
            rollbackQuietly(conn);
            throw e;
        } finally {
            restoreAutoCommit(conn);
        }
    }

    // ------------------------------------------------------------------
    // GIAO DỊCH 2: Gia hạn thẻ (UC-08)
    // ------------------------------------------------------------------

    /**
     * Gia hạn: KHÔNG sửa thẻ cũ mà tạo một thẻ mới nối tiếp, nhờ đó lịch sử mua thẻ và
     * doanh thu từng lần mua được giữ nguyên (mục 1.4.5).
     *
     * Ba việc chạy trong một giao dịch, theo đúng mục 3.4 của Chương 3:
     *   1. ghi thẻ mới
     *   2. ghi giao dịch thu tiền
     *   3. với thẻ buổi: đặt số buổi còn lại của thẻ CŨ về 0
     *
     * Việc 3 là để buổi tập không bị tính hai lần: số buổi dư đã được cộng sang thẻ mới
     * lúc CardController dựng newCard, nên thẻ cũ phải về 0 trong cùng giao dịch này.
     * Nếu thẻ buổi cũ đã hết hạn thì số buổi dư bị hủy, cũng về 0.
     *
     * Ngày bắt đầu của thẻ mới do CardController tính theo mục 1.4.5 (nối tiếp ngày hết hạn
     * cũ nếu thẻ còn hạn, hoặc từ ngày gia hạn nếu đã hết hạn), vì đó là quy tắc nghiệp vụ.
     *
     * @param oldCard thẻ đang gia hạn, chỉ dùng để kiểm tra điều kiện và đặt số buổi về 0
     * @param newCard thẻ mới đã dựng sẵn qua CardFactory
     * @param payment phiếu thu của lần gia hạn này
     * @return thẻ mới vừa ghi
     * @throws InvalidDataException khi thẻ cũ không được phép gia hạn
     */
    public MembershipCard renewCard(MembershipCard oldCard, MembershipCard newCard, Payment payment)
            throws InvalidDataException {

        if (oldCard == null || newCard == null || payment == null) {
            throw new InvalidDataException("Thiếu thông tin thẻ hoặc thông tin thanh toán.");
        }

        // Mục 1.4.5: chỉ thẻ Đang hiệu lực, Hết hạn hoặc Hết buổi mới được gia hạn.
        String status = oldCard.getStatus(LocalDate.now());
        if (MembershipCard.STATUS_CANCELLED.equals(status)) {
            throw new InvalidDataException("Thẻ đã bị hủy nên không gia hạn được.");
        }
        if (MembershipCard.STATUS_NOT_STARTED.equals(status)) {
            throw new InvalidDataException("Thẻ chưa đến ngày bắt đầu nên không gia hạn được.");
        }

        Connection conn = conn();
        try {
            conn.setAutoCommit(false);

            insertCard(conn, newCard);
            paymentDAO.insert(conn, payment);

            // Thẻ buổi cũ phải về 0 buổi, dù buổi dư được chuyển sang hay bị hủy.
            if (MembershipCard.TYPE_SESSION.equals(oldCard.getCardType())) {
                String sql = "UPDATE tbl_membership_card SET remaining_sessions = 0 WHERE card_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, oldCard.getCardId());
                    ps.executeUpdate();
                }
            }

            conn.commit();
            // Đồng bộ đối tượng trong bộ nhớ với dữ liệu vừa ghi
            if (MembershipCard.TYPE_SESSION.equals(oldCard.getCardType())) {
                oldCard.setRemainingSessions(0);
            }
            return newCard;

        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw dbError(e);
        } catch (RuntimeException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            restoreAutoCommit(conn);
        }
    }

    // ------------------------------------------------------------------
    // GIAO DỊCH 3: Hủy thẻ kèm hoàn tiền (UC-26, UC-27)
    // ------------------------------------------------------------------

    /**
     * Đánh dấu thẻ đã hủy và, nếu số tiền hoàn lớn hơn 0, ghi thêm một phiếu hoàn tiền
     * liên kết với hóa đơn gốc — tất cả trong một giao dịch (mục 1.4.7).
     *
     * SỐ TIỀN HOÀN KHÔNG TÍNH Ở ĐÂY. CardController chọn chính sách trong năm chính sách
     * A đến E theo đúng thứ tự rồi tính sẵn, vì đó là quy tắc nghiệp vụ và vì CancelCardDialog
     * phải hiện số tiền ngay khi hộp thoại mở, trước khi Quản lý bấm xác nhận (UC-26 bước 8).
     * Hàm này nhận kết quả đó, lo phần ghi dữ liệu và điền nốt mã phiếu hoàn.
     *
     * @param cardId       mã thẻ cần hủy
     * @param reason       lý do hủy, bắt buộc, 5 đến 255 ký tự theo Bảng 1.7
     * @param refundMethod hình thức hoàn tiền, chỉ bắt buộc khi có tiền hoàn
     * @param today        ngày hủy
     * @param refund       kết quả tính tiền hoàn do CardController dựng sẵn
     * @return chính đối tượng refund, đã được gắn thêm refundReceiptCode nếu có ghi phiếu
     */
    public RefundResult cancelCardWithRefund(String cardId, String reason, String refundMethod,
                                             LocalDate today, RefundResult refund)
            throws InvalidDataException {

        if (refund == null) {
            throw new InvalidDataException("Thiếu kết quả tính tiền hoàn.");
        }
        // Bảng 1.7: lý do hủy bắt buộc, từ 5 đến 255 ký tự.
        String cleanReason = (reason == null) ? "" : reason.trim();
        if (cleanReason.length() < 5 || cleanReason.length() > 255) {
            throw new InvalidDataException("Lý do hủy phải từ 5 đến 255 ký tự.");
        }

        MembershipCard card = findById(cardId);
        if (card == null) {
            throw new InvalidDataException("Không tìm thấy thẻ " + cardId + ".");
        }
        // Mục 1.4.7: chỉ hủy được thẻ chưa bị hủy và chưa hết hạn.
        if (card.isCancelled()) {
            throw new InvalidDataException("Thẻ " + cardId + " đã bị hủy trước đó.");
        }
        if (card.getEndDate().isBefore(today)) {
            throw new InvalidDataException("Thẻ " + cardId + " đã hết hạn nên không hủy được.");
        }

        // Chỉ khi thực sự phải trả tiền mới cần hình thức hoàn tiền (luồng A8.1 của UC-26:
        // hoàn 0 đồng thì vẫn hủy, không ghi phiếu và không cần chọn hình thức).
        Integer originId = null;
        String receiptCode = null;
        if (refund.hasRefund()) {
            if (refundMethod == null || refundMethod.isBlank()) {
                throw new InvalidDataException("Hãy chọn hình thức hoàn tiền.");
            }
            originId = findOriginPaymentId(cardId);
            if (originId == null) {
                throw new InvalidDataException(
                        "Thẻ " + cardId + " không có hóa đơn gốc nên không ghi được phiếu hoàn tiền.");
            }
            receiptCode = paymentDAO.generateNextReceiptCode(Payment.TYPE_REFUND);
        }

        Connection conn = conn();
        try {
            conn.setAutoCommit(false);

            String sql = "UPDATE tbl_membership_card "
                       + "SET is_cancelled = 1, cancelled_at = ?, cancel_reason = ? "
                       + "WHERE card_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                ps.setString(2, cleanReason);
                ps.setString(3, cardId);
                ps.executeUpdate();
            }

            if (refund.hasRefund()) {
                Payment refundPayment = new Payment(receiptCode, cardId, refund.getRefundAmount(),
                        refundMethod, originId, "Hoàn tiền do hủy thẻ");
                paymentDAO.insert(conn, refundPayment);
                refund.setRefundReceiptCode(receiptCode);
            }

            conn.commit();
            return refund;

        } catch (SQLException e) {
            rollbackQuietly(conn);
            refund.setRefundReceiptCode(null);
            throw dbError(e);
        } catch (RuntimeException e) {
            rollbackQuietly(conn);
            refund.setRefundReceiptCode(null);
            throw e;
        } finally {
            restoreAutoCommit(conn);
        }
    }

    // ------------------------------------------------------------------
    // Hàm hỗ trợ (private)
    // ------------------------------------------------------------------

    /** Id nội bộ của giao dịch THU TIỀN của thẻ, để phiếu hoàn trỏ về làm hóa đơn gốc. */
    private Integer findOriginPaymentId(String cardId) {
        for (Payment p : paymentDAO.findByCardId(cardId)) {
            if (Payment.TYPE_PAYMENT.equals(p.getType())) {
                return p.getId();
            }
        }
        return null;
    }

    /** Thêm một dòng thẻ bằng kết nối đang truyền vào; dùng được cả trong lẫn ngoài giao dịch. */
    private void insertCard(Connection conn, MembershipCard card) throws SQLException {
        String sql = "INSERT INTO tbl_membership_card (" + COLUMNS + ") "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, card.getCardId());
            ps.setString(2, card.getMemberId());
            ps.setString(3, card.getPlanId());
            ps.setString(4, card.getCardType());
            ps.setDate(5, java.sql.Date.valueOf(card.getStartDate()));
            ps.setDate(6, java.sql.Date.valueOf(card.getEndDate()));
            // Hai cột số buổi để NULL với thẻ không giới hạn buổi, theo ràng buộc của bảng.
            ps.setObject(7, card.getBoughtSessions(), Types.INTEGER);
            ps.setObject(8, card.getRemainingSessions(), Types.INTEGER);
            ps.setInt(9, card.getFrozenDaysUsed());
            ps.setString(10, card.getVipBenefit());
            ps.setDouble(11, card.getPrice());
            ps.setBoolean(12, card.isCancelled());
            ps.setTimestamp(13, card.getCancelledAt() == null
                    ? null : Timestamp.valueOf(card.getCancelledAt()));
            ps.setString(14, card.getCancelReason());
            ps.executeUpdate();
        }
    }

    private List<MembershipCard> query(String sql) {
        List<MembershipCard> result = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapCard(rs));
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
        return result;
    }

    /**
     * Dựng đối tượng thẻ từ một dòng dữ liệu. Không tự phân loại bằng if mà giao cho
     * CardFactory, nên DAO không cần biết có bao nhiêu loại thẻ (mẫu Simple Factory).
     * Mười bốn tham số truyền đúng thứ tự 14 cột ở hằng số COLUMNS.
     */
    private MembershipCard mapCard(ResultSet rs) throws SQLException {
        Timestamp cancelledAt = rs.getTimestamp("cancelled_at");
        return CardFactory.createFromDatabase(
                rs.getString("card_id"),
                rs.getString("member_id"),
                rs.getString("plan_id"),
                rs.getString("card_type"),
                rs.getDate("start_date").toLocalDate(),
                rs.getDate("end_date").toLocalDate(),
                readNullableInt(rs, "bought_sessions"),
                readNullableInt(rs, "remaining_sessions"),
                rs.getInt("frozen_days_used"),
                rs.getString("vip_benefit"),
                rs.getDouble("price"),
                rs.getBoolean("is_cancelled"),
                cancelledAt == null ? null : cancelledAt.toLocalDateTime(),
                rs.getString("cancel_reason"));
    }

    /** getInt trả về 0 khi cột là NULL, nên phải hỏi lại wasNull để phân biệt 0 buổi với không có buổi. */
    private Integer readNullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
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
            System.err.println("[CardDAO] Rollback thất bại: " + e.getMessage());
        }
    }

    private void restoreAutoCommit(Connection conn) {
        try {
            conn.setAutoCommit(true);
        } catch (SQLException e) {
            System.err.println("[CardDAO] Không bật lại auto-commit: " + e.getMessage());
        }
    }

    private RuntimeException dbError(SQLException e) {
        System.err.println("[CardDAO] " + e.getMessage());
        return new RuntimeException("Lỗi cơ sở dữ liệu: " + e.getMessage(), e);
    }
}
