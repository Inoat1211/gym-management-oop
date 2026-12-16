package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import exception.DuplicateDataException;
import exception.InvalidDataException;
import model.Member;
import util.DBConnection;

/**
 * Lớp truy cập dữ liệu của Hội viên, làm việc với bảng tbl_member.
 *
 * Toàn bộ câu lệnh SQL liên quan đến hội viên nằm ở đây, các tầng khác chỉ
 * gọi qua 9 phương thức đúng chữ ký ở mục 4.3 của Bản quy ước kỹ thuật.
 *
 * Quy tắc chung của mọi hàm:
 *  - Lấy kết nối dùng chung bằng DBConnection.getInstance().getConnection(),
 *    KHÔNG đóng kết nối này (cả chương trình dùng chung một kết nối).
 *  - PreparedStatement và ResultSet mở bằng try-with-resources nên tự đóng.
 *  - Gặp SQLException thì in lỗi ra console để gỡ lỗi, rồi ném
 *    RuntimeException("Lỗi cơ sở dữ liệu: ...") cho Controller báo người dùng.
 */
public class MemberDAO {

    /** Các cột đọc lên, dùng chung cho mọi câu SELECT để khỏi chép lại. */
    private static final String SELECT_COLUMNS =
            "SELECT member_id, full_name, phone, dob, gender, height, weight, email, created_at "
            + "FROM tbl_member ";

    /**
     * Sắp xếp theo PHẦN SỐ của mã, để HV1000 đứng sau HV999.
     * Nếu ORDER BY member_id kiểu chuỗi thì "HV1000" lại đứng trước "HV999".
     */
    private static final String ORDER_BY_ID =
            "ORDER BY CAST(SUBSTRING(member_id, 3) AS UNSIGNED)";

    // =====================================================================
    // 1. Sinh mã hội viên
    // =====================================================================

