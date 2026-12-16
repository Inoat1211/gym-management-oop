package view;

import controller.CheckInController;
import model.CardStatus;
import model.CheckInLog;
import model.MembershipCard;
import util.DialogUtil;
import util.SessionContext;
import util.UIConstants;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Màn hình Check-in / Check-out (UC-12, UC-13, UC-14, UC-15).
 *
 * Panel CHỈ hiển thị và nhận thao tác: không có SQL, không tính nghiệp vụ.
 * Mọi việc đều giao cho CheckInController; controller tự báo lỗi qua DialogUtil.
 */
public class CheckInPanel extends JPanel {

    // Định dạng ngày giờ lấy từ UIConstants theo mục 3 và mục 5 của Quy ước, không tự khai
    // riêng ở panel. DATETIME_SHORT_FORMAT là dạng dd/MM/yyyy HH:mm, đúng câu "giờ theo
    // giờ phút" ở mục 3.5 Chương 3, và đúng dạng mà Validator.validateDateTime đọc được.
    private static final DateTimeFormatter DATE_FMT = UIConstants.DATE_FORMAT;
    private static final DateTimeFormatter DATE_TIME_FMT = UIConstants.DATETIME_SHORT_FORMAT;

    private final CheckInController controller = new CheckInController();

    // ===== Thành phần giao diện (tên theo Phụ lục C) =====
    private JTextField txtSearchCard;
    private JButton btnFind;
    private JTable tblMemberCards;
    private DefaultTableModel cardModel;

    private JPanel pnlCardStatus;
    private JLabel lblStatus;
    private JLabel lblType;
    private JLabel lblExpiry;
    private JLabel lblRemaining;
    private JLabel lblMonthVisits;

    private JTextField txtNote;
    private JButton btnCheckIn;
    private JButton btnCheckOut;

    private JTable tblLogs;
    private DefaultTableModel logModel;
    private JTextField txtEditCheckout;
    private JButton btnEditCheckout;

    // ===== Trạng thái hiện tại của màn hình =====
    private List<MembershipCard> currentCards = new ArrayList<>();
    private List<CheckInLog> currentLogs = new ArrayList<>();
    private MembershipCard selectedCard;
    private String lastKeyword;   // từ khóa của lần tìm thành công gần nhất

