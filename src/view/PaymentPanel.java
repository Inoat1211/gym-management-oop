package view;

import controller.PaymentController;
import model.Payment;
import util.MoneyUtil;
import util.SessionContext;
import util.UIConstants;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.Window;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Màn hình "Hóa đơn & hoàn tiền" (UC-28, UC-25).
 *
 * Phân quyền theo Bảng 1.5 / Bảng 3.12:
 *   - Lễ tân: hai ô ngày bị KHÓA ở hôm nay; ba nhãn tổng bị ẩn.
 *   - Quản lý: chọn mọi ngày (để trống là tất cả); thấy tổng thu, tổng hoàn, doanh thu thuần.
 *   - Hội viên: màn hình bị ẩn ở MainFrame; panel cũng không nạp dữ liệu nếu vai trò là Hội viên.
 * Quy tắc này còn được PaymentController ép lại, nên không chỉ nằm ở giao diện.
 *
 * Panel chỉ hiển thị và nhận thao tác: không SQL, không tính nghiệp vụ.
 */
public class PaymentPanel extends JPanel {

    // Nhãn hộp chọn loại giao dịch, cùng thứ tự với TYPE_CODES (null = tất cả)
    private static final String[] TYPE_LABELS = {"Tất cả", "Thanh toán", "Hoàn tiền"};
    private static final String[] TYPE_CODES = {null, Payment.TYPE_PAYMENT, Payment.TYPE_REFUND};

    private final PaymentController controller = new PaymentController();

    // ===== Thành phần giao diện (tên theo Bảng 3.13) =====
    private JTextField txtFromDate;
    private JTextField txtToDate;
    private JComboBox<String> cbType;
    private JTextField txtMemberFilter;
    private JButton btnFilter;
    private JLabel lblRoleHint;

    private JTable tblPayments;
    private DefaultTableModel paymentModel;

    private JPanel pnlTotals;
    private JLabel lblTotalPaid;
    private JLabel lblTotalRefund;
    private JLabel lblNetRevenue;

    private JButton btnViewInvoice;
    private JButton btnExportInvoice;

    // ===== Trạng thái hiện tại =====
    private List<Payment> currentPayments = new ArrayList<>();

    // Bộ lọc của lần tìm THÀNH CÔNG gần nhất. refreshData() dùng lại bộ lọc này thay vì đọc
    // các ô đang gõ dở, để không báo lỗi giữa chừng và không đụng tới chữ người dùng đang nhập.
    private String appliedFrom = "";
    private String appliedTo = "";
    private String appliedType = null;
    private String appliedKeyword = "";

    private String lastRole;   // để biết khi nào vai trò vừa đổi

    public PaymentPanel() {
        setLayout(new BorderLayout(10, 10));
        setPreferredSize(new Dimension(980, 700));
        setBackground(UIConstants.COLOR_BG);
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        // Mặc định xem hôm nay (ngày đầu tiên cả Lễ tân lẫn Quản lý đều được xem)
        String today = LocalDate.now().format(UIConstants.DATE_FORMAT);
        txtFromDate.setText(today);
        txtToDate.setText(today);
        appliedFrom = today;
        appliedTo = today;

        bindEvents();
        refreshData();
    }

