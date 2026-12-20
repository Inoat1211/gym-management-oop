package view;

import controller.MemberController;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import model.CheckInLog;
import model.Member;
import model.MembershipCard;
import model.Payment;
import util.DialogUtil;
import util.MoneyUtil;
import util.UIConstants;

/**
 * Màn hình "Tra cứu của tôi" (UC-29), dành cho vai trò Hội viên. CHỈ ĐỌC.
 *
 * Hội viên nhập số điện thoại và ngày sinh rồi bấm "Tra cứu". Khớp hồ sơ thì hiện
 * ba bảng: thẻ của tôi, lịch sử đến tập, hóa đơn và phiếu hoàn tiền.
 * Không khớp thì controller báo chung "Thông tin không chính xác".
 *
 * Màn hình không có nút nào thêm, sửa hay xóa dữ liệu (mục 1.5.7).
 */
public class MemberLookupPanel extends JPanel {

    private final MemberController controller = new MemberController();

    // ===== Thành phần giao diện (tên theo Phụ lục C) =====
    private JTextField txtPhone;
    private JTextField txtBirth;
    private JButton btnVerify;
    private JLabel lblWelcome;

    private JTable tblMyCards;
    private JTable tblMyVisits;
    private JTable tblMyPayments;
    private DefaultTableModel cardModel;
    private DefaultTableModel visitModel;
    private DefaultTableModel paymentModel;

    /** Hội viên đã xác minh thành công; null nghĩa là chưa ai xác minh. */
    private Member verifiedMember;

    public MemberLookupPanel() {
        setLayout(new BorderLayout(10, 10));
        setPreferredSize(new Dimension(980, 700));
        setBackground(UIConstants.COLOR_BG);
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTables(), BorderLayout.CENTER);

