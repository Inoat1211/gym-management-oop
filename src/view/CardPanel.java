package view;

import controller.CardController;
import model.Member;
import model.MembershipCard;
import util.DialogUtil;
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
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Màn hình Thẻ tập (UC-07 đăng ký, UC-08 gia hạn, UC-09 xem thẻ, UC-10 tìm thẻ,
 * UC-11 bảo lưu, UC-26 hủy thẻ).
 *
 * Panel CHỈ hiển thị và nhận thao tác: không có SQL, không tính nghiệp vụ.
 * Mọi việc giao cho CardController; controller tự báo lỗi qua DialogUtil.
 *
 * Thành phần đặt tên theo Bảng 3.13 của Chương 3.
 */
public class CardPanel extends JPanel {

    private final CardController controller = new CardController();

    // ===== Thành phần giao diện (tên theo Bảng 3.13) =====
    private JTextField txtMemberPhone;
    private JButton btnFindMember;
    private JLabel lblMemberInfo;

    private JTable tblCards;
    private DefaultTableModel cardModel;

    private JComboBox<String> cbFilterType;
    private JComboBox<String> cbFilterStatus;

    private JButton btnRegister;
    private JButton btnRenew;
    private JButton btnFreeze;
    private JButton btnCancel;
    private JButton btnViewInvoice;

    // Ô nhập số ngày bảo lưu. Bảng 3.13 không liệt kê ô này nhưng mục 1.4.6 ghi
    // "Quản lý nhập số ngày cần bảo lưu" nên phải có chỗ để nhập.
    private JTextField txtFreezeDays;

    // ===== Trạng thái hiện tại của màn hình =====
    private Member currentMember;
    private List<MembershipCard> currentCards = new ArrayList<>();

