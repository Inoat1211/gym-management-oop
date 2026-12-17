package controller;

import dao.CardDAO;
import dao.MemberDAO;
import dao.CheckInDAO;
import dao.PaymentDAO;
import dao.PlanDAO;
import exception.InvalidDataException;
import model.CardFactory;
import model.Member;
import model.MembershipCard;
import model.MembershipPlan;
import model.Payment;
import model.RefundLongTermPolicy;
import model.RefundCoolingOffPolicy;
import model.RefundMonthlyPolicy;
import model.RefundNotStartedPolicy;
import model.RefundPolicy;
import model.RefundResult;
import model.RefundSessionPolicy;
import util.DialogUtil;
import util.MoneyUtil;
import util.SessionContext;

import java.awt.Component;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Bộ điều khiển cho màn hình Thẻ tập (UC-07 đăng ký, UC-08 gia hạn, UC-09 xem thẻ,
 * UC-10 tìm thẻ, UC-11 bảo lưu, UC-26 hủy thẻ kèm UC-27 hoàn tiền).
 *
 * Việc của lớp này:
 *   1. Kiểm tra vai trò (mục 1.4.9: bảo lưu và hủy thẻ chỉ dành cho Quản lý).
 *   2. Áp các quy tắc nghiệp vụ mà DAO không lo, ví dụ ngày bắt đầu của thẻ gia hạn.
 *   3. Dựng đối tượng thẻ qua CardFactory và dựng phiếu thu, rồi gọi DAO ghi dữ liệu.
 *   4. CHỌN chính sách hoàn tiền trong năm chính sách A đến E.
 *   5. BẮT ngoại lệ và đổi thành thông báo tiếng Việt qua DialogUtil.
 *
 * Lớp này KHÔNG chứa SQL (SQL nằm hết ở package dao) và không tự tính giá bán hay
 * ngày hết hạn (những thứ đó do CardFactory tính từ gói tập).
 */
public class CardController {

    /** Cửa sổ đếm lượt đến tập khi gợi ý đổi gói, theo mục 1.4.5. */
    public static final int SUGGEST_WINDOW_DAYS = 30;

    private final CardDAO cardDAO = new CardDAO();
    private final PlanDAO planDAO = new PlanDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final CheckInDAO checkInDAO = new CheckInDAO();
    private final MemberDAO memberDAO = new MemberDAO();

    /**
     * Năm chính sách hoàn tiền xếp ĐÚNG thứ tự A, B, C, D, E.
     * Mục 1.4.7: "xét các trường hợp theo thứ tự từ A đến E và dừng ở trường hợp đầu tiên
     * thỏa mãn", nên thứ tự của danh sách này chính là thứ tự xét. Đừng đổi chỗ.
     */
    private final List<RefundPolicy> refundPolicies = List.of(
            new RefundNotStartedPolicy(),   // A
            new RefundCoolingOffPolicy(),   // B
            new RefundSessionPolicy(),      // C
            new RefundMonthlyPolicy(),      // D
            new RefundLongTermPolicy());    // E

    /** Mã trường hợp của Bảng 1.4, xếp cùng thứ tự với refundPolicies ở trên. */
    private static final String[] CASE_CODES = {"A", "B", "C", "D", "E"};

    /** Câu giải thích từng trường hợp, để hộp thoại hủy thẻ cho Quản lý biết vì sao ra số tiền đó. */
    private static final String[] CASE_RULES = {
            "Thẻ chưa đến ngày bắt đầu nên được hoàn 100% giá bán.",
            "Hủy trong 3 ngày kể từ ngày thanh toán và thẻ chưa có lượt tập nào "
                    + "nên được hoàn 100% giá bán.",
            "Thẻ buổi: hoàn theo số buổi còn lại, mỗi buổi tính bằng giá bán chia số buổi đã mua.",
            "Thẻ tháng đã bắt đầu sử dụng nên không được hoàn tiền.",
            "Thẻ năm và thẻ VIP: hoàn theo số ngày còn lại, trừ 20% phí xử lý."};

