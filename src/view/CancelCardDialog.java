package view;

import controller.CardController;
import model.MembershipCard;
import model.Payment;
import model.RefundResult;
import util.DialogUtil;
import util.MoneyUtil;
import util.UIConstants;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.time.LocalDate;

/**
 * Hộp thoại hủy thẻ kèm hoàn tiền (UC-26, UC-27).
 *
 * Theo mục 3.5 của Chương 3, hộp thoại này phải hiển thị thông tin thẻ, ô nhập lý do
 * bắt buộc, nhãn nêu trường hợp A đến E đang áp dụng và số tiền hoàn TÍNH NGAY KHI
 * HỘP THOẠI MỞ; nếu số tiền hoàn bằng 0 thì hiện cảnh báo và hỏi xác nhận thêm một lần.
 *
 * Số tiền hoàn được tính ở bước 8 của UC-26, tức là TRƯỚC khi Quản lý bấm xác nhận,
 * nên hàm dựng gọi controller.calculateRefund(...) ngay. Hàm đó chỉ tính chứ không ghi
 * gì xuống cơ sở dữ liệu; việc ghi chỉ xảy ra ở bước 10 khi bấm "Xác nhận hủy".
 */
public class CancelCardDialog extends JDialog {

    // Bốn hình thức hoàn tiền, cùng danh sách với hình thức thanh toán ở mục 1.4.4.
    private static final String[] METHOD_LABELS = {
            "Tiền mặt", "Chuyển khoản", "Quẹt thẻ ngân hàng", "Ví điện tử"};
    private static final String[] METHOD_CODES = {
            Payment.METHOD_CASH, Payment.METHOD_TRANSFER,
            Payment.METHOD_CARD, Payment.METHOD_EWALLET};

    private final CardController controller;
    private final MembershipCard card;
    private final RefundResult preview;   // kết quả tính trước, để hiển thị

    private JTextField txtReason;
    private JComboBox<String> cbRefundMethod;

    /** true khi thẻ đã thực sự bị hủy, để CardPanel biết mà làm mới bảng. */
    private boolean cancelled;