    public CheckInPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UIConstants.COLOR_BG);
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(buildHeader(), BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(2, 1, 0, 10));
        center.setOpaque(false);
        center.add(buildCardArea());
        center.add(buildLogArea());
        add(center, BorderLayout.CENTER);

        bindEvents();
        clearStatus();
        refreshData();
    }

    // ------------------------------------------------------------------
    // Dựng giao diện
    // ------------------------------------------------------------------

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);

        JLabel title = new JLabel("Check-in / Check-out");
        title.setFont(UIConstants.FONT_TITLE);
        header.add(title, BorderLayout.NORTH);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        search.setOpaque(false);
        JLabel lbl = new JLabel("Mã thẻ hoặc số điện thoại:");
        lbl.setFont(UIConstants.FONT_NORMAL);
        txtSearchCard = new JTextField(18);
        txtSearchCard.setFont(UIConstants.FONT_NORMAL);
        btnFind = new JButton("Tìm");
        btnFind.setFont(UIConstants.FONT_NORMAL);
        search.add(lbl);
        search.add(txtSearchCard);
        search.add(btnFind);
        header.add(search, BorderLayout.CENTER);
        return header;
    }

    private JPanel buildCardArea() {
        JPanel area = new JPanel(new BorderLayout(10, 0));
        area.setOpaque(false);

        // Bảng thẻ của hội viên
        cardModel = new DefaultTableModel(
                new String[]{"Mã thẻ", "Loại thẻ", "Bắt đầu", "Hết hạn", "Trạng thái"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblMemberCards = new JTable(cardModel);
        styleTable(tblMemberCards);
        area.add(new JScrollPane(tblMemberCards), BorderLayout.CENTER);

        // Khung bên phải: tình trạng thẻ + ghi chú + nút
        JPanel right = new JPanel(new BorderLayout(0, 8));
        right.setOpaque(false);
        right.setPreferredSize(new Dimension(340, 220));

        pnlCardStatus = new JPanel(new GridLayout(5, 1, 0, 4));
        pnlCardStatus.setBorder(BorderFactory.createTitledBorder("Tình trạng thẻ"));
        lblStatus = newStatusLabel();
        lblType = newStatusLabel();
        lblExpiry = newStatusLabel();
        lblRemaining = newStatusLabel();
        lblMonthVisits = newStatusLabel();
        pnlCardStatus.add(lblStatus);
        pnlCardStatus.add(lblType);
        pnlCardStatus.add(lblExpiry);
        pnlCardStatus.add(lblRemaining);
        pnlCardStatus.add(lblMonthVisits);
        right.add(pnlCardStatus, BorderLayout.NORTH);

        JPanel notePanel = new JPanel(new BorderLayout(6, 0));
        notePanel.setOpaque(false);
        JLabel lblNote = new JLabel("Ghi chú:");
        lblNote.setFont(UIConstants.FONT_NORMAL);
        txtNote = new JTextField();
        txtNote.setFont(UIConstants.FONT_NORMAL);
        notePanel.add(lblNote, BorderLayout.WEST);
        notePanel.add(txtNote, BorderLayout.CENTER);
        right.add(notePanel, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        btnCheckIn = new JButton("Check-in");
        btnCheckOut = new JButton("Check-out");
        btnCheckIn.setFont(UIConstants.FONT_NORMAL);
        btnCheckOut.setFont(UIConstants.FONT_NORMAL);
        buttons.add(btnCheckIn);
        buttons.add(btnCheckOut);
        right.add(buttons, BorderLayout.SOUTH);

        area.add(right, BorderLayout.EAST);
        return area;
    }

    private JPanel buildLogArea() {
        JPanel area = new JPanel(new BorderLayout(0, 6));
        area.setOpaque(false);

        JLabel lbl = new JLabel("Lượt đến tập hôm nay");
        lbl.setFont(UIConstants.FONT_NORMAL);
        area.add(lbl, BorderLayout.NORTH);

        logModel = new DefaultTableModel(
                new String[]{"Mã lượt", "Thẻ", "Hội viên", "Giờ vào", "Giờ ra", "Ghi chú"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblLogs = new JTable(logModel);
        styleTable(tblLogs);
        area.add(new JScrollPane(tblLogs), BorderLayout.CENTER);

        // Sửa giờ ra thủ công (UC-14): nhập giờ vào ô rồi bấm nút
        JPanel edit = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        edit.setOpaque(false);
        JLabel lblEdit = new JLabel("Giờ ra (dd/MM/yyyy HH:mm):");
        lblEdit.setFont(UIConstants.FONT_NORMAL);
        txtEditCheckout = new JTextField(18);
        txtEditCheckout.setFont(UIConstants.FONT_NORMAL);
        btnEditCheckout = new JButton("Sửa giờ ra");
        btnEditCheckout.setFont(UIConstants.FONT_NORMAL);
        edit.add(lblEdit);
        edit.add(txtEditCheckout);
        edit.add(btnEditCheckout);
        area.add(edit, BorderLayout.SOUTH);
        return area;
    }

    private JLabel newStatusLabel() {
        JLabel lbl = new JLabel(" ");
        lbl.setFont(UIConstants.FONT_NORMAL);
        return lbl;
    }

    private void styleTable(JTable table) {
        table.setFont(UIConstants.FONT_NORMAL);
        table.getTableHeader().setFont(UIConstants.FONT_NORMAL);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    }

    // ------------------------------------------------------------------
    // Sự kiện
    // ------------------------------------------------------------------

    private void bindEvents() {
        btnFind.addActionListener(e -> doFind());
        txtSearchCard.addActionListener(e -> doFind());   // bấm Enter cũng tìm

        tblMemberCards.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onCardSelected();
            }
        });

        tblLogs.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onLogSelected();
            }
        });

        btnCheckIn.addActionListener(e -> {
            if (controller.checkIn(this, selectedCard, txtNote.getText())) {
                txtNote.setText("");     // ghi chú đã dùng xong
                refreshData();
            }
        });

        btnCheckOut.addActionListener(e -> {
            String memberId = (selectedCard == null) ? null : selectedCard.getMemberId();
            if (controller.checkOut(this, memberId)) {
                refreshData();
            }
        });

        btnEditCheckout.addActionListener(e -> {
            int row = tblLogs.getSelectedRow();
            if (row < 0) {
                DialogUtil.showError(this, "Hãy chọn một lượt trong bảng để sửa giờ ra.");
                return;
            }
            CheckInLog log = currentLogs.get(row);
            if (controller.updateCheckoutTime(this, log.getLogId(), txtEditCheckout.getText())) {
                refreshData();
            }
        });
    }

    private void doFind() {
        String keyword = txtSearchCard.getText();
        List<MembershipCard> cards = controller.findCards(this, keyword);
        currentCards = cards;
        if (!cards.isEmpty()) {
            lastKeyword = keyword;
        }
        fillCardTable();

        // Nhập mã thẻ thì chọn sẵn đúng thẻ đó, còn lại chọn thẻ đầu tiên
        if (!cards.isEmpty()) {
            String key = keyword.trim().toUpperCase();
            int row = indexOfCard(key);
            selectCardRow(row >= 0 ? row : 0);
        } else {
            selectedCard = null;
            clearStatus();
        }
    }

    private void onCardSelected() {
        int row = tblMemberCards.getSelectedRow();
        if (row < 0 || row >= currentCards.size()) {
            selectedCard = null;
            clearStatus();
        } else {
            selectedCard = currentCards.get(row);
            showStatus(selectedCard);
        }
        updateButtons();
    }

    private void onLogSelected() {
        int row = tblLogs.getSelectedRow();
        if (row < 0 || row >= currentLogs.size()) {
            return;
        }
        // Gợi ý sẵn giờ ra: giờ ra hiện có, hoặc bây giờ nếu lượt đang mở
        CheckInLog log = currentLogs.get(row);
        LocalDateTime suggest = log.getCheckoutTime() != null
                ? log.getCheckoutTime() : LocalDateTime.now().withNano(0);
        txtEditCheckout.setText(suggest.format(DATE_TIME_FMT));
    }

    // ------------------------------------------------------------------
    // Nạp dữ liệu
    // ------------------------------------------------------------------

    /**
     * Chỉ NẠP LẠI dữ liệu (bảng thẻ đang xem và bảng lượt hôm nay), KHÔNG xóa
     * trắng các ô người dùng đang gõ dở (txtSearchCard, txtNote, txtEditCheckout).
     */
    public void refreshData() {
        String keepCardId = (selectedCard == null) ? null : selectedCard.getCardId();

        if (lastKeyword != null && !SessionContext.isMember()) {
            currentCards = controller.findCards(this, lastKeyword);
            fillCardTable();
            int row = (keepCardId == null) ? -1 : indexOfCard(keepCardId);
            if (row >= 0) {
                selectCardRow(row);
            } else {
                selectedCard = null;
                clearStatus();
            }
        }
        loadLogs();
        updateButtons();
    }

    private void fillCardTable() {
        cardModel.setRowCount(0);
        LocalDate today = LocalDate.now();
        for (MembershipCard c : currentCards) {
            cardModel.addRow(new Object[]{
                    c.getCardId(),
                    c.getCardTypeName(),
                    c.getStartDate().format(DATE_FMT),
                    c.getEndDate().format(DATE_FMT),
                    c.getStatus(today)});
        }
    }

    private void loadLogs() {
        logModel.setRowCount(0);
        currentLogs = controller.findTodayLogs();
        for (CheckInLog log : currentLogs) {
            // checkoutTime có thể null (đang tập) nên phải kiểm tra trước khi format
            String out = (log.getCheckoutTime() == null)
                    ? "" : log.getCheckoutTime().format(DATE_TIME_FMT);
            logModel.addRow(new Object[]{
                    log.getLogId(),
                    log.getCardId(),
                    controller.getMemberLabel(log.getCardId()),
                    log.getCheckinTime().format(DATE_TIME_FMT),
                    out,
                    log.getNote() == null ? "" : log.getNote()});
        }
    }

    // ------------------------------------------------------------------
    // Hiển thị tình trạng thẻ
    // ------------------------------------------------------------------

    private void showStatus(MembershipCard card) {
        CardStatus st = controller.buildCardStatus(card);

        lblStatus.setText("Trạng thái: " + st.getStatus());
        // Xanh khi còn hiệu lực, đỏ khi không (kèm chính tên trạng thái làm lý do)
        lblStatus.setForeground(st.isActive() ? UIConstants.COLOR_STATUS_OK : UIConstants.COLOR_STATUS_ERROR);

        lblType.setText("Loại thẻ: " + card.getCardTypeName());
        lblExpiry.setText("Hết hạn: " + st.getEndDate().format(DATE_FMT));
        if (st.getRemainingSessions() != null) {
            lblRemaining.setText("Còn lại: " + st.getRemainingSessions() + " buổi");
        } else {
            lblRemaining.setText("Còn lại: " + st.getRemainingDays() + " ngày");
        }
        lblMonthVisits.setText("Đã tập trong tháng: " + st.getMonthVisits() + " lượt");
    }

    private void clearStatus() {
        lblStatus.setText("Chưa chọn thẻ");
        lblStatus.setForeground(UIConstants.COLOR_STATUS_NONE);
        lblType.setText(" ");
        lblExpiry.setText(" ");
        lblRemaining.setText(" ");
        lblMonthVisits.setText(" ");
    }

    /**
     * Phân quyền hiển thị: Hội viên không được thao tác.
     * Thẻ không hợp lệ thì khóa nút Check-in (lblStatus đã nêu lý do).
     * (Controller vẫn kiểm tra lại vai trò, quy tắc không chỉ nằm ở giao diện.)
     */
    private void updateButtons() {
        boolean staff = !SessionContext.isMember();
        boolean cardOk = false;
        if (selectedCard != null) {
            cardOk = MembershipCard.STATUS_ACTIVE.equals(selectedCard.getStatus(LocalDate.now()));
        }
        btnFind.setEnabled(staff);
        btnCheckIn.setEnabled(staff && cardOk);
        btnCheckOut.setEnabled(staff && selectedCard != null);
        btnEditCheckout.setEnabled(staff);
    }

    // ------------------------------------------------------------------

    private int indexOfCard(String cardId) {
        for (int i = 0; i < currentCards.size(); i++) {
            if (currentCards.get(i).getCardId().equalsIgnoreCase(cardId)) {
                return i;
            }
        }
        return -1;
    }

    private void selectCardRow(int row) {
        tblMemberCards.setRowSelectionInterval(row, row);
    }
}