    // ------------------------------------------------------------------
    // Dựng giao diện
    // ------------------------------------------------------------------

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);

        JLabel title = new JLabel("Hóa đơn & hoàn tiền");
        title.setFont(UIConstants.FONT_TITLE);
        header.add(title, BorderLayout.NORTH);

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filter.setOpaque(false);

        txtFromDate = new JTextField(9);
        txtToDate = new JTextField(9);
        cbType = new JComboBox<>(TYPE_LABELS);
        txtMemberFilter = new JTextField(14);
        btnFilter = new JButton("Lọc");

        filter.add(newLabel("Từ ngày:"));
        filter.add(styled(txtFromDate));
        filter.add(newLabel("Đến ngày:"));
        filter.add(styled(txtToDate));
        filter.add(newLabel("Loại:"));
        cbType.setFont(UIConstants.FONT_NORMAL);
        filter.add(cbType);
        filter.add(newLabel("Hội viên:"));
        filter.add(styled(txtMemberFilter));
        btnFilter.setFont(UIConstants.FONT_NORMAL);
        filter.add(btnFilter);

        lblRoleHint = newLabel(" ");
        lblRoleHint.setForeground(UIConstants.COLOR_STATUS_NONE);

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(filter, BorderLayout.CENTER);
        south.add(lblRoleHint, BorderLayout.SOUTH);
        header.add(south, BorderLayout.CENTER);
        return header;
    }

    private JScrollPane buildTable() {
        paymentModel = new DefaultTableModel(
                new String[]{"Số biên lai", "Loại", "Thẻ", "Hội viên", "Hình thức",
                        "Số tiền", "Thời điểm", "Ghi chú"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;   // giao dịch đã ghi không bao giờ sửa được
            }
        };
        tblPayments = new JTable(paymentModel);
        tblPayments.setFont(UIConstants.FONT_NORMAL);
        tblPayments.getTableHeader().setFont(UIConstants.FONT_NORMAL);
        tblPayments.setRowHeight(24);
        tblPayments.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return new JScrollPane(tblPayments);
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);

        // Ba nhãn tổng: chỉ Quản lý thấy
        pnlTotals = new JPanel(new FlowLayout(FlowLayout.LEFT, 24, 0));
        pnlTotals.setOpaque(false);
        lblTotalPaid = newLabel("Tổng thu: 0 đồng");
        lblTotalRefund = newLabel("Tổng hoàn: 0 đồng");
        lblNetRevenue = newLabel("Doanh thu thuần: 0 đồng");
        lblNetRevenue.setForeground(UIConstants.COLOR_STATUS_OK);
        pnlTotals.add(lblTotalPaid);
        pnlTotals.add(lblTotalRefund);
        pnlTotals.add(lblNetRevenue);
        footer.add(pnlTotals, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        btnViewInvoice = new JButton("Xem hóa đơn");
        btnExportInvoice = new JButton("Xuất tệp");
        btnViewInvoice.setFont(UIConstants.FONT_NORMAL);
        btnExportInvoice.setFont(UIConstants.FONT_NORMAL);
        buttons.add(btnViewInvoice);
        buttons.add(btnExportInvoice);
        footer.add(buttons, BorderLayout.SOUTH);
        return footer;
    }

    private JLabel newLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UIConstants.FONT_NORMAL);
        return lbl;
    }

    private JTextField styled(JTextField field) {
        field.setFont(UIConstants.FONT_NORMAL);
        return field;
    }

    // ------------------------------------------------------------------
    // Sự kiện
    // ------------------------------------------------------------------

    private void bindEvents() {
        btnFilter.addActionListener(e -> doFilter());
        txtMemberFilter.addActionListener(e -> doFilter());   // Enter cũng lọc

        tblPayments.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtons();
            }
        });

        btnViewInvoice.addActionListener(e -> {
            Payment p = getSelectedPayment();
            if (p != null) {
                new InvoiceDialog(ownerFrame(), p).setVisible(true);
            }
        });

        btnExportInvoice.addActionListener(e -> {
            Payment p = getSelectedPayment();
            if (p != null) {
                controller.exportReceipt(this, p);
            }
        });
    }

    /** Bấm Lọc: đọc các ô, nếu hợp lệ thì ghi nhận làm bộ lọc hiện hành. */
    private void doFilter() {
        String from = txtFromDate.getText();
        String to = txtToDate.getText();
        String type = TYPE_CODES[cbType.getSelectedIndex()];
        String keyword = txtMemberFilter.getText();

        List<Payment> result = controller.search(this, from, to, type, keyword);
        if (result == null) {
            return;   // controller đã báo lỗi; giữ nguyên bảng và bộ lọc cũ
        }
        appliedFrom = from;
        appliedTo = to;
        appliedType = type;
        appliedKeyword = keyword;
        showPayments(result);
    }

    // ------------------------------------------------------------------
    // Nạp dữ liệu
    // ------------------------------------------------------------------

    /**
     * Chỉ NẠP LẠI dữ liệu theo bộ lọc hiện hành và áp lại vai trò; KHÔNG xóa trắng các ô
     * người dùng đang gõ dở. Hai ô ngày chỉ bị ghi đè một lần, đúng lúc vai trò đổi sang Lễ tân.
     */
    public void refreshData() {
        applyRole();
        if (SessionContext.isMember()) {
            return;   // Hội viên không có quyền; màn hình đã bị ẩn ở MainFrame
        }
        List<Payment> result = controller.search(this, appliedFrom, appliedTo, appliedType, appliedKeyword);
        if (result != null) {
            showPayments(result);
        }
    }

    /**
     * Chặn ô chọn ngày theo vai trò (Bảng 1.5):
     * Lễ tân bị khóa ở hôm nay; Quản lý mở khóa và thấy ba nhãn tổng.
     */
    private void applyRole() {
        String role = SessionContext.getCurrentRole();
        boolean roleChanged = !role.equals(lastRole);
        lastRole = role;

        boolean manager = SessionContext.isManager();
        boolean staff = !SessionContext.isMember();

        if (!manager && staff) {
            String today = LocalDate.now().format(UIConstants.DATE_FORMAT);
            txtFromDate.setText(today);
            txtToDate.setText(today);
            appliedFrom = today;
            appliedTo = today;
            lblRoleHint.setText("Lễ tân chỉ xem được giao dịch trong ngày hôm nay.");
        } else if (manager) {
            lblRoleHint.setText("Để trống hai ô ngày để xem giao dịch của mọi ngày.");
            if (roleChanged) {
                // vừa chuyển từ vai trò khác sang Quản lý: giữ nguyên ngày đang hiện, chỉ mở khóa
                appliedFrom = txtFromDate.getText();
                appliedTo = txtToDate.getText();
            }
        } else {
            lblRoleHint.setText(" ");
        }

        txtFromDate.setEditable(manager);
        txtToDate.setEditable(manager);
        txtFromDate.setEnabled(manager);
        txtToDate.setEnabled(manager);
        pnlTotals.setVisible(manager);
        btnFilter.setEnabled(staff);
        cbType.setEnabled(staff);
        txtMemberFilter.setEnabled(staff);
        updateButtons();
    }

    private void showPayments(List<Payment> payments) {
        // Giữ lại dòng đang chọn (theo số biên lai) qua lần nạp lại
        Payment selected = getSelectedPayment();
        String keep = (selected == null) ? null : selected.getReceiptCode();

        currentPayments = payments;
        paymentModel.setRowCount(0);
        for (Payment p : payments) {
            paymentModel.addRow(new Object[]{
                    p.getReceiptCode(),
                    p.isRefund() ? "Hoàn tiền" : "Thanh toán",
                    p.getCardId(),
                    controller.getMemberLabel(p.getCardId()),
                    p.getMethodName(),
                    MoneyUtil.format(p.getAmount()),
                    p.getPaidAt().format(UIConstants.DATETIME_SHORT_FORMAT),
                    p.getNote() == null ? "" : p.getNote()});
        }

        if (keep != null) {
            for (int i = 0; i < payments.size(); i++) {
                if (keep.equals(payments.get(i).getReceiptCode())) {
                    tblPayments.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }

        if (controller.canViewTotals()) {
            lblTotalPaid.setText("Tổng thu: " + MoneyUtil.format(controller.totalPaid(payments)));
            lblTotalRefund.setText("Tổng hoàn: " + MoneyUtil.format(controller.totalRefund(payments)));
            lblNetRevenue.setText("Doanh thu thuần: " + MoneyUtil.format(controller.netRevenue(payments)));
        }
        updateButtons();
    }

    private void updateButtons() {
        boolean enabled = !SessionContext.isMember() && getSelectedPayment() != null;
        btnViewInvoice.setEnabled(enabled);
        btnExportInvoice.setEnabled(enabled);
    }

    private Payment getSelectedPayment() {
        int row = tblPayments.getSelectedRow();
        if (row < 0 || row >= currentPayments.size()) {
            return null;
        }
        return currentPayments.get(row);
    }

    /** Cửa sổ cha của hộp thoại hóa đơn. */
    private Frame ownerFrame() {
        Window w = SwingUtilities.getWindowAncestor(this);
        return (w instanceof Frame f) ? f : null;
    }
}
