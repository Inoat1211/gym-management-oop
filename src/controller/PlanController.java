package controller;

import dao.PlanDAO;
import exception.DuplicateDataException;
import exception.InvalidDataException;
import java.awt.Component;
import java.util.List;
import model.MembershipPlan;
import util.DialogUtil;
import util.MoneyUtil;
import util.SessionContext;
import util.Validator;

public class PlanController {

    private static final int NAME_MIN_LENGTH = 2;
    private static final int NAME_MAX_LENGTH = 100;
    private static final int DURATION_MIN = 1;
    private static final int DURATION_MAX = 1095;
    private static final int SESSION_MIN = 1;
    private static final int SESSION_MAX = 100;
    private static final long PRICE_MIN = 1L;
    private static final long PRICE_MAX = 100_000_000L;
    private static final int DISCOUNT_MIN = 0;
    private static final int DISCOUNT_MAX = 50;

    private final PlanDAO planDAO;

    public PlanController() {
        this.planDAO = new PlanDAO();
    }

    /**
     * Lấy toàn bộ gói tập (gồm cả đang bán và ngừng bán) cho Quản lý.
     */
    public List<MembershipPlan> getAllPlans() {
        return planDAO.findAll();
    }

    /**
     * Lấy danh sách gói tập đang bán cho Lễ tân và Hội viên xem bảng giá.
     */
    public List<MembershipPlan> getOnSalePlans() {
        return planDAO.findOnSale();
    }

    /**
     * Tìm gói tập theo mã.
     */
    public MembershipPlan getPlanById(String planId) {
        return planDAO.findById(planId);
    }

    /**
     * Kiểm tra gói tập đã có thẻ bán ra chưa.
     */
    public boolean hasSoldCards(String planId) {
        return planDAO.hasSoldCards(planId);
    }

    /**
     * Tính giá bán sau ưu đãi bằng hàm getSellingPrice() sẵn có của MembershipPlan.
     */
    public double calculateSellingPrice(double listPrice, int discountPercent) {
        MembershipPlan temp = new MembershipPlan();
        temp.setListPrice(listPrice);
        temp.setDiscountPercent(discountPercent);
        return temp.getSellingPrice();
    }

    /**
     * Đổi mã loại thẻ sang tên tiếng Việt để hiển thị trên bảng.
     */
    public static String getCardTypeName(String cardType) {
        if (MembershipPlan.TYPE_SESSION.equals(cardType)) {
            return "Thẻ buổi";
        }
        if (MembershipPlan.TYPE_MONTHLY.equals(cardType)) {
            return "Thẻ tháng";
        }
        if (MembershipPlan.TYPE_YEARLY.equals(cardType)) {
            return "Thẻ năm";
        }
        if (MembershipPlan.TYPE_VIP.equals(cardType)) {
            return "Thẻ VIP";
        }
        return cardType;
    }

    /**
     * Thêm gói tập mới (chỉ Quản lý).
     * Trả về true nếu thêm thành công, false nếu có lỗi.
     */
    public boolean addPlan(Component parent, String planName, String cardType,
                           String durationStr, String sessionsStr,
                           String listPriceStr, String discountStr, String benefits) {
        try {
            checkManagerRole();

            MembershipPlan plan = buildAndValidatePlan(
                    null, planName, cardType, durationStr, sessionsStr,
                    listPriceStr, discountStr, benefits, true);

            // PlanDAO.insert không tự sinh mã nên phải gọi generateNextPlanId() trước
            String newId = planDAO.generateNextPlanId();
            plan.setPlanId(newId);

            // PlanDAO.insert tự kiểm tra trùng tên và ném DuplicateDataException nếu trùng
            planDAO.insert(plan);

            DialogUtil.showInfo(parent,
                    "Thêm gói tập thành công!\n"
                    + "Mã gói: " + newId + "\n"
                    + "Giá bán sau ưu đãi: " + MoneyUtil.format(plan.getSellingPrice()));
            return true;
        } catch (InvalidDataException | DuplicateDataException | RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return false;
        }
    }

    /**
     * Cập nhật gói tập (chỉ Quản lý).
     * Gói đã có thẻ bán ra sẽ bị PlanDAO chặn nếu đổi loại thẻ, thời hạn hoặc số buổi.
     */
    public boolean updatePlan(Component parent, String planId, String planName, String cardType,
                              String durationStr, String sessionsStr,
                              String listPriceStr, String discountStr, String benefits) {
        try {
            checkManagerRole();
            Validator.requireNonEmpty(planId, "Mã gói tập");

            MembershipPlan oldPlan = planDAO.findById(planId);
            if (oldPlan == null) {
                throw new InvalidDataException("Không tìm thấy gói tập mã " + planId + "!");
            }

            MembershipPlan plan = buildAndValidatePlan(
                    planId, planName, cardType, durationStr, sessionsStr,
                    listPriceStr, discountStr, benefits, oldPlan.isOnSale());

            // PlanDAO.update tự kiểm tra trùng tên và khóa 3 trường của gói đã có thẻ bán
            planDAO.update(plan);

            DialogUtil.showInfo(parent,
                    "Cập nhật gói tập " + planId + " thành công!\n"
                    + "Giá bán sau ưu đãi: " + MoneyUtil.format(plan.getSellingPrice()));
            return true;
        } catch (InvalidDataException | DuplicateDataException | RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return false;
        }
    }

