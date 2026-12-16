package util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import model.Member;
import model.MembershipCard;
import model.MembershipPlan;
import model.Payment;

/**
 * Ghi hóa đơn (HD) và phiếu hoàn tiền (HT) ra tệp .txt, mã hóa UTF-8 CÓ BOM
 * để Notepad/Excel mở không lỗi font tiếng Việt. Nội dung theo mục 1.4.4 Chương 1.
 * Tệp lưu ở thư mục hoadon/ tại gốc dự án, tên theo số phiếu: HD001.txt, HT001.txt.
 */
public final class InvoiceWriter {

    private static final String OUTPUT_DIR = "hoadon";
    private static final String BOM = "\uFEFF";
    private static final String SEPARATOR = "=".repeat(48);
    private static final String LINE_BREAK = System.lineSeparator();

    private InvoiceWriter() {
        // Lớp tiện ích, không tạo đối tượng.
    }

    /** Ghi hóa đơn của một giao dịch thanh toán. @return đường dẫn tệp đã ghi. */
    public static Path writeInvoice(Payment payment, Member member, MembershipCard card, MembershipPlan plan) {
        requireAll(payment, member, card, plan);
        StringBuilder sb = new StringBuilder();
        appendTitle(sb, "HÓA ĐƠN " + payment.getReceiptCode());
        appendRow(sb, "Ngày giờ", payment.getPaidAt().format(UIConstants.DATETIME_SHORT_FORMAT));
        appendMemberAndCard(sb, member, card, plan);
        appendRow(sb, "Đã thanh toán", MoneyUtil.format(payment.getAmount()));
        appendRow(sb, "Hình thức", payment.getMethodName());
        sb.append(SEPARATOR).append(LINE_BREAK);
        return save(payment.getReceiptCode(), sb.toString());
    }

    /**
     * Ghi phiếu hoàn tiền: giống hóa đơn, thêm số hóa đơn gốc, lý do hủy và số tiền hoàn.
     * @return đường dẫn tệp đã ghi.
     */
    public static Path writeRefund(Payment payment, Member member, MembershipCard card,
                                   MembershipPlan plan, String originReceiptCode) {
        requireAll(payment, member, card, plan);
        StringBuilder sb = new StringBuilder();
        appendTitle(sb, "PHIẾU HOÀN TIỀN " + payment.getReceiptCode());
        appendRow(sb, "Ngày giờ", payment.getPaidAt().format(UIConstants.DATETIME_SHORT_FORMAT));
        appendMemberAndCard(sb, member, card, plan);
        appendRow(sb, "Hóa đơn gốc", originReceiptCode);
        appendRow(sb, "Lý do hủy", card.getCancelReason());
        appendRow(sb, "Số tiền hoàn", MoneyUtil.format(payment.getAmount()));
        appendRow(sb, "Hình thức hoàn", payment.getMethodName());
        sb.append(SEPARATOR).append(LINE_BREAK);
        return save(payment.getReceiptCode(), sb.toString());
    }

    // Phần giống nhau của hóa đơn và phiếu hoàn: hội viên, thẻ, giá niêm yết, ưu đãi.
    private static void appendMemberAndCard(StringBuilder sb, Member member, MembershipCard card,
                                            MembershipPlan plan) {
        appendRow(sb, "Hội viên", member.getMemberId() + " - " + member.getFullName());
        appendRow(sb, "Số điện thoại", member.getPhone());
        appendRow(sb, "Mã thẻ", card.getCardId());
        appendRow(sb, "Gói tập", plan.getPlanName());
        appendRow(sb, "Loại thẻ", card.getCardTypeName() + " (" + card.getCardType() + ")");
        appendRow(sb, "Hiệu lực", card.getStartDate().format(UIConstants.DATE_FORMAT)
                + " đến " + card.getEndDate().format(UIConstants.DATE_FORMAT));
        Integer sessions = card.getBoughtSessions();
        if (sessions != null && sessions > 0) { // chỉ thẻ buổi mới có số buổi
            appendRow(sb, "Số buổi", sessions + " buổi");
        }
        appendRow(sb, "Giá niêm yết", MoneyUtil.format(plan.getListPrice()));
        appendRow(sb, "Ưu đãi", plan.getDiscountPercent() + "%");
    }

    private static void appendTitle(StringBuilder sb, String title) {
        sb.append(SEPARATOR).append(LINE_BREAK);
        sb.append(title).append(LINE_BREAK);
        sb.append(SEPARATOR).append(LINE_BREAK);
    }

    private static void appendRow(StringBuilder sb, String label, String value) {
        sb.append(String.format("%-15s: %s", label, value)).append(LINE_BREAK);
    }

    private static void requireAll(Payment payment, Member member, MembershipCard card, MembershipPlan plan) {
        Objects.requireNonNull(payment, "payment không được null");
        Objects.requireNonNull(member, "member không được null");
        Objects.requireNonNull(card, "card không được null");
        Objects.requireNonNull(plan, "plan không được null");
    }

    // Ghi tệp: tự tạo hoadon/, ghi đè nếu xuất lại, BOM (\uFEFF) ghi trước tiên.
    private static Path save(String receiptCode, String content) {
        try {
            // Tên tệp lấy từ số phiếu: chỉ nhận chữ và số để không thoát ra khỏi thư mục hoadon/.
            if (receiptCode == null || !receiptCode.matches("[A-Za-z0-9]+")) {
                throw new IOException("số phiếu không hợp lệ: " + receiptCode);
            }
            Path dir = Path.of(OUTPUT_DIR);
            Files.createDirectories(dir);
            Path file = dir.resolve(receiptCode + ".txt");
            Files.writeString(file, BOM + content, StandardCharsets.UTF_8);
            return file;
        } catch (IOException e) {
            throw new RuntimeException("Không ghi được tệp hóa đơn: " + e.getMessage(), e);
        }
    }
}