    // ------------------------------------------------------------------
    // Xem và tìm thẻ (UC-09, UC-10)
    // ------------------------------------------------------------------

    /** Mọi thẻ của một hội viên, thẻ mới nhất lên đầu. */
    public List<MembershipCard> findByMemberId(Component parent, String memberId) {
        try {
            return cardDAO.findByMemberId(memberId);
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return new ArrayList<>();
        }
    }

    /** Một thẻ theo mã; không có thì trả về null. */
    public MembershipCard findById(Component parent, String cardId) {
        try {
            return cardDAO.findById(cardId);
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return null;
        }
    }

    /**
     * Tìm thẻ theo từ khóa, loại thẻ và trạng thái; tham số nào để trống thì không lọc.
     * Dùng cho hai hộp lọc cbFilterType và cbFilterStatus của CardPanel.
     */
    public List<MembershipCard> search(Component parent, String keyword,
                                       String cardType, String statusFilter) {
        try {
            return cardDAO.search(keyword, cardType, statusFilter);
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Tìm hội viên theo SỐ ĐIỆN THOẠI, cho ô txtMemberPhone và nút btnFindMember của
     * CardPanel (Bảng 3.13). Không tìm thấy thì báo lỗi và trả về null.
     *
     * Phải tìm theo hội viên chứ không tìm theo thẻ, vì hội viên vừa đăng ký hồ sơ xong
     * thì chưa có thẻ nào mà vẫn phải bán được thẻ đầu tiên cho họ (luồng A4.1 của UC-07).
     */
    public Member findMemberByPhone(Component parent, String phone) {
        try {
            if (phone == null || phone.isBlank()) {
                throw new InvalidDataException("Hãy nhập số điện thoại của hội viên.");
            }
            String key = phone.trim();
            // Số điện thoại là duy nhất nên tìm ra nhiều nhất một hội viên.
            for (Member m : memberDAO.search(key)) {
                if (key.equals(m.getPhone())) {
                    return m;
                }
            }
            DialogUtil.showError(parent, "Không tìm thấy hội viên có số điện thoại " + key + ".");
        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
        }
        return null;
    }

    /** Các gói đang bán, để hộp thoại đăng ký hiển thị bảng giá cho lễ tân chọn. */
    public List<MembershipPlan> findPlansOnSale(Component parent) {
        try {
            return planDAO.findOnSale();
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, e.getMessage());
            return new ArrayList<>();
        }
    }

    // ------------------------------------------------------------------
    // Đăng ký thẻ (UC-07)
    // ------------------------------------------------------------------

    /**
     * Bán một thẻ mới kèm thanh toán. Thẻ và giao dịch được ghi trong cùng một giao dịch
     * cơ sở dữ liệu, do CardDAO lo (mục 1.4.5).
     *
     * Không kiểm tra lại gói còn bán, ngày bắt đầu hay số buổi ở đây, vì
     * CardFactory.createNewCard đã kiểm đủ và ném InvalidDataException với thông báo rõ ràng.
     *
     * @return thẻ vừa bán, để panel mở hóa đơn ngay; trả về null nếu thất bại
     */
    public MembershipCard registerCard(Component parent, String memberId, MembershipPlan plan,
                                       LocalDate startDate, String method) {
        try {
            requireStaff();
            if (memberId == null || memberId.isBlank()) {
                throw new InvalidDataException("Chưa chọn hội viên.");
            }
            if (method == null || method.isBlank()) {
                throw new InvalidDataException("Chưa chọn hình thức thanh toán.");
            }

            String cardId = cardDAO.generateNextCardId();
            MembershipCard card = CardFactory.createNewCard(cardId, memberId, plan, startDate);

            String receiptCode = paymentDAO.generateNextReceiptCode(Payment.TYPE_PAYMENT);
            Payment payment = new Payment(receiptCode, cardId, card.getPrice(), method,
                    "Thanh toán đăng ký thẻ");

            cardDAO.registerCardWithPayment(card, payment);

            DialogUtil.showInfo(parent, "Đã bán thẻ " + cardId + " cho hội viên " + memberId
                    + ". Số tiền: " + MoneyUtil.format(card.getPrice()) + " đồng."
                    + " Số hóa đơn: " + receiptCode + ".");
            return card;

        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, "Không thể ghi dữ liệu, vui lòng thử lại.");
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Gia hạn thẻ (UC-08)
    // ------------------------------------------------------------------

    /**
     * Gia hạn bằng cách tạo một thẻ MỚI nối tiếp, thẻ cũ giữ nguyên để lưu lịch sử
     * và doanh thu từng lần mua (mục 1.4.5).
     *
     * Hai quy tắc nghiệp vụ nằm ở đây vì DAO không biết chúng:
     *   - Ngày bắt đầu của thẻ mới, tính ở hàm countRenewStartDate bên dưới.
     *   - Cộng dồn buổi dư của thẻ buổi còn hạn sang thẻ mới.
     *
     * @param newPlan gói cho thẻ mới; mặc định là gói cũ, nếu gói cũ ngừng bán thì lễ tân
     *                chọn gói khác CÙNG LOẠI THẺ
     * @return thẻ mới vừa tạo, hoặc null nếu thất bại
     */
    public MembershipCard renewCard(Component parent, MembershipCard oldCard,
                                    MembershipPlan newPlan, String method) {
        try {
            requireStaff();
            if (oldCard == null) {
                throw new InvalidDataException("Chưa chọn thẻ cần gia hạn.");
            }
            if (newPlan == null) {
                throw new InvalidDataException("Chưa chọn gói tập.");
            }
            if (method == null || method.isBlank()) {
                throw new InvalidDataException("Chưa chọn hình thức thanh toán.");
            }
            // Mục 1.4.5: thẻ mới phải cùng loại thẻ với thẻ cũ. Muốn đổi loại thẻ thì
            // làm như mua thẻ mới (UC-07), không đi đường gia hạn.
            if (!oldCard.getCardType().equals(newPlan.getCardType())) {
                throw new InvalidDataException(
                        "Gói gia hạn phải cùng loại thẻ với thẻ cũ. Muốn đổi sang loại thẻ khác "
                                + "thì hãy đăng ký một thẻ mới.");
            }

            LocalDate today = LocalDate.now();
            LocalDate startDate = countRenewStartDate(oldCard, today);

            String newCardId = cardDAO.generateNextCardId();
            MembershipCard newCard = CardFactory.createNewCard(
                    newCardId, oldCard.getMemberId(), newPlan, startDate);

            // Mục 1.4.5: thẻ buổi CÒN HẠN và còn buổi dư thì buổi dư được cộng sang thẻ mới.
            // Thẻ buổi đã hết hạn thì buổi dư bị hủy, nên không cộng gì.
            int carried = countCarriedSessions(oldCard, today);
            if (carried > 0) {
                newCard.setRemainingSessions(newCard.getRemainingSessions() + carried);
            }

            String receiptCode = paymentDAO.generateNextReceiptCode(Payment.TYPE_PAYMENT);
            Payment payment = new Payment(receiptCode, newCardId, newCard.getPrice(), method,
                    "Thanh toán gia hạn thẻ " + oldCard.getCardId());

            cardDAO.renewCard(oldCard, newCard, payment);

            String msg = "Đã gia hạn thành thẻ " + newCardId
                    + ", hiệu lực từ " + startDate + " đến " + newCard.getEndDate() + ".";
            if (carried > 0) {
                msg += " Đã chuyển " + carried + " buổi dư của thẻ cũ sang thẻ mới.";
            }
            DialogUtil.showInfo(parent, msg);
            return newCard;

        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, "Không thể ghi dữ liệu, vui lòng thử lại.");
        }
        return null;
    }

    /**
     * Ngày bắt đầu của thẻ gia hạn, theo đúng ba trường hợp của mục 1.4.5:
     *   - Thẻ buổi: LUÔN bắt đầu từ ngày gia hạn, vì buổi tập nay thuộc về thẻ mới.
     *   - Thẻ tháng, năm, VIP còn hạn: bắt đầu vào ngày kế tiếp của ngày hết hạn cũ,
     *     để hội viên không mất những ngày đã trả tiền.
     *   - Thẻ đã hết hạn: bắt đầu từ ngày gia hạn.
     */
    public LocalDate countRenewStartDate(MembershipCard oldCard, LocalDate today) {
        if (MembershipCard.TYPE_SESSION.equals(oldCard.getCardType())) {
            return today;
        }
        boolean stillValid = !oldCard.getEndDate().isBefore(today);
        return stillValid ? oldCard.getEndDate().plusDays(1) : today;
    }

    /** Số buổi dư được chuyển sang thẻ mới; 0 nếu không phải thẻ buổi hoặc thẻ đã hết hạn. */
    private int countCarriedSessions(MembershipCard oldCard, LocalDate today) {
        if (!MembershipCard.TYPE_SESSION.equals(oldCard.getCardType())) {
            return 0;
        }
        if (oldCard.getEndDate().isBefore(today)) {
            return 0;   // thẻ buổi hết hạn: buổi dư bị hủy
        }
        Integer left = oldCard.getRemainingSessions();
        return (left == null || left < 0) ? 0 : left;
    }

    // ------------------------------------------------------------------
    // Gợi ý gói phù hợp hơn khi gia hạn thẻ buổi (mục 1.4.5)
    // ------------------------------------------------------------------

    /**
     * Câu gợi ý đổi sang gói một tháng, hiển thị trong hộp thoại gia hạn thẻ buổi.
     * Trả về null khi không có gì để gợi ý; lúc đó hộp thoại không hiện dòng nào.
     *
     * Quy tắc ở mục 1.4.5: đếm số lượt đến tập trong 30 ngày gần nhất; nếu số lượt đó
     * nhân giá bán gói một ngày LỚN HƠN giá bán gói một tháng thì gợi ý chuyển gói,
     * kèm số tiền chênh lệch. Không gợi ý khi gói một tháng đã ngừng bán, hoặc khi
     * hội viên chưa có lượt nào trong 30 ngày.
     *
     * Gợi ý chỉ là thông báo: hệ thống không tự đổi gói, hội viên vẫn tự quyết định.
     */
    public String suggestBetterPlan(MembershipCard oldCard) {
        try {
            if (oldCard == null || !MembershipCard.TYPE_SESSION.equals(oldCard.getCardType())) {
                return null;
            }

            int visits = checkInDAO.countVisitsInLastDays(oldCard.getMemberId(), SUGGEST_WINDOW_DAYS);
            if (visits <= 0) {
                return null;   // chưa đi tập buổi nào thì không có cơ sở để gợi ý
            }

            MembershipPlan oneDay = null;
            MembershipPlan oneMonth = null;
            for (MembershipPlan plan : planDAO.findOnSale()) {
                // Gói một ngày: thẻ buổi, thời hạn 1 ngày, 1 buổi.
                if (MembershipCard.TYPE_SESSION.equals(plan.getCardType())
                        && plan.getDurationDays() == 1
                        && plan.getSessionCount() != null && plan.getSessionCount() == 1) {
                    oneDay = plan;
                }
                // Gói một tháng: thẻ tháng, thời hạn 30 ngày.
                if (MembershipCard.TYPE_MONTHLY.equals(plan.getCardType())
                        && plan.getDurationDays() == 30) {
                    oneMonth = plan;
                }
            }
            if (oneDay == null || oneMonth == null) {
                return null;   // thiếu một trong hai gói mốc thì không so sánh được
            }

            double spendIfDaily = visits * oneDay.getSellingPrice();
            if (spendIfDaily <= oneMonth.getSellingPrice()) {
                return null;
            }

            double difference = spendIfDaily - oneMonth.getSellingPrice();
            return "Hội viên đã tập " + visits + " lượt trong " + SUGGEST_WINDOW_DAYS + " ngày qua."
                    + " Mua lẻ từng buổi hết khoảng " + MoneyUtil.format(spendIfDaily)
                    + " đồng, trong khi gói \"" + oneMonth.getPlanName() + "\" chỉ "
                    + MoneyUtil.format(oneMonth.getSellingPrice()) + " đồng,"
                    + " tiết kiệm khoảng " + MoneyUtil.format(difference) + " đồng.";

        } catch (RuntimeException e) {
            // Gợi ý chỉ là thông tin thêm; lỗi ở đây không được chặn việc gia hạn.
            System.err.println("[CardController] Không dựng được gợi ý gói: " + e.getMessage());
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Bảo lưu thẻ (UC-11)
    // ------------------------------------------------------------------

    /**
     * Cộng thêm số ngày bảo lưu vào ngày hết hạn của thẻ (mục 1.4.6). Chỉ Quản lý được làm.
     *
     * Các quy tắc "chỉ thẻ năm và thẻ VIP", "thẻ chưa hủy, chưa hết hạn", "tối thiểu 1 ngày"
     * và "không vượt hạn mức còn lại" đều do chính đối tượng thẻ kiểm trong freezeCard(days),
     * nên ở đây không kiểm lại — đó là tính đóng gói, phép kiểm không bao giờ bị bỏ sót.
     */
    public boolean freezeCard(Component parent, MembershipCard card, int days) {
        if (card == null) {
            DialogUtil.showError(parent, "Chưa chọn thẻ cần bảo lưu.");
            return false;
        }

        // Nhớ lại để trả về nếu ghi xuống cơ sở dữ liệu thất bại: freezeCard() đã sửa
        // đối tượng trong bộ nhớ rồi, mà rollback của CSDL không hoàn tác được chỗ đó.
        LocalDate endDateBefore = card.getEndDate();
        int frozenBefore = card.getFrozenDaysUsed();

        try {
            requireManager();
            card.freezeCard(days);
            cardDAO.updateFreeze(card);

            DialogUtil.showInfo(parent, "Đã bảo lưu thẻ " + card.getCardId() + " thêm " + days
                    + " ngày. Ngày hết hạn mới: " + card.getEndDate()
                    + ". Tổng số ngày đã bảo lưu: " + card.getFrozenDaysUsed() + ".");
            return true;

        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            // Trả đối tượng trong bộ nhớ về như cũ bằng setter sẵn có, vì freezeCard()
            // đã cộng ngày vào thẻ trước khi câu lệnh ghi thất bại.
            card.setEndDate(endDateBefore);
            card.setFrozenDaysUsed(frozenBefore);
            DialogUtil.showError(parent, "Không thể ghi dữ liệu, vui lòng thử lại.");
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Hủy thẻ và hoàn tiền (UC-26, UC-27)
    // ------------------------------------------------------------------

    /**
     * Tính TRƯỚC số tiền hoàn để hộp thoại hủy thẻ hiện ngay khi vừa mở, trước lúc Quản lý
     * bấm xác nhận (bước 8 của UC-26). Hàm này KHÔNG ghi gì xuống cơ sở dữ liệu.
     *
     * Cách chọn chính sách đúng mục 1.4.7: duyệt năm chính sách theo thứ tự A đến E,
     * gặp chính sách đầu tiên có isApplicable() trả về true thì dùng nó rồi dừng.
     *
     * @return kết quả tính, luôn khác null; refundAmount có thể bằng 0 (trường hợp D)
     */
    public RefundResult calculateRefund(MembershipCard card, LocalDate today) {
        boolean hasCheckedIn = checkInDAO.hasAnyCheckIn(card.getCardId());
        LocalDate paidDate = findPaidDate(card.getCardId());

        for (int i = 0; i < refundPolicies.size(); i++) {
            RefundPolicy policy = refundPolicies.get(i);
            if (policy.isApplicable(card, today, hasCheckedIn, paidDate)) {
                long amount = policy.calculateRefund(card, today, hasCheckedIn, paidDate);
                return new RefundResult(card.getCardId(), amount,
                        CASE_CODES[i], CASE_RULES[i], null);
            }
        }
        // Năm trường hợp đã phủ hết bốn loại thẻ nên không bao giờ tới đây;
        // để phòng xa, coi như không hoàn tiền thay vì ném lỗi giữa chừng.
        return new RefundResult(card.getCardId(), 0, "D",
                "Không xác định được trường hợp hoàn tiền nên không hoàn.", null);
    }

    /**
     * Hủy thẻ: đánh dấu đã hủy và ghi phiếu hoàn tiền nếu số tiền hoàn lớn hơn 0,
     * tất cả trong một giao dịch cơ sở dữ liệu do CardDAO lo. Chỉ Quản lý được làm.
     *
     * Số tiền hoàn được tính lại ngay trước khi ghi, bằng chính hàm calculateRefund mà
     * hộp thoại đã dùng để hiển thị, nên con số ghi xuống luôn khớp con số Quản lý nhìn thấy.
     *
     * @return kết quả hủy kèm mã phiếu hoàn (nếu có), hoặc null nếu thất bại
     */
    public RefundResult cancelCard(Component parent, MembershipCard card,
                                   String reason, String refundMethod) {
        try {
            requireManager();
            if (card == null) {
                throw new InvalidDataException("Chưa chọn thẻ cần hủy.");
            }

            LocalDate today = LocalDate.now();
            RefundResult refund = calculateRefund(card, today);

            cardDAO.cancelCardWithRefund(card.getCardId(), reason, refundMethod, today, refund);

            String msg = "Đã hủy thẻ " + card.getCardId() + " (trường hợp "
                    + refund.getAppliedCase() + ").";
            if (refund.hasRefund()) {
                msg += " Hoàn " + MoneyUtil.format(refund.getRefundAmount()) + " đồng,"
                        + " số phiếu " + refund.getRefundReceiptCode() + ".";
            } else {
                msg += " Không hoàn tiền.";
            }
            DialogUtil.showInfo(parent, msg);
            return refund;

        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, "Không thể ghi dữ liệu, vui lòng thử lại.");
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Hàm hỗ trợ
    // ------------------------------------------------------------------

    /**
     * Ngày thanh toán của thẻ, lấy từ hóa đơn gốc. Trường hợp B của Bảng 1.4 cần nó để
     * biết việc hủy có nằm trong 3 ngày kể từ ngày thanh toán hay không.
     * Không tìm thấy hóa đơn thì trả về null, khi đó chính sách B tự coi là không áp dụng.
     */
    private LocalDate findPaidDate(String cardId) {
        for (Payment p : paymentDAO.findByCardId(cardId)) {
            if (Payment.TYPE_PAYMENT.equals(p.getType())) {
                return p.getPaidAt().toLocalDate();
            }
        }
        return null;
    }

    /** Hội viên không được bán, gia hạn hay thao tác trên thẻ (Bảng 1.5). */
    private void requireStaff() throws InvalidDataException {
        if (SessionContext.isMember()) {
            throw new InvalidDataException("Bạn không có quyền thực hiện thao tác này.");
        }
    }

    /** Bảo lưu thẻ và hủy thẻ chỉ dành cho Quản lý, Lễ tân cũng không được (Bảng 1.5). */
    private void requireManager() throws InvalidDataException {
        if (!SessionContext.isManager()) {
            throw new InvalidDataException(
                    "Chỉ Quản lý mới được thực hiện thao tác này.");
        }
    }
}
