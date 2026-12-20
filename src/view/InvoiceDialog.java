package view;

import controller.PaymentController;
import model.MembershipCard;
import model.Payment;
import util.UIConstants;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.List;

/**
 * Hộp thoại xem hóa đơn (HD) hoặc phiếu hoàn tiền (HT) bằng phông đơn cách, và xuất ra tệp.
 *
 * Hai cách mở:
 *   - new InvoiceDialog(owner, card):    từ CardPanel; liệt kê các giao dịch của thẻ
 *     (hóa đơn, và phiếu hoàn nếu thẻ đã hủy có hoàn tiền) để chọn xem.
 *   - new InvoiceDialog(owner, payment): từ PaymentPanel; mở thẳng một giao dịch.
 *
 * Nội dung do PaymentController lập qua InvoiceWriter, hộp thoại này chỉ hiển thị.
 */
public class InvoiceDialog extends JDialog {

    private final PaymentController controller = new PaymentController();

    private JComboBox<Payment> cbReceipt;
    private JTextArea txtInvoice;
    private JButton btnExport;
    private JButton btnClose;

    private List<Payment> payments = new ArrayList<>();

    /** Mở từ màn hình Thẻ tập: xem hóa đơn của một thẻ. */
    public InvoiceDialog(Frame owner, MembershipCard card) {
        super(owner, "Hóa đơn thẻ " + card.getCardId(), true);
        List<Payment> found = controller.findPaymentsOfCard(this, card.getCardId());
        if (found != null) {
            payments = found;
        }
        build();
        if (payments.isEmpty()) {
            txtInvoice.setText("Thẻ này chưa có hóa đơn.");
        }
        finish(owner);
    }

    /** Mở từ màn hình Thanh toán: xem đúng một giao dịch đã chọn. */
    public InvoiceDialog(Frame owner, Payment payment) {
        super(owner, "Chi tiết " + payment.getReceiptCode(), true);
        payments.add(payment);
        build();
        finish(owner);
    }

    // ------------------------------------------------------------------

    private void build() {
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Hộp chọn chỉ hiện khi có từ hai giao dịch trở lên (thẻ đã hủy có hoàn tiền)
        cbReceipt = new JComboBox<>(payments.toArray(new Payment[0]));
        cbReceipt.setFont(UIConstants.FONT_NORMAL);
        if (payments.size() > 1) {
            JPanel top = new JPanel(new BorderLayout(8, 0));
            JLabel lbl = new JLabel("Chọn biên lai:");
            lbl.setFont(UIConstants.FONT_NORMAL);
            top.add(lbl, BorderLayout.WEST);
            top.add(cbReceipt, BorderLayout.CENTER);
            add(top, BorderLayout.NORTH);
        }

        txtInvoice = new JTextArea(18, 52);
        txtInvoice.setEditable(false);
        // Hóa đơn căn cột bằng khoảng trắng nên bắt buộc phông đơn cách (Chương 3, mục hộp thoại).
        // UIConstants chưa có hằng phông đơn cách, nên lấy cỡ chữ từ UIConstants.FONT_NORMAL.
        txtInvoice.setFont(new Font(Font.MONOSPACED, Font.PLAIN, UIConstants.FONT_NORMAL.getSize()));
        txtInvoice.setBackground(UIConstants.COLOR_BG);
        add(new JScrollPane(txtInvoice), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnExport = new JButton("Xuất tệp");
        btnClose = new JButton("Đóng");
        btnExport.setFont(UIConstants.FONT_NORMAL);
        btnClose.setFont(UIConstants.FONT_NORMAL);
        buttons.add(btnExport);
        buttons.add(btnClose);
        add(buttons, BorderLayout.SOUTH);

        cbReceipt.addActionListener(e -> showSelected());
        btnExport.addActionListener(e -> {
            Payment p = getSelected();
            if (p != null) {
                controller.exportReceipt(this, p);
            }
        });
        btnClose.addActionListener(e -> dispose());

        btnExport.setEnabled(!payments.isEmpty());
        if (!payments.isEmpty()) {
            cbReceipt.setSelectedIndex(0);
            showSelected();
        }
    }

    private void finish(Frame owner) {
        pack();
        setLocationRelativeTo(owner);
        setMinimumSize(new Dimension(getWidth() / 2, getHeight() / 2));
    }

    private void showSelected() {
        Payment p = getSelected();
        if (p == null) {
            return;
        }
        String text = controller.previewReceipt(this, p);
        txtInvoice.setText(text == null ? "Không lập được nội dung biên lai." : text);
        txtInvoice.setCaretPosition(0);
    }

    private Payment getSelected() {
        return (Payment) cbReceipt.getSelectedItem();
    }
}
