package controller;

import dao.CardDAO;
import dao.CheckInDAO;
import dao.MemberDAO;
import dao.PaymentDAO;
import exception.DuplicateDataException;
import exception.InvalidDataException;
import java.awt.Component;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import model.CheckInLog;
import model.Member;
import model.MembershipCard;
import model.Payment;
import util.DialogUtil;
import util.SessionContext;
import util.Validator;

/**
 * Bộ điều khiển của mảng Hội viên: màn hình quản lý hội viên (UC-01 đến UC-06)
 * và màn hình tra cứu của hội viên (UC-29).
 *
 * Mỗi hàm làm 4 bước:
 *   1. Kiểm tra vai trò (Bảng 1.5).
 *   2. Kiểm tra dữ liệu nhập bằng Validator (không tự viết lại phép kiểm tra).
 *   3. Gọi DAO.
 *   4. Bắt ngoại lệ và báo người dùng bằng DialogUtil.showError().
 *
 * Lớp này KHÔNG có câu lệnh SQL nào (SQL nằm hết ở package dao).
 * Hàm thao tác trả về true/false: true là thành công để panel gọi refreshData().
 */
public class MemberController {

    /** Thông báo chung khi tra cứu sai, cố ý không nói trường nào sai (mục 1.5.7). */
    private static final String LOOKUP_FAIL_MESSAGE = "Thông tin không chính xác.";

    private final MemberDAO memberDAO = new MemberDAO();
    private final CardDAO cardDAO = new CardDAO();
    private final CheckInDAO checkInDAO = new CheckInDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();

    // ==================================================================
    // PHẦN 1. Màn hình quản lý hội viên (MemberPanel)
    // ==================================================================

    /**
     * Tìm hội viên theo tên hoặc số điện thoại (UC-04).
     * Từ khóa rỗng thì MemberDAO trả về toàn bộ danh sách (UC-05).
     */
    public List<Member> searchMembers(Component parent, String keyword) {
        try {
            String normalized = (keyword == null) ? "" : keyword.trim();
            return memberDAO.search(normalized);
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return new ArrayList<>();
        }
    }

    /** Thêm hội viên mới (UC-01). Trả về true nếu lưu được. */
    public boolean addMember(Component parent, String fullName, String phone, String dobText,
                             String gender, String heightText, String weightText, String email) {
        try {
            requireStaff();
            Member member = buildMember(fullName, phone, dobText, gender, heightText, weightText, email);

            // MemberDAO.insert tự kiểm tra trùng số điện thoại và tự sinh mã HV.
            memberDAO.insert(member);

            DialogUtil.showInfo(parent, "Thêm hội viên thành công. Mã hội viên: " + member.getMemberId());
            return true;
        } catch (InvalidDataException | DuplicateDataException | RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return false;
        }
    }

    /** Sửa thông tin hội viên đang chọn (UC-02). Mã hội viên không cho sửa. */
    public boolean updateMember(Component parent, String memberId, String fullName, String phone,
                                String dobText, String gender, String heightText,
                                String weightText, String email) {
        try {
            requireStaff();
            if (memberId == null || memberId.isBlank()) {
                throw new InvalidDataException("Hãy chọn một hội viên trong bảng trước khi sửa.");
            }
            Member member = buildMember(fullName, phone, dobText, gender, heightText, weightText, email);
            member.setMemberId(memberId.trim());

            // MemberDAO.update gọi isPhoneExists(phone, memberId), tức là loại trừ chính
            // hội viên đang sửa, nên giữ nguyên số cũ sẽ không bị báo trùng với chính mình.
            memberDAO.update(member);

            DialogUtil.showInfo(parent, "Cập nhật hội viên " + memberId + " thành công.");
            return true;
        } catch (InvalidDataException | DuplicateDataException | RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return false;
        }
    }

    /** Xóa hội viên (UC-03). Chỉ Quản lý, và chỉ khi hội viên chưa từng mua thẻ. */
    public boolean deleteMember(Component parent, String memberId) {
        try {
            requireManager();
            if (memberId == null || memberId.isBlank()) {
                throw new InvalidDataException("Hãy chọn một hội viên trong bảng trước khi xóa.");
            }
            if (!DialogUtil.showConfirm(parent, "Bạn có chắc muốn xóa hội viên " + memberId + "?")) {
                return false;
            }

            // MemberDAO.delete gọi hasAnyCard() trước khi xóa; hội viên đã từng có thẻ
            // thì ném InvalidDataException để giữ dữ liệu thẻ và hóa đơn (mục 1.4.1).
            memberDAO.delete(memberId.trim());

            DialogUtil.showInfo(parent, "Đã xóa hội viên " + memberId + ".");
            return true;
        } catch (InvalidDataException | RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return false;
        }
    }

