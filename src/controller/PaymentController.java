package controller;

import dao.CardDAO;
import dao.MemberDAO;
import dao.PaymentDAO;
import dao.PlanDAO;
import exception.InvalidDataException;
import model.Member;
import model.MembershipCard;
import model.MembershipPlan;
import model.Payment;
import util.DialogUtil;
import util.InvoiceWriter;
import util.SessionContext;
import util.Validator;

import java.awt.Component;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Bộ điều khiển cho màn hình Thanh toán (UC-24, UC-25, UC-27, UC-28).
 *
 * Việc ghi giao dịch KHÔNG nằm ở đây: thu tiền và hoàn tiền được ghi bên trong transaction
 * của CardController/CardDAO (đăng ký, gia hạn, hủy thẻ). Controller này chỉ lo phần XEM
 * giao dịch, tính tổng và lập hóa đơn ra màn hình/tệp.
 *
 * Phân quyền theo Bảng 1.5:
 *   - Hội viên: không được vào (panel ẩn, controller vẫn chặn lại).
 *   - Lễ tân: chỉ xem giao dịch TRONG NGÀY HÔM NAY. Controller tự ép khoảng ngày về hôm nay,
 *     không tin vào ô ngày mà panel gửi lên.
 *   - Quản lý: xem mọi ngày; ô ngày để trống nghĩa là không lọc theo ngày.
 *
 * Lớp này KHÔNG chứa SQL. Hàm trả về null (hoặc false) nghĩa là đã báo lỗi cho người dùng.
 */
public class PaymentController {

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final CardDAO cardDAO = new CardDAO();
    private final MemberDAO memberDAO = new MemberDAO();
    private final PlanDAO planDAO = new PlanDAO();

    // ------------------------------------------------------------------
    // Xem giao dịch (UC-28)
    // ------------------------------------------------------------------

