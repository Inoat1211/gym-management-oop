package dao;

import exception.DuplicateDataException;
import exception.InvalidDataException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import model.MembershipPlan;
import util.DBConnection;

public class PlanDAO {

    /**
     * Sinh mã gói tập tiếp theo dạng GOI001, GOI002...
     * Tách phần số sau tiền tố "GOI" để tránh lỗi sắp xếp chuỗi khi vượt quá GOI999.
     */
    public String generateNextPlanId() {
        String sql = "SELECT MAX(CAST(SUBSTRING(plan_id, 4) AS UNSIGNED)) FROM tbl_membership_plan";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                int nextNum = 1;
                if (rs.next()) {
                    nextNum = rs.getInt(1) + 1;
                }
                return String.format("GOI%03d", nextNum);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi sinh mã gói tập: " + e.getMessage());
        }
    }

    /**
     * Lấy toàn bộ danh sách gói tập (cả đang bán và ngừng bán) cho Quản lý.
     */
    public List<MembershipPlan> findAll() {
        String sql = "SELECT plan_id, plan_name, card_type, duration_days, session_count, "
                   + "list_price, discount_percent, benefits, on_sale "
                   + "FROM tbl_membership_plan ORDER BY CAST(SUBSTRING(plan_id, 4) AS UNSIGNED)";
        List<MembershipPlan> list = new ArrayList<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToPlan(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi tải danh sách gói tập: " + e.getMessage());
        }
        return list;
    }

    /**
     * Lấy danh sách các gói tập đang bán (on_sale = 1) dùng khi đăng ký/gia hạn thẻ hoặc hiển thị bảng giá.
     */
    public List<MembershipPlan> findOnSale() {
        String sql = "SELECT plan_id, plan_name, card_type, duration_days, session_count, "
                   + "list_price, discount_percent, benefits, on_sale "
                   + "FROM tbl_membership_plan WHERE on_sale = 1 ORDER BY CAST(SUBSTRING(plan_id, 4) AS UNSIGNED)";
        List<MembershipPlan> list = new ArrayList<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToPlan(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi tải gói tập đang bán: " + e.getMessage());
        }
        return list;
    }

    /**
     * Tìm gói tập theo mã plan_id.
     */
    public MembershipPlan findById(String planId) {
        String sql = "SELECT plan_id, plan_name, card_type, duration_days, session_count, "
                   + "list_price, discount_percent, benefits, on_sale "
                   + "FROM tbl_membership_plan WHERE plan_id = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, planId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapRowToPlan(rs);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi tìm gói tập: " + e.getMessage());
        }
        return null;
    }

    /**
     * Kiểm tra tên gói có trùng với gói khác không (loại trừ excludePlanId khi sửa).
     */
    public boolean isPlanNameExists(String planName, String excludePlanId) {
        String sql = "SELECT COUNT(*) FROM tbl_membership_plan WHERE LOWER(plan_name) = LOWER(?)";
        if (excludePlanId != null && !excludePlanId.isEmpty()) {
            sql += " AND plan_id <> ?";
        }
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, planName.trim());
                if (excludePlanId != null && !excludePlanId.isEmpty()) {
                    ps.setString(2, excludePlanId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1) > 0;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi kiểm tra trùng tên gói: " + e.getMessage());
        }
        return false;
    }

    /**
     * Kiểm tra gói tập đã có thẻ nào bán ra chưa (để khóa đổi loại thẻ, thời hạn, số buổi khi sửa).
     */
    public boolean hasSoldCards(String planId) {
        String sql = "SELECT COUNT(*) FROM tbl_membership_card WHERE plan_id = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, planId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1) > 0;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi kiểm tra thẻ đã bán của gói: " + e.getMessage());
        }
        return false;
    }

    /**
     * Thêm gói tập mới vào cơ sở dữ liệu.
     */
    public void insert(MembershipPlan plan) throws DuplicateDataException {
        if (isPlanNameExists(plan.getPlanName(), null)) {
            throw new DuplicateDataException("Tên gói tập '" + plan.getPlanName() + "' đã tồn tại!");
        }

        String sql = "INSERT INTO tbl_membership_plan "
                   + "(plan_id, plan_name, card_type, duration_days, session_count, "
                   + "list_price, discount_percent, benefits, on_sale) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, plan.getPlanId());
                ps.setString(2, plan.getPlanName());
                ps.setString(3, plan.getCardType());
                ps.setInt(4, plan.getDurationDays());
                if ("SESSION".equals(plan.getCardType()) && plan.getSessionCount() != null) {
                    ps.setInt(5, plan.getSessionCount());
                } else {
                    ps.setNull(5, Types.INTEGER);
                }
                ps.setDouble(6, plan.getListPrice());
                ps.setInt(7, plan.getDiscountPercent());
                if (plan.getBenefits() != null && !plan.getBenefits().trim().isEmpty()) {
                    ps.setString(8, plan.getBenefits().trim());
                } else {
                    ps.setNull(8, Types.VARCHAR);
                }
                ps.setBoolean(9, plan.isOnSale());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi thêm gói tập: " + e.getMessage());
        }
    }

    /**
     * Cập nhật thông tin gói tập.
     *
     * Theo mục 1.4.2 của Chương 1: gói ĐÃ CÓ THẺ BÁN RA thì không được đổi loại thẻ,
     * thời hạn hay số buổi, vì các thẻ cũ vẫn đang trỏ tới gói này và công thức hoàn
     * tiền của chúng phụ thuộc vào mấy con số đó. Lúc đó chỉ được sửa tên gói, giá
     * niêm yết, mức ưu đãi và mô tả quyền lợi.
     *
     * @throws DuplicateDataException nếu tên gói trùng với gói khác
     * @throws InvalidDataException   nếu đổi loại thẻ, thời hạn hoặc số buổi của gói đã bán
     */
    public void update(MembershipPlan plan) throws DuplicateDataException, InvalidDataException {
        if (isPlanNameExists(plan.getPlanName(), plan.getPlanId())) {
            throw new DuplicateDataException("Tên gói tập '" + plan.getPlanName() + "' đã tồn tại!");
        }

        if (hasSoldCards(plan.getPlanId())) {
            MembershipPlan old = findById(plan.getPlanId());
            if (old != null) {
                boolean doiLoaiThe = !Objects.equals(old.getCardType(), plan.getCardType());
                boolean doiThoiHan = old.getDurationDays() != plan.getDurationDays();
                boolean doiSoBuoi  = !Objects.equals(old.getSessionCount(), plan.getSessionCount());
                if (doiLoaiThe || doiThoiHan || doiSoBuoi) {
                    throw new InvalidDataException("Gói " + plan.getPlanId()
                            + " đã có thẻ bán ra nên không được đổi loại thẻ, thời hạn hay số buổi. "
                            + "Chỉ được sửa tên gói, giá niêm yết, mức ưu đãi và mô tả quyền lợi.");
                }
            }
        }

        String sql = "UPDATE tbl_membership_plan SET plan_name = ?, card_type = ?, duration_days = ?, "
                   + "session_count = ?, list_price = ?, discount_percent = ?, benefits = ? "
                   + "WHERE plan_id = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, plan.getPlanName());
                ps.setString(2, plan.getCardType());
                ps.setInt(3, plan.getDurationDays());
                if ("SESSION".equals(plan.getCardType()) && plan.getSessionCount() != null) {
                    ps.setInt(4, plan.getSessionCount());
                } else {
                    ps.setNull(4, Types.INTEGER);
                }
                ps.setDouble(5, plan.getListPrice());
                ps.setInt(6, plan.getDiscountPercent());
                if (plan.getBenefits() != null && !plan.getBenefits().trim().isEmpty()) {
                    ps.setString(7, plan.getBenefits().trim());
                } else {
                    ps.setNull(7, Types.VARCHAR);
                }
                ps.setString(8, plan.getPlanId());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi cập nhật gói tập: " + e.getMessage());
        }
    }

    /**
     * Ngừng bán (false) hoặc mở bán lại (true) gói tập. Không xóa dòng khỏi CSDL.
     */
    public void setOnSale(String planId, boolean onSale) {
        String sql = "UPDATE tbl_membership_plan SET on_sale = ? WHERE plan_id = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setBoolean(1, onSale);
                ps.setString(2, planId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi cơ sở dữ liệu khi đổi trạng thái bán gói tập: " + e.getMessage());
        }
    }

    /**
     * Hàm hỗ trợ chuyển 1 dòng ResultSet thành đối tượng MembershipPlan.
     */
    private MembershipPlan mapRowToPlan(ResultSet rs) throws SQLException {
        MembershipPlan plan = new MembershipPlan();
        plan.setPlanId(rs.getString("plan_id"));
        plan.setPlanName(rs.getString("plan_name"));
        plan.setCardType(rs.getString("card_type"));
        plan.setDurationDays(rs.getInt("duration_days"));

        int sessionCount = rs.getInt("session_count");
        if (rs.wasNull()) {
            plan.setSessionCount(null);
        } else {
            plan.setSessionCount(sessionCount);
        }

        plan.setListPrice(rs.getDouble("list_price"));
        plan.setDiscountPercent(rs.getInt("discount_percent"));
        plan.setBenefits(rs.getString("benefits"));
        plan.setOnSale(rs.getBoolean("on_sale"));
        return plan;
    }
}