    public CancelCardDialog(Frame owner, CardController controller, MembershipCard card) {
        super(owner, "Hủy thẻ " + card.getCardId(), true);
        this.controller = controller;
        this.card = card;
        this.preview = controller.calculateRefund(card, LocalDate.now());

        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        add(buildInfo(), BorderLayout.NORTH);
        add(buildForm(), BorderLayout.CENTER);
        add(buildButtons(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(owner);
    }

    public boolean isCancelled() {
        return cancelled;
    }

    // ------------------------------------------------------------------
    // Dựng giao diện
    // ------------------------------------------------------------------

    private JPanel buildInfo() {
        JPanel info = new JPanel(new GridLayout(0, 1, 0, 4));
        info.setBorder(BorderFactory.createTitledBorder("Thông tin thẻ"));

        info.add(line("Mã thẻ: " + card.getCardId()
                + "    Loại thẻ: " + card.getCardTypeName()));
        info.add(line("Hiệu lực: " + card.getStartDate().format(UIConstants.DATE_FORMAT)
                + " đến " + card.getEndDate().format(UIConstants.DATE_FORMAT)
                + "    Trạng thái: " + card.getStatus(LocalDate.now())));
        info.add(line("Giá bán: " + MoneyUtil.format(card.getPrice()) + " đồng"));
        return info;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.setOpaque(false);

        // Nhãn nêu trường hợp A đến E và lý do, để Quản lý biết vì sao ra con số đó.
        JLabel lblCase = line("Trường hợp " + preview.getAppliedCase()
                + ": " + preview.getRuleDescription());
        form.add(lblCase);

        JLabel lblAmount = new JLabel("Số tiền hoàn: "
                + MoneyUtil.format(preview.getRefundAmount()) + " đồng");
        lblAmount.setFont(UIConstants.FONT_TITLE);
        lblAmount.setForeground(preview.hasRefund()
                ? UIConstants.COLOR_STATUS_OK : UIConstants.COLOR_STATUS_ERROR);
        form.add(lblAmount);

        if (!preview.hasRefund()) {
            // Mục 1.4.7 và luồng A8.1 của UC-26: hoàn 0 đồng thì vẫn hủy được,
            // nhưng phải cảnh báo rõ trước khi Quản lý xác nhận.
            JLabel warn = line("Cảnh báo: thẻ này KHÔNG được hoàn tiền. "
                    + "Thẻ vẫn bị hủy nếu bạn xác nhận.");
            warn.setForeground(UIConstants.COLOR_STATUS_ERROR);
            form.add(warn);
        }

        JPanel reasonRow = new JPanel(new BorderLayout(6, 0));
        reasonRow.setOpaque(false);
        JLabel lblReason = line("Lý do hủy (bắt buộc, 5 đến 255 ký tự):");
        txtReason = new JTextField();
        txtReason.setFont(UIConstants.FONT_NORMAL);
        reasonRow.add(lblReason, BorderLayout.NORTH);
        reasonRow.add(txtReason, BorderLayout.CENTER);
        form.add(reasonRow);

        JPanel methodRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        methodRow.setOpaque(false);
        methodRow.add(line("Hình thức hoàn tiền:"));
        cbRefundMethod = new JComboBox<>();
        cbRefundMethod.setFont(UIConstants.FONT_NORMAL);
        cbRefundMethod.addItem("-- Chọn hình thức --");
        for (String label : METHOD_LABELS) {
            cbRefundMethod.addItem(label);
        }
        // Hoàn 0 đồng thì không ghi phiếu hoàn nên không cần chọn hình thức (luồng A8.1).
        cbRefundMethod.setEnabled(preview.hasRefund());
        methodRow.add(cbRefundMethod);
        form.add(methodRow);

        return form;
    }

    private JPanel buildButtons() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        JButton btnConfirm = new JButton("Xác nhận hủy");
        btnConfirm.setFont(UIConstants.FONT_NORMAL);
        JButton btnClose = new JButton("Hủy bỏ");
        btnClose.setFont(UIConstants.FONT_NORMAL);

        btnConfirm.addActionListener(e -> doCancel());
        btnClose.addActionListener(e -> dispose());

        buttons.add(btnConfirm);
        buttons.add(btnClose);
        return buttons;
    }

    private JLabel line(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UIConstants.FONT_NORMAL);
        return label;
    }

    // ------------------------------------------------------------------
    // Xác nhận hủy
    // ------------------------------------------------------------------

    private void doCancel() {
        String reason = txtReason.getText();

        String method = null;
        if (preview.hasRefund()) {
            if (cbRefundMethod.getSelectedIndex() <= 0) {
                // Luồng E9.1 của UC-26.
                DialogUtil.showError(this, "Hãy chọn hình thức hoàn tiền.");
                return;
            }
            method = METHOD_CODES[cbRefundMethod.getSelectedIndex() - 1];
        }

        // Hỏi xác nhận lần cuối. Hủy thẻ là thao tác không hoàn tác được (mục 1.4.7:
        // "Thẻ đã hủy không thể khôi phục"), nên luôn hỏi; riêng trường hợp hoàn 0 đồng
        // thì câu hỏi nhắc lại chuyện không có tiền hoàn, theo luồng A8.1.
        String question = preview.hasRefund()
                ? "Xác nhận hủy thẻ " + card.getCardId() + " và hoàn "
                        + MoneyUtil.format(preview.getRefundAmount()) + " đồng? "
                        + "Thẻ đã hủy không khôi phục lại được."
                : "Thẻ " + card.getCardId() + " sẽ bị hủy và KHÔNG được hoàn đồng nào. "
                        + "Thẻ đã hủy không khôi phục lại được. Bạn vẫn muốn hủy?";
        if (!DialogUtil.showConfirm(this, question)) {
            return;
        }

        RefundResult result = controller.cancelCard(this, card, reason, method);
        if (result != null) {
            cancelled = true;
            dispose();
        }
        // Thất bại thì controller đã hiện lý do; giữ hộp thoại để Quản lý sửa lý do.
    }
}