    // ==================================================================
    // PHẦN 2. Màn hình tra cứu của hội viên (MemberLookupPanel, UC-29)
    // ==================================================================

    /**
     * Xác minh hội viên bằng số điện thoại cộng ngày sinh.
     *
     * Sai định dạng thì Validator báo rõ ô nào sai (luồng E5.1).
     * Đúng định dạng nhưng không khớp hồ sơ thì chỉ báo chung "Thông tin không chính xác"
     * (luồng E6.1), không cho biết số điện thoại có tồn tại hay không, để người khác
     * không dò được thông tin của hội viên khác (mục 1.5.7).
     *
     * @return hội viên đã xác minh, hoặc null nếu không xác minh được
     */
    public Member verifyMember(Component parent, String phone, String dobText) {
        try {
            Validator.validatePhone(phone);
            LocalDate dob = Validator.validateDate(dobText, "Ngày sinh");

            // search() tìm kiểu "chứa", nên phải so lại cho khớp ĐÚNG số điện thoại và ngày sinh.
            String cleanPhone = phone.trim();
            for (Member m : memberDAO.search(cleanPhone)) {
                if (cleanPhone.equals(m.getPhone()) && Objects.equals(m.getDob(), dob)) {
                    return m;
                }
            }
            throw new InvalidDataException(LOOKUP_FAIL_MESSAGE);
        } catch (InvalidDataException | RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return null;
        }
    }

    /** Các thẻ của hội viên (lấy qua CardDAO). */
    public List<MembershipCard> getMemberCards(Component parent, String memberId) {
        try {
            return cardDAO.findByMemberId(memberId);
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Lịch sử đến tập của hội viên. Truyền ngày = null để không lọc theo ngày,
     * và truyền mã hội viên làm từ khóa (CheckInDAO so khớp đúng member_id).
     */
    public List<CheckInLog> getMemberVisits(Component parent, String memberId) {
        try {
            return checkInDAO.searchLogs(null, memberId);
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return new ArrayList<>();
        }
    }

    /** Hóa đơn và phiếu hoàn tiền của hội viên: gom giao dịch của từng thẻ. */
    public List<Payment> getMemberPayments(Component parent, List<MembershipCard> cards) {
        List<Payment> result = new ArrayList<>();
        if (cards == null) {
            return result;
        }
        try {
            for (MembershipCard card : cards) {
                result.addAll(paymentDAO.findByCardId(card.getCardId()));
            }
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
        }
        return result;
    }

    // ==================================================================
    // Hàm phụ dùng nội bộ
    // ==================================================================

    /**
     * Kiểm tra từng ô theo Bảng 1.7 bằng Validator, rồi dựng đối tượng Member.
     * Dùng chung cho cả Thêm và Sửa để không viết lặp.
     */
    private Member buildMember(String fullName, String phone, String dobText, String gender,
                               String heightText, String weightText, String email)
            throws InvalidDataException {
        Validator.validateFullName(fullName);
        Validator.validatePhone(phone);
        LocalDate dob = Validator.validateDate(dobText, "Ngày sinh");
        Validator.validateAge(dob);
        Validator.requireNonEmpty(gender, "Giới tính");
        if (!"Nam".equals(gender) && !"Nữ".equals(gender)) {
            throw new InvalidDataException("Giới tính chỉ nhận Nam hoặc Nữ.");
        }
        double height = Validator.validateHeight(heightText);
        double weight = Validator.validateWeight(weightText);
        Validator.validateEmail(email);

        String cleanPhone = phone.trim();
        String cleanEmail = (email == null || email.isBlank()) ? null : email.trim();
        return new Member(fullName.trim(), cleanPhone, dob, gender, height, weight, cleanEmail);
    }

    /**
     * Thêm, sửa: Lễ tân hoặc Quản lý (Bảng 1.5).
     * Vẫn kiểm tra ở đây dù giao diện đã khóa nút, vì quy tắc phân quyền
     * không được chỉ nằm ở giao diện (mục 1.4.9).
     */
    private void requireStaff() throws InvalidDataException {
        if (SessionContext.isMember()) {
            throw new InvalidDataException("Vai trò Hội viên không được thay đổi dữ liệu hội viên.");
        }
    }

    /** Xóa: chỉ Quản lý (Bảng 1.5, mục 1.4.9). */
    private void requireManager() throws InvalidDataException {
        if (!SessionContext.isManager()) {
            throw new InvalidDataException("Chỉ Quản lý mới được xóa hội viên.");
        }
    }
}