    /**
     * Ngừng bán hoặc mở bán lại gói tập (không xóa dòng khỏi CSDL).
     */
    public boolean toggleOnSale(Component parent, MembershipPlan plan) {
        try {
            checkManagerRole();

            if (plan == null) {
                throw new InvalidDataException("Vui lòng chọn một gói tập!");
            }

            boolean newStatus = !plan.isOnSale();
            String question;
            if (plan.isOnSale()) {
                question = "Bạn có chắc muốn ngừng bán gói \"" + plan.getPlanName()
                        + "\" (" + plan.getPlanId() + ")?\n"
                        + "Gói sẽ không hiện khi bán thẻ mới, nhưng các thẻ cũ vẫn giữ nguyên.";
            } else {
                question = "Bạn có chắc muốn mở bán lại gói \"" + plan.getPlanName()
                        + "\" (" + plan.getPlanId() + ")?";
            }

            if (!DialogUtil.showConfirm(parent, question)) {
                return false;
            }

            planDAO.setOnSale(plan.getPlanId(), newStatus);

            String resultText = newStatus ? "Đã mở bán lại gói " : "Đã ngừng bán gói ";
            DialogUtil.showInfo(parent, resultText + plan.getPlanId() + " (" + plan.getPlanName() + ").");
            return true;
        } catch (InvalidDataException | RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return false;
        }
    }

    private void checkManagerRole() throws InvalidDataException {
        if (!SessionContext.isManager()) {
            throw new InvalidDataException("Chỉ Quản lý mới có quyền thêm, sửa hoặc ngừng bán gói tập!");
        }
    }

    /**
     * Kiểm tra dữ liệu đầu vào khớp Bảng 1.7 và ràng buộc CHECK trong schema.sql.
     */
    private MembershipPlan buildAndValidatePlan(String planId, String planName, String cardType,
                                                String durationStr, String sessionsStr,
                                                String listPriceStr, String discountStr,
                                                String benefits, boolean onSale) throws InvalidDataException {
        // 1. Tên gói tập: bắt buộc, 2 - 100 ký tự
        Validator.requireNonEmpty(planName, "Tên gói tập");
        String cleanName = planName.trim();
        if (cleanName.length() < NAME_MIN_LENGTH || cleanName.length() > NAME_MAX_LENGTH) {
            throw new InvalidDataException(
                    "Tên gói tập phải từ " + NAME_MIN_LENGTH + " đến " + NAME_MAX_LENGTH + " ký tự!");
        }

        // 2. Loại thẻ: chỉ nhận 4 mã chuẩn trong MembershipPlan
        if (!MembershipPlan.TYPE_SESSION.equals(cardType)
                && !MembershipPlan.TYPE_MONTHLY.equals(cardType)
                && !MembershipPlan.TYPE_YEARLY.equals(cardType)
                && !MembershipPlan.TYPE_VIP.equals(cardType)) {
            throw new InvalidDataException("Loại thẻ phải là SESSION, MONTHLY, YEARLY hoặc VIP!");
        }

        // 3. Thời hạn: số nguyên 1 - 1.095 ngày (khớp chk_plan_duration)
        int durationDays = parseIntInRange(durationStr, "Thời hạn", DURATION_MIN, DURATION_MAX, "ngày");

        // 4. Số buổi: bắt buộc 1 - 100 với thẻ buổi; phải để trống với loại khác (khớp chk_plan_session)
        Integer sessionCount = null;
        String cleanSessions = (sessionsStr == null) ? "" : sessionsStr.trim();
        if (MembershipPlan.TYPE_SESSION.equals(cardType)) {
            sessionCount = parseIntInRange(cleanSessions, "Số buổi", SESSION_MIN, SESSION_MAX, "buổi");
        } else if (!cleanSessions.isEmpty()) {
            throw new InvalidDataException("Chỉ thẻ buổi (SESSION) mới nhập số buổi; các loại khác phải để trống!");
        }

        // 5. Giá niêm yết: số nguyên từ 1 đến 100.000.000 đồng (khớp chk_plan_price)
        Validator.requireNonEmpty(listPriceStr, "Giá niêm yết");
        long listPriceLong;
        try {
            listPriceLong = Long.parseLong(listPriceStr.trim());
        } catch (NumberFormatException e) {
            throw new InvalidDataException("Giá niêm yết phải là số nguyên (chỉ nhập chữ số, ví dụ 500000)!");
        }
        if (listPriceLong < PRICE_MIN || listPriceLong > PRICE_MAX) {
            throw new InvalidDataException("Giá niêm yết phải lớn hơn 0 và không vượt quá 100.000.000 đồng!");
        }

        // 6. Mức ưu đãi: số nguyên từ 0 đến 50% (khớp chk_plan_discount)
        int discountPercent = parseIntInRange(discountStr, "Mức ưu đãi", DISCOUNT_MIN, DISCOUNT_MAX, "%");

        // 7. Quyền lợi: tùy chọn, tối đa 255 ký tự (dùng chung Validator.validateNote)
        Validator.validateNote(benefits);
        String cleanBenefits = (benefits == null || benefits.trim().isEmpty()) ? null : benefits.trim();

        MembershipPlan plan = new MembershipPlan();
        plan.setPlanId(planId);
        plan.setPlanName(cleanName);
        plan.setCardType(cardType);
        plan.setDurationDays(durationDays);
        plan.setSessionCount(sessionCount);
        plan.setListPrice(listPriceLong);
        plan.setDiscountPercent(discountPercent);
        plan.setBenefits(cleanBenefits);
        plan.setOnSale(onSale);
        return plan;
    }

    private int parseIntInRange(String input, String fieldName, int min, int max, String unit)
            throws InvalidDataException {
        Validator.requireNonEmpty(input, fieldName);
        int value;
        try {
            value = Integer.parseInt(input.trim());
        } catch (NumberFormatException e) {
            throw new InvalidDataException(fieldName + " phải là số nguyên!");
        }
        if (value < min || value > max) {
            throw new InvalidDataException(fieldName + " phải từ " + min + " đến " + max + " " + unit + "!");
        }
        return value;
    }
}