    /**
     * Sinh mã hội viên kế tiếp: HV001, HV002, ...
     *
     * Không dùng MAX(member_id) vì so sánh chuỗi sẽ cho "HV999" > "HV1000".
     * Thay vào đó cắt bỏ 2 ký tự "HV", đổi phần còn lại thành số, lấy MAX rồi cộng 1.
     * Bảng rỗng thì MAX trả NULL, COALESCE đổi thành 0 nên mã đầu tiên là HV001.
     */
    public String generateNextMemberId() {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(member_id, 3) AS UNSIGNED)), 0) "
                + "FROM tbl_member";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                long maxNumber = 0;
                if (rs.next()) {
                    maxNumber = rs.getLong(1);
                }
                return String.format("HV%03d", maxNumber + 1);
            }
        } catch (SQLException e) {
            throw databaseError(e);
        }
    }

    // =====================================================================
    // 2. Các hàm đọc dữ liệu
    // =====================================================================

    /** Lấy toàn bộ hội viên, sắp theo mã tăng dần. */
    public List<Member> findAll() {
        String sql = SELECT_COLUMNS + ORDER_BY_ID;
        List<Member> list = new ArrayList<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw databaseError(e);
        }
        return list;
    }

    /** Tìm một hội viên theo mã. Không có thì trả về null. */
    public Member findById(String memberId) {
        String sql = SELECT_COLUMNS + "WHERE member_id = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, memberId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapRow(rs);
                    }
                }
            }
        } catch (SQLException e) {
            throw databaseError(e);
        }
        return null;
    }

    /**
     * Tìm hội viên theo tên HOẶC số điện thoại (chứa từ khóa, không cần gõ đủ).
     * Từ khóa rỗng thì trả về toàn bộ danh sách.
     */
    public List<Member> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return findAll();
        }
        String sql = SELECT_COLUMNS + "WHERE full_name LIKE ? OR phone LIKE ? " + ORDER_BY_ID;
        String pattern = "%" + keyword.trim() + "%";
        List<Member> list = new ArrayList<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, pattern);
                ps.setString(2, pattern);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw databaseError(e);
        }
        return list;
    }

    /**
     * Kiểm tra số điện thoại đã thuộc hội viên KHÁC hay chưa.
     *
     * excludeMemberId là mã của chính hội viên đang sửa: phải loại người này ra,
     * nếu không khi sửa mà giữ nguyên số cũ thì sẽ bị báo trùng với chính mình.
     * Khi thêm mới thì truyền null (chưa có ai cần loại trừ).
     */
    public boolean isPhoneExists(String phone, String excludeMemberId) {
        String sql = "SELECT 1 FROM tbl_member WHERE phone = ? AND member_id <> ? LIMIT 1";
        // So sánh "<> NULL" trong SQL luôn ra không xác định, nên đổi null thành chuỗi rỗng.
        String exclude = (excludeMemberId == null) ? "" : excludeMemberId;
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, phone);
                ps.setString(2, exclude);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException e) {
            throw databaseError(e);
        }
    }

    /**
     * Hội viên đã từng có thẻ nào chưa (kể cả thẻ đã hủy, đã hết hạn).
     * Gọi trước khi xóa: theo mục 1.4.1 chỉ được xóa hội viên chưa từng mua thẻ.
     */
    public boolean hasAnyCard(String memberId) {
        String sql = "SELECT 1 FROM tbl_membership_card WHERE member_id = ? LIMIT 1";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, memberId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException e) {
            throw databaseError(e);
        }
    }

    // =====================================================================
    // 3. Các hàm ghi dữ liệu
    // =====================================================================

    /**
     * Thêm hội viên mới.
     *
     * Các bước: kiểm tra số điện thoại chưa ai dùng, sinh mã HV mới và gán ngược
     * vào đối tượng member (để Controller lấy mã báo cho lễ tân), rồi INSERT.
     *
     * @throws DuplicateDataException nếu số điện thoại đã tồn tại
     */
    public void insert(Member member) throws DuplicateDataException {
        if (isPhoneExists(member.getPhone(), null)) {
            throw new DuplicateDataException("Số điện thoại " + member.getPhone() + " đã tồn tại.");
        }

        member.setMemberId(generateNextMemberId());
        if (member.getCreatedAt() == null) {
            member.setCreatedAt(LocalDate.now());
        }

        String sql = "INSERT INTO tbl_member "
                + "(member_id, full_name, phone, dob, gender, height, weight, email, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, member.getMemberId());
                ps.setString(2, member.getFullName());
                ps.setString(3, member.getPhone());
                ps.setDate(4, java.sql.Date.valueOf(member.getDob()));
                ps.setString(5, member.getGender());
                ps.setDouble(6, member.getHeight());
                ps.setDouble(7, member.getWeight());
                setEmail(ps, 8, member.getEmail());
                ps.setDate(9, java.sql.Date.valueOf(member.getCreatedAt()));
                ps.executeUpdate();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            // Chỉ báo trùng số điện thoại khi vi phạm đúng khóa UNIQUE của phone.
            // Nếu vi phạm khóa khác (ví dụ member_id), chuyển thành lỗi CSDL chung.
            member.setMemberId(null);
            if (isPhoneDuplicate(e)) {
                throw new DuplicateDataException("Số điện thoại " + member.getPhone() + " đã tồn tại.", e);
            }
            throw databaseError(e);
        } catch (SQLException e) {
            member.setMemberId(null);
            throw databaseError(e);
        }
    }

    /**
     * Sửa thông tin hội viên. Không sửa member_id (mã không cho chỉnh, mục 1.4.1)
     * và không sửa created_at (ngày đăng ký giữ nguyên).
     *
     * @throws DuplicateDataException nếu số điện thoại mới trùng với hội viên khác
     */
    public void update(Member member) throws DuplicateDataException {
        if (isPhoneExists(member.getPhone(), member.getMemberId())) {
            throw new DuplicateDataException("Số điện thoại " + member.getPhone()
                    + " đã thuộc về hội viên khác.");
        }

        String sql = "UPDATE tbl_member SET full_name = ?, phone = ?, dob = ?, gender = ?, "
                + "height = ?, weight = ?, email = ? WHERE member_id = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, member.getFullName());
                ps.setString(2, member.getPhone());
                ps.setDate(3, java.sql.Date.valueOf(member.getDob()));
                ps.setString(4, member.getGender());
                ps.setDouble(5, member.getHeight());
                ps.setDouble(6, member.getWeight());
                setEmail(ps, 7, member.getEmail());
                ps.setString(8, member.getMemberId());
                ps.executeUpdate();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (isPhoneDuplicate(e)) {
                throw new DuplicateDataException("Số điện thoại " + member.getPhone()
                        + " đã thuộc về hội viên khác.", e);
            }
            throw databaseError(e);
        } catch (SQLException e) {
            throw databaseError(e);
        }
    }

    /**
     * Xóa hội viên. Gọi hasAnyCard() trước: hội viên đã từng có thẻ thì từ chối,
     * vì thẻ đó gắn với hóa đơn và doanh thu (mục 1.4.1). Nếu không kiểm tra,
     * khóa ngoại ON DELETE RESTRICT vẫn chặn nhưng báo lỗi tiếng Anh khó hiểu.
     *
     * @throws InvalidDataException nếu hội viên đã từng mua thẻ
     */
    public void delete(String memberId) throws InvalidDataException {
        if (hasAnyCard(memberId)) {
            throw new InvalidDataException("Không thể xóa hội viên " + memberId
                    + " vì hội viên đã từng mua thẻ. Dữ liệu thẻ và hóa đơn phải được giữ lại.");
        }

        String sql = "DELETE FROM tbl_member WHERE member_id = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, memberId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw databaseError(e);
        }
    }

    // =====================================================================
    // 4. Hàm phụ dùng nội bộ (private, bên ngoài không thấy)
    // =====================================================================

    /** Đổi một dòng ResultSet thành đối tượng Member (dùng hàm dựng đầy đủ của Member). */
    private Member mapRow(ResultSet rs) throws SQLException {
        return new Member(
                rs.getString("member_id"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getDate("dob").toLocalDate(),
                rs.getString("gender"),
                rs.getDouble("height"),
                rs.getDouble("weight"),
                rs.getString("email"),            // có thể null
                rs.getDate("created_at").toLocalDate());
    }

    /**
     * Kiểm tra lỗi UNIQUE có đúng là vi phạm khóa số điện thoại hay không.
     * Tên khóa uq_member_phone được khai báo trong schema.sql của nhóm.
     */
    private boolean isPhoneDuplicate(SQLException e) {
        String message = e.getMessage();
        return message != null && message.contains("uq_member_phone");
    }

    /** Email là tùy chọn: rỗng thì lưu NULL thay vì chuỗi rỗng. */
    private void setEmail(PreparedStatement ps, int index, String email) throws SQLException {
        if (email == null || email.trim().isEmpty()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, email.trim());
        }
    }

    /** Ghi log lỗi ra console rồi đổi thành RuntimeException theo quy ước mục 4.3. */
    private RuntimeException databaseError(SQLException e) {
        System.err.println("[MemberDAO] " + e.getMessage());
        e.printStackTrace();
        return new RuntimeException("Lỗi cơ sở dữ liệu: " + e.getMessage(), e);
    }
}