    public CardPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UIConstants.COLOR_BG);
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildButtons(), BorderLayout.SOUTH);

        bindEvents();
        updateButtons();
    }

    // ------------------------------------------------------------------
    // Dựng giao diện
    // ------------------------------------------------------------------

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);

        JLabel title = new JLabel("Thẻ tập");
        title.setFont(UIConstants.FONT_TITLE);
        header.add(title, BorderLayout.NORTH);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        search.setOpaque(false);

        search.add(label("Số điện thoại hội viên:"));
        txtMemberPhone = new JTextField(14);
        txtMemberPhone.setFont(UIConstants.FONT_NORMAL);
        search.add(txtMemberPhone);

        btnFindMember = new JButton("Tìm");
        btnFindMember.setFont(UIConstants.FONT_NORMAL);
        search.add(btnFindMember);

        search.add(label("    Loại thẻ:"));
        cbFilterType = new JComboBox<>(new String[]{
                "Tất cả", MembershipCard.TYPE_SESSION, MembershipCard.TYPE_MONTHLY,
                MembershipCard.TYPE_YEARLY, MembershipCard.TYPE_VIP});
        cbFilterType.setFont(UIConstants.FONT_NORMAL);
        search.add(cbFilterType);

        search.add(label("Trạng thái:"));
        cbFilterStatus = new JComboBox<>(new String[]{
                "Tất cả", MembershipCard.STATUS_ACTIVE, MembershipCard.STATUS_NOT_STARTED,
                MembershipCard.STATUS_EXPIRED, MembershipCard.STATUS_OUT_OF_SESSION,
                MembershipCard.STATUS_CANCELLED});
        cbFilterStatus.setFont(UIConstants.FONT_NORMAL);
        search.add(cbFilterStatus);

        header.add(search, BorderLayout.CENTER);

        lblMemberInfo = new JLabel("Chưa chọn hội viên");
        lblMemberInfo.setFont(UIConstants.FONT_NORMAL);
        header.add(lblMemberInfo, BorderLayout.SOUTH);
        return header;
    }

    private JScrollPane buildTable() {
        cardModel = new DefaultTableModel(
                new String[]{"Mã thẻ", "Loại thẻ", "Bắt đầu", "Hết hạn",
                             "Số buổi còn lại", "Giá bán", "Trạng thái"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblCards = new JTable(cardModel);
        tblCards.setFont(UIConstants.FONT_NORMAL);
        tblCards.getTableHeader().setFont(UIConstants.FONT_NORMAL);
        tblCards.setRowHeight(24);
        tblCards.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Mục 3.5 của Chương 3: cột trạng thái được tô màu theo Bảng 1.3.
        // Xanh khi thẻ đang hiệu lực, đỏ cho bốn trạng thái còn lại.
        tblCards.getColumnModel().getColumn(6).setCellRenderer(new StatusColorRenderer());

        return new JScrollPane(tblCards);
    }

    private JPanel buildButtons() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        row.setOpaque(false);

        row.add(label("Số ngày bảo lưu:"));
        txtFreezeDays = new JTextField(4);
        txtFreezeDays.setFont(UIConstants.FONT_NORMAL);
        row.add(txtFreezeDays);

        btnRegister = button("Đăng ký thẻ");
        btnRenew = button("Gia hạn");
        btnFreeze = button("Bảo lưu");
        btnCancel = button("Hủy thẻ");
        btnViewInvoice = button("Xem hóa đơn");
        row.add(btnRegister);
        row.add(btnRenew);
        row.add(btnFreeze);
        row.add(btnCancel);
        row.add(btnViewInvoice);
        return row;
    }

    private JLabel label(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UIConstants.FONT_NORMAL);
        return lbl;
    }

    private JButton button(String text) {
        JButton btn = new JButton(text);
        btn.setFont(UIConstants.FONT_NORMAL);
        return btn;
    }

    /** Tô màu cột trạng thái theo Bảng 1.3; chỉ đổi màu chữ, không đụng gì khác. */
    private static class StatusColorRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            Component cell = super.getTableCellRendererComponent(
                    table, value, selected, focused, row, column);
            if (!selected) {
                cell.setForeground(MembershipCard.STATUS_ACTIVE.equals(value)
                        ? UIConstants.COLOR_STATUS_OK : UIConstants.COLOR_STATUS_ERROR);
            }
            return cell;
        }
    }

    // ------------------------------------------------------------------
    // Sự kiện
    // ------------------------------------------------------------------

    private void bindEvents() {
        btnFindMember.addActionListener(e -> doFindMember());
        txtMemberPhone.addActionListener(e -> doFindMember());   // bấm Enter cũng tìm

        cbFilterType.addActionListener(e -> loadCards());
        cbFilterStatus.addActionListener(e -> loadCards());

        tblCards.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtons();
            }
        });

        btnRegister.addActionListener(e -> doRegister());
        btnRenew.addActionListener(e -> doRenew());
        btnFreeze.addActionListener(e -> doFreeze());
        btnCancel.addActionListener(e -> doCancel());
        btnViewInvoice.addActionListener(e -> doViewInvoice());
    }

    /**
     * Mở màn hình này cho sẵn một hội viên: điền số điện thoại rồi tự bấm Tìm.
     * MainFrame gọi hàm này khi người dùng bấm "Xem thẻ" bên màn hình Hội viên,
     * để lễ tân không phải gõ lại số điện thoại vừa xem (luồng UC-01 sang UC-07).
     */
    public void showCardsOf(String phone) {
        txtMemberPhone.setText(phone == null ? "" : phone.trim());
        doFindMember();
    }

    private void doFindMember() {
        Member found = controller.findMemberByPhone(this, txtMemberPhone.getText());
        if (found == null) {
            return;   // controller đã báo lý do
        }
        currentMember = found;
        lblMemberInfo.setText("Hội viên: " + found.getMemberId() + " - " + found.getFullName()
                + " - " + found.getPhone());
        loadCards();
    }

    private void doRegister() {
        if (currentMember == null) {
            DialogUtil.showError(this, "Hãy tìm hội viên trước khi đăng ký thẻ.");
            return;
        }
        RegisterCardDialog dialog = new RegisterCardDialog(ownerFrame(), controller, currentMember);
        dialog.setVisible(true);
        if (dialog.getCreatedCard() != null) {
            refreshData();
        }
    }

    private void doRenew() {
        MembershipCard card = getSelectedCard();
        if (card == null) {
            DialogUtil.showError(this, "Hãy chọn thẻ cần gia hạn.");
            return;
        }
        RegisterCardDialog dialog =
                new RegisterCardDialog(ownerFrame(), controller, currentMember, card);
        dialog.setVisible(true);
        if (dialog.getCreatedCard() != null) {
            refreshData();
        }
    }

    private void doFreeze() {
        MembershipCard card = getSelectedCard();
        if (card == null) {
            DialogUtil.showError(this, "Hãy chọn thẻ cần bảo lưu.");
            return;
        }
        int days;
        try {
            days = Integer.parseInt(txtFreezeDays.getText().trim());
        } catch (NumberFormatException e) {
            DialogUtil.showError(this, "Số ngày bảo lưu phải là số nguyên.");
            return;
        }
        if (controller.freezeCard(this, card, days)) {
            txtFreezeDays.setText("");
            refreshData();
        }
    }

    private void doCancel() {
        MembershipCard card = getSelectedCard();
        if (card == null) {
            DialogUtil.showError(this, "Hãy chọn thẻ cần hủy.");
            return;
        }
        CancelCardDialog dialog = new CancelCardDialog(ownerFrame(), controller, card);
        dialog.setVisible(true);
        if (dialog.isCancelled()) {
            refreshData();
        }
    }

    private void doViewInvoice() {
        MembershipCard card = getSelectedCard();
        if (card == null) {
            DialogUtil.showError(this, "Hãy chọn thẻ cần xem hóa đơn.");
            return;
        }
        // InvoiceDialog liệt kê mọi giao dịch của thẻ: hóa đơn thu tiền, và cả phiếu
        // hoàn tiền nếu thẻ đã bị hủy có hoàn (UC-25).
        new InvoiceDialog(ownerFrame(), card).setVisible(true);
    }

    // ------------------------------------------------------------------
    // Nạp dữ liệu
    // ------------------------------------------------------------------

    /**
     * Chỉ NẠP LẠI bảng thẻ, KHÔNG xóa trắng ô số điện thoại hay ô số ngày bảo lưu
     * mà người dùng đang gõ dở (lưu ý ở mục 5 của Quy ước).
     */
    public void refreshData() {
        if (currentMember != null) {
            loadCards();
        }
        updateButtons();
    }

    private void loadCards() {
        if (currentMember == null) {
            return;
        }
        String type = cbFilterType.getSelectedIndex() == 0
                ? null : (String) cbFilterType.getSelectedItem();
        String status = cbFilterStatus.getSelectedIndex() == 0
                ? null : (String) cbFilterStatus.getSelectedItem();

        // Tìm theo số điện thoại của hội viên đang xem, rồi lọc thêm theo hai hộp chọn.
        currentCards = controller.search(this, currentMember.getPhone(), type, status);

        cardModel.setRowCount(0);
        LocalDate today = LocalDate.now();
        for (MembershipCard c : currentCards) {
            cardModel.addRow(new Object[]{
                    c.getCardId(),
                    c.getCardTypeName(),
                    c.getStartDate().format(UIConstants.DATE_FORMAT),
                    c.getEndDate().format(UIConstants.DATE_FORMAT),
                    c.getRemainingSessions() == null ? "—" : c.getRemainingSessions(),
                    MoneyUtil.format(c.getPrice()),
                    c.getStatus(today)});
        }
        updateButtons();
    }

    private MembershipCard getSelectedCard() {
        int row = tblCards.getSelectedRow();
        return (row < 0 || row >= currentCards.size()) ? null : currentCards.get(row);
    }

    private Frame ownerFrame() {
        return (Frame) SwingUtilities.getWindowAncestor(this);
    }

    /**
     * Bật tắt nút theo vai trò, đúng Bảng 3.12:
     *   - Hội viên: không thao tác gì (màn hình này vốn đã bị ẩn với vai trò đó).
     *   - Lễ tân: đăng ký, gia hạn, xem hóa đơn; KHÔNG bảo lưu, KHÔNG hủy thẻ.
     *   - Quản lý: đầy đủ.
     * Controller vẫn kiểm tra lại vai trò, nên quy tắc không chỉ nằm ở giao diện.
     */
    private void updateButtons() {
        boolean staff = !SessionContext.isMember();
        boolean manager = SessionContext.isManager();
        boolean hasCard = getSelectedCard() != null;

        btnFindMember.setEnabled(staff);
        btnRegister.setEnabled(staff && currentMember != null);
        btnRenew.setEnabled(staff && hasCard);
        btnViewInvoice.setEnabled(staff && hasCard);

        btnFreeze.setEnabled(manager && hasCard);
        txtFreezeDays.setEnabled(manager);
        btnCancel.setEnabled(manager && hasCard);
    }
}