    /**
     * Tìm giao dịch theo khoảng ngày, loại và hội viên.
     *
     * @param fromText      "dd/MM/yyyy" hoặc rỗng; bị BỎ QUA với Lễ tân (luôn là hôm nay)
     * @param toText        như trên
     * @param type          Payment.TYPE_PAYMENT, Payment.TYPE_REFUND; null hoặc khác là tất cả
     * @param memberKeyword mã, tên hoặc số điện thoại hội viên; rỗng là không lọc
     * @return danh sách giao dịch (có thể rỗng), hoặc null nếu bộ lọc sai và đã báo lỗi
     */
    public List<Payment> search(Component parent, String fromText, String toText,
                                String type, String memberKeyword) {
        try {
            requireStaff();

            LocalDate from;
            LocalDate to;
            if (SessionContext.isManager()) {
                from = parseOptionalDate(fromText, "Từ ngày");
                to = parseOptionalDate(toText, "Đến ngày");
                if (from != null && to != null && from.isAfter(to)) {
                    throw new InvalidDataException("\"Từ ngày\" không được sau \"Đến ngày\".");
                }
            } else {
                // Lễ tân: ép về hôm nay, dù panel có gửi gì lên (Bảng 1.5)
                from = LocalDate.now();
                to = LocalDate.now();
            }

            String keyword = (memberKeyword == null || memberKeyword.isBlank())
                    ? null : memberKeyword.trim();
            return paymentDAO.search(from, to, type, keyword);

        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, "Không thể tải giao dịch, vui lòng thử lại.");
        }
        return null;
    }

    /** Có được xem tổng thu, tổng hoàn, doanh thu thuần không: chỉ Quản lý (Bảng 3.12). */
    public boolean canViewTotals() {
        return SessionContext.isManager();
    }

    /** Tổng tiền THU (PAYMENT) trong danh sách đang hiển thị. */
    public double totalPaid(List<Payment> payments) {
        double sum = 0;
        for (Payment p : payments) {
            if (p.isPayment()) {
                sum += p.getAmount();
            }
        }
        return sum;
    }

    /** Tổng tiền HOÀN (REFUND) trong danh sách đang hiển thị. */
    public double totalRefund(List<Payment> payments) {
        double sum = 0;
        for (Payment p : payments) {
            if (p.isRefund()) {
                sum += p.getAmount();
            }
        }
        return sum;
    }

    /** Doanh thu thuần = tổng thu trừ tổng hoàn. */
    public double netRevenue(List<Payment> payments) {
        return totalPaid(payments) - totalRefund(payments);
    }

    /**
     * Nhãn "HV001 - Tên" cho cột Hội viên. Giao dịch chỉ lưu card_id nên đi vòng thẻ -> hội viên.
     */
    public String getMemberLabel(String cardId) {
        MembershipCard card = cardDAO.findById(cardId);
        if (card == null) {
            return "";
        }
        Member member = memberDAO.findById(card.getMemberId());
        return (member == null)
                ? card.getMemberId()
                : member.getMemberId() + " - " + member.getFullName();
    }

    // ------------------------------------------------------------------
    // Hóa đơn và phiếu hoàn tiền (UC-25)
    // ------------------------------------------------------------------

    /**
     * Các giao dịch của một thẻ (hóa đơn HD, và phiếu hoàn HT nếu thẻ đã hủy có hoàn tiền).
     * Dùng cho nút "Xem hóa đơn" ở màn hình Thẻ tập. KHÔNG giới hạn theo ngày: Lễ tân vẫn
     * phải xem được hóa đơn của thẻ vừa bán, còn quy tắc "chỉ trong ngày" của Bảng 1.5
     * áp cho danh sách giao dịch ở màn hình Thanh toán.
     */
    public List<Payment> findPaymentsOfCard(Component parent, String cardId) {
        try {
            requireStaff();
            return paymentDAO.findByCardId(cardId);
        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, "Không thể tải hóa đơn, vui lòng thử lại.");
        }
        return null;
    }

    /**
     * Nội dung hóa đơn/phiếu hoàn để hiện trên màn hình.
     *
     * InvoiceWriter chỉ có hàm ghi tệp, nên ta ghi tệp rồi đọc lại: nội dung trên màn hình
     * và trong tệp .txt luôn giống hệt nhau, không phải định dạng hai nơi.
     * (Hệ quả: mở hóa đơn cũng ghi lại hoadon/HDxxx.txt, InvoiceWriter vốn cho phép ghi đè.)
     *
     * @return văn bản hóa đơn, hoặc null nếu lỗi (đã báo người dùng)
     */
    public String previewReceipt(Component parent, Payment payment) {
        try {
            requireStaff();
            Path file = writeReceiptFile(payment);
            String text = Files.readString(file, StandardCharsets.UTF_8);
            return text.startsWith("\uFEFF") ? text.substring(1) : text; // bỏ BOM khi hiển thị
        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (IOException e) {
            DialogUtil.showError(parent, "Không đọc được tệp hóa đơn: " + e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, "Không thể lập hóa đơn, vui lòng thử lại.");
        }
        return null;
    }

    /**
     * Xuất hóa đơn/phiếu hoàn ra tệp .txt (UTF-8 có BOM) trong thư mục hoadon/.
     * Thành công thì báo đường dẫn tệp cho người dùng.
     *
     * @return true nếu đã ghi tệp
     */
    public boolean exportReceipt(Component parent, Payment payment) {
        try {
            requireStaff();
            Path file = writeReceiptFile(payment);
            DialogUtil.showInfo(parent, "Đã xuất " + payment.getReceiptCode() + " ra tệp:\n"
                    + file.toAbsolutePath());
            return true;
        } catch (InvalidDataException e) {
            DialogUtil.showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.showError(parent, "Không thể xuất hóa đơn, vui lòng thử lại.");
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Hàm hỗ trợ
    // ------------------------------------------------------------------

    /**
     * Gom đủ dữ liệu (thẻ, hội viên, gói) rồi gọi InvoiceWriter.
     * Giao dịch PAYMENT ghi hóa đơn; REFUND ghi phiếu hoàn kèm số hóa đơn gốc.
     */
    private Path writeReceiptFile(Payment payment) throws InvalidDataException {
        if (payment == null) {
            throw new InvalidDataException("Hãy chọn một giao dịch trước.");
        }
        MembershipCard card = cardDAO.findById(payment.getCardId());
        if (card == null) {
            throw new InvalidDataException("Không tìm thấy thẻ " + payment.getCardId() + ".");
        }
        Member member = memberDAO.findById(card.getMemberId());
        MembershipPlan plan = planDAO.findById(card.getPlanId());
        if (member == null || plan == null) {
            throw new InvalidDataException("Thiếu thông tin hội viên hoặc gói tập của thẻ "
                    + card.getCardId() + ".");
        }

        try {
            if (payment.isRefund()) {
                return InvoiceWriter.writeRefund(payment, member, card, plan,
                        findOriginReceiptCode(payment));
            }
            return InvoiceWriter.writeInvoice(payment, member, card, plan);
        } catch (RuntimeException e) {
            // InvoiceWriter ném RuntimeException("Không ghi được tệp hóa đơn: ..."), đã là tiếng Việt
            throw new InvalidDataException(e.getMessage());
        }
    }

    /**
     * Số hóa đơn gốc của phiếu hoàn. Cột origin_id lưu id số nguyên, còn phiếu in ra cần
     * mã HD001, nên tra trong các giao dịch của cùng thẻ (hóa đơn gốc luôn cùng thẻ).
     */
    private String findOriginReceiptCode(Payment refund) throws InvalidDataException {
        Integer originId = refund.getOriginId();
        if (originId != null) {
            for (Payment p : paymentDAO.findByCardId(refund.getCardId())) {
                if (p.getId() == originId) {
                    return p.getReceiptCode();
                }
            }
        }
        throw new InvalidDataException("Không tìm thấy hóa đơn gốc của phiếu " + refund.getReceiptCode() + ".");
    }

    /** Ô ngày để trống là hợp lệ (không lọc); có nhập thì phải đúng dd/MM/yyyy. */
    private LocalDate parseOptionalDate(String text, String fieldName) throws InvalidDataException {
        if (text == null || text.isBlank()) {
            return null;
        }
        return Validator.validateDate(text, fieldName);
    }

    /** Hội viên không được xem giao dịch của người khác (Bảng 1.5, màn hình ẩn với Hội viên). */
    private void requireStaff() throws InvalidDataException {
        if (SessionContext.isMember()) {
            throw new InvalidDataException("Bạn không có quyền thực hiện thao tác này.");
        }
    }
}