        btnVerify.addActionListener(e -> verify());
        txtBirth.addActionListener(e -> verify());   // bấm Enter ở ô ngày sinh cũng tra cứu
    }

    // ==================================================================
    // Dựng giao diện
    // ==================================================================

    private JPanel buildHeader() {
        JPanel inputRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        inputRow.setOpaque(false);

        txtPhone = new JTextField(12);
        txtPhone.setFont(UIConstants.FONT_NORMAL);
        txtBirth = new JTextField(10);
        txtBirth.setFont(UIConstants.FONT_NORMAL);
        txtBirth.setToolTipText("Dạng dd/MM/yyyy, ví dụ 15/05/1998");
        btnVerify = new JButton("Tra cứu");
        btnVerify.setFont(UIConstants.FONT_NORMAL);
        btnVerify.setFocusPainted(false);

        inputRow.add(createLabel("Số điện thoại:"));
        inputRow.add(txtPhone);
        inputRow.add(createLabel("Ngày sinh (dd/MM/yyyy):"));
        inputRow.add(txtBirth);
        inputRow.add(btnVerify);

        lblWelcome = new JLabel(" ");
        lblWelcome.setFont(UIConstants.FONT_TITLE);

        JPanel header = new JPanel(new GridLayout(2, 1, 0, 8));
        header.setOpaque(false);
        header.add(inputRow);
        header.add(lblWelcome);
        return header;
    }

    private JPanel buildTables() {
        cardModel = createModel("Mã thẻ", "Loại thẻ", "Bắt đầu", "Hết hạn", "Còn lại", "Trạng thái");
        visitModel = createModel("Mã lượt", "Thẻ", "Giờ vào", "Giờ ra", "Ghi chú");
        paymentModel = createModel("Số phiếu", "Loại", "Thẻ", "Số tiền", "Hình thức", "Thời điểm");

        tblMyCards = createTable(cardModel);
        tblMyVisits = createTable(visitModel);
        tblMyPayments = createTable(paymentModel);

        JPanel panel = new JPanel(new GridLayout(3, 1, 0, 10));
        panel.setOpaque(false);
        panel.add(wrap("Thẻ của tôi", tblMyCards));
        panel.add(wrap("Lịch sử đến tập", tblMyVisits));
        panel.add(wrap("Hóa đơn và phiếu hoàn tiền", tblMyPayments));
        return panel;
    }

    /** Bảng chỉ đọc: không ô nào sửa được. */
    private DefaultTableModel createModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable createTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(UIConstants.FONT_NORMAL);
        table.getTableHeader().setFont(UIConstants.FONT_NORMAL);
        table.setRowHeight(24);
        return table;
    }

    private JScrollPane wrap(String title, JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createTitledBorder(title));
        return scroll;
    }

    private JLabel createLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UIConstants.FONT_NORMAL);
        return lbl;
    }

    // ==================================================================
    // Xử lý
    // ==================================================================

    /** Bấm "Tra cứu": nhờ controller xác minh, khớp thì nạp ba bảng. */
    private void verify() {
        Member member = controller.verifyMember(this, txtPhone.getText(), txtBirth.getText());
        if (member == null) {
            // Sai thì không để lại dữ liệu của ai trên màn hình (luồng E6.1)
            verifiedMember = null;
            clearTables();
            return;
        }
        verifiedMember = member;
        loadData();
        if (cardModel.getRowCount() == 0) {
            DialogUtil.showInfo(this, "Bạn chưa có thẻ nào.");   // luồng A7.1
        }
    }

    /**
     * Nạp lại ba bảng của hội viên đã xác minh (nếu có).
     * KHÔNG xóa hai ô số điện thoại và ngày sinh đang nhập.
     */
    public void refreshData() {
        if (verifiedMember != null) {
            loadData();
        }
    }

    private void loadData() {
        clearTables();
        lblWelcome.setText("Xin chào " + verifiedMember.getFullName()
                + " (" + verifiedMember.getMemberId() + ")");

        String memberId = verifiedMember.getMemberId();
        LocalDate today = LocalDate.now();

        List<MembershipCard> cards = controller.getMemberCards(this, memberId);
        for (MembershipCard c : cards) {
            cardModel.addRow(new Object[]{
                c.getCardId(),
                c.getCardTypeName(),
                formatDate(c.getStartDate()),
                formatDate(c.getEndDate()),
                remainingText(c, today),
                c.getStatus(today)
            });
        }

        for (CheckInLog log : controller.getMemberVisits(this, memberId)) {
            visitModel.addRow(new Object[]{
                log.getLogId(),
                log.getCardId(),
                formatDateTime(log.getCheckinTime()),
                log.getCheckoutTime() == null ? "Đang tập" : formatDateTime(log.getCheckoutTime()),
                log.getNote() == null ? "" : log.getNote()
            });
        }

        for (Payment p : controller.getMemberPayments(this, cards)) {
            paymentModel.addRow(new Object[]{
                p.getReceiptCode(),
                p.isRefund() ? "Hoàn tiền" : "Hóa đơn",
                p.getCardId(),
                MoneyUtil.format(p.getAmount()),
                p.getMethodName(),
                formatDateTime(p.getPaidAt())
            });
        }
    }

    private void clearTables() {
        lblWelcome.setText(" ");
        cardModel.setRowCount(0);
        visitModel.setRowCount(0);
        paymentModel.setRowCount(0);
    }

    /** Thẻ buổi hiện số buổi còn lại, các thẻ khác hiện số ngày còn lại (không âm). */
    private String remainingText(MembershipCard card, LocalDate today) {
        if (MembershipCard.TYPE_SESSION.equals(card.getCardType())) {
            Integer sessions = card.getRemainingSessions();
            return (sessions == null ? 0 : sessions) + " buổi";
        }
        return Math.max(0, card.getRemainingDays(today)) + " ngày";
    }

    private String formatDate(LocalDate date) {
        return date == null ? "" : date.format(UIConstants.DATE_FORMAT);
    }

    private String formatDateTime(LocalDateTime time) {
        return time == null ? "" : time.format(UIConstants.DATETIME_SHORT_FORMAT);
    }
}
