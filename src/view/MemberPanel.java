package view;

import controller.MemberController;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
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
import model.Member;
import util.DialogUtil;
import util.SessionContext;
import util.UIConstants;

/**
 * Màn hình "Hội viên" (UC-01 đến UC-06), bố cục theo Phụ lục C.2:
 *   - Trên: thanh tìm kiếm (txtSearch, btnSearch, btnShowAll).
 *   - Giữa: bảng tblMembers có cột BMI và Nhận xét.
 *   - Phải: biểu mẫu nhập liệu và 4 nút btnAdd, btnUpdate, btnDelete, btnClear.
 *
 * Panel CHỈ hiển thị và nhận thao tác: không có SQL, không kiểm tra dữ liệu,
 * không tính BMI. Mọi việc giao cho MemberController.
 */
public class MemberPanel extends JPanel {

    private static final String[] COLUMNS = {
        "Mã", "Họ tên", "Số điện thoại", "Ngày sinh", "Giới tính",
        "Chiều cao", "Cân nặng", "BMI", "Nhận xét"
    };

    private final MemberController controller = new MemberController();

    // ===== Thanh tìm kiếm =====
    private JTextField txtSearch;
    private JButton btnSearch;
    private JButton btnShowAll;

    // ===== Bảng danh sách =====
    private JTable tblMembers;
    private DefaultTableModel tableModel;

    // ===== Biểu mẫu =====
    private JTextField txtMemberId;   // chỉ để xem, mã do hệ thống sinh
    private JTextField txtName;
    private JTextField txtPhone;
    private JTextField txtBirth;      // dd/MM/yyyy
    private JComboBox<String> cbGender;
    private JTextField txtHeight;
    private JTextField txtWeight;
    private JTextField txtEmail;

    private JButton btnAdd;
    private JButton btnUpdate;
    private JButton btnDelete;
    private JButton btnClear;
    private JButton btnViewCards;

    /** Danh sách đang hiện trên bảng, dòng i của bảng ứng với phần tử i. */
    private List<Member> currentMembers = new ArrayList<>();

    public MemberPanel() {
        setLayout(new BorderLayout(10, 10));
        setPreferredSize(new Dimension(980, 700));
        setBackground(UIConstants.COLOR_BG);
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(buildSearchBar(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildForm(), BorderLayout.EAST);

        initEvents();
    }

    // ==================================================================
    // Dựng giao diện
    // ==================================================================

    private JPanel buildSearchBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);

        JLabel lblSearch = new JLabel("Tìm theo tên hoặc số điện thoại:");
        lblSearch.setFont(UIConstants.FONT_NORMAL);
        txtSearch = new JTextField(20);
        txtSearch.setFont(UIConstants.FONT_NORMAL);
        btnSearch = createButton("Tìm");
        btnShowAll = createButton("Hiện tất cả");

        panel.add(lblSearch);
        panel.add(txtSearch);
        panel.add(btnSearch);
        panel.add(btnShowAll);
        return panel;
    }

    private JScrollPane buildTable() {
        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // bảng chỉ để xem, sửa thì sửa ở biểu mẫu
            }
        };
        tblMembers = new JTable(tableModel);
        tblMembers.setFont(UIConstants.FONT_NORMAL);
        tblMembers.getTableHeader().setFont(UIConstants.FONT_NORMAL);
        tblMembers.setRowHeight(26);
        tblMembers.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblMembers.getColumnModel().getColumn(1).setPreferredWidth(140);
        tblMembers.getColumnModel().getColumn(8).setPreferredWidth(200);
        return new JScrollPane(tblMembers);
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(300, 0));
        form.setBorder(BorderFactory.createTitledBorder("Thông tin hội viên"));

        txtMemberId = createTextField();
        txtMemberId.setEditable(false);
        txtName = createTextField();
        txtPhone = createTextField();
        txtBirth = createTextField();
        txtBirth.setToolTipText("Dạng dd/MM/yyyy, ví dụ 15/05/1998");
        cbGender = new JComboBox<>(new String[]{"Nam", "Nữ"});
        cbGender.setFont(UIConstants.FONT_NORMAL);
        txtHeight = createTextField();
        txtWeight = createTextField();
        txtEmail = createTextField();

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addRow(form, gbc, row++, "Mã hội viên:", txtMemberId);
        addRow(form, gbc, row++, "Họ tên:", txtName);
        addRow(form, gbc, row++, "Số điện thoại:", txtPhone);
        addRow(form, gbc, row++, "Ngày sinh:", txtBirth);
        addRow(form, gbc, row++, "Giới tính:", cbGender);
        addRow(form, gbc, row++, "Chiều cao (cm):", txtHeight);
        addRow(form, gbc, row++, "Cân nặng (kg):", txtWeight);
        addRow(form, gbc, row++, "Email:", txtEmail);

        // Bốn nút xếp lưới 2x2 ở dưới biểu mẫu
        // GridLayout(0, 2) tự giãn số hàng theo số nút, nên thêm nút thứ năm không vỡ lưới.
        JPanel buttons = new JPanel(new GridLayout(0, 2, 8, 8));
        buttons.setOpaque(false);
        btnAdd = createButton("Thêm");
        btnUpdate = createButton("Sửa");
        btnDelete = createButton("Xóa");
        btnClear = createButton("Làm mới");
        btnViewCards = createButton("Xem thẻ");
        buttons.add(btnAdd);
        buttons.add(btnUpdate);
        buttons.add(btnDelete);
        buttons.add(btnClear);
        buttons.add(btnViewCards);

        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(15, 5, 5, 5);
        form.add(buttons, gbc);

        // Ô trống co giãn ở cuối để đẩy các ô nhập lên trên
        gbc.gridy = row;
        gbc.weighty = 1;
        form.add(new JLabel(), gbc);
        return form;
    }

    /** Thêm một hàng "nhãn + ô nhập" vào biểu mẫu GridBagLayout. */
    private void addRow(JPanel form, GridBagConstraints gbc, int row, String label, Component field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(UIConstants.FONT_NORMAL);
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0;
        form.add(lbl, gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(field, gbc);
    }

    private JTextField createTextField() {
        JTextField txt = new JTextField(14);
        txt.setFont(UIConstants.FONT_NORMAL);
        return txt;
    }

    private JButton createButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(UIConstants.FONT_NORMAL);
        btn.setFocusPainted(false);
        return btn;
    }

    // ==================================================================
    // Sự kiện
    // ==================================================================

    private void initEvents() {
        btnSearch.addActionListener(e -> loadTable());
        txtSearch.addActionListener(e -> loadTable());   // bấm Enter cũng tìm
        btnShowAll.addActionListener(e -> {
            txtSearch.setText("");
            loadTable();
        });

        // Chọn một dòng thì điền sẵn biểu mẫu
        tblMembers.getSelectionModel().addListSelectionListener(e -> {
            int row = tblMembers.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0 && row < currentMembers.size()) {
                fillForm(currentMembers.get(row));
            }
        });

        btnAdd.addActionListener(e -> {
            boolean ok = controller.addMember(this, txtName.getText(), txtPhone.getText(),
                    txtBirth.getText(), (String) cbGender.getSelectedItem(),
                    txtHeight.getText(), txtWeight.getText(), txtEmail.getText());
            if (ok) {
                clearForm();      // thêm thành công thì xóa trống biểu mẫu (bước 9 UC-01)
                refreshData();
            }
        });

        btnUpdate.addActionListener(e -> {
            boolean ok = controller.updateMember(this, txtMemberId.getText(), txtName.getText(),
                    txtPhone.getText(), txtBirth.getText(), (String) cbGender.getSelectedItem(),
                    txtHeight.getText(), txtWeight.getText(), txtEmail.getText());
            if (ok) {
                refreshData();
            }
        });

        btnDelete.addActionListener(e -> {
            if (controller.deleteMember(this, txtMemberId.getText())) {
                clearForm();
                refreshData();
            }
        });

        btnClear.addActionListener(e -> clearForm());

        btnViewCards.addActionListener(e -> doViewCards());
    }

    /**
     * Nhảy sang màn hình Thẻ tập với số điện thoại của hội viên đang chọn, để bán thẻ
     * hoặc xem thẻ ngay mà không phải gõ lại số (Bảng 2.4a nối UC-01 sang UC-07).
     */
    private void doViewCards() {
        String phone = txtPhone.getText().trim();
        if (phone.isEmpty()) {
            DialogUtil.showError(this, "Hãy chọn một hội viên trong bảng trước khi xem thẻ.");
            return;
        }
        // Cửa sổ cha là MainFrame; chỉ nó mới chuyển được màn hình.
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window instanceof MainFrame mainFrame) {
            mainFrame.showCardsOfMember(phone);
        }
    }

    // ==================================================================
    // Nạp dữ liệu
    // ==================================================================

    /**
     * Nạp lại bảng theo từ khóa đang có trong ô tìm kiếm và bật/tắt nút theo vai trò.
     * KHÔNG xóa các ô của biểu mẫu mà người dùng đang gõ dở (mục 5 của Quy ước).
     */
    public void refreshData() {
        loadTable();

        boolean isStaff = !SessionContext.isMember();
        btnAdd.setEnabled(isStaff);
        btnUpdate.setEnabled(isStaff);
        // Chỉ Quản lý được xóa hội viên (Bảng 1.5)
        btnDelete.setEnabled(SessionContext.isManager());
        btnViewCards.setEnabled(isStaff);
    }

    /** Lấy danh sách từ controller rồi đổ vào bảng. BMI và nhận xét lấy từ lớp Member. */
    private void loadTable() {
        currentMembers = controller.searchMembers(this, txtSearch.getText());
        tableModel.setRowCount(0);
        for (Member m : currentMembers) {
            String dobText = m.getDob() == null ? "" : m.getDob().format(UIConstants.DATE_FORMAT);
            tableModel.addRow(new Object[]{
                m.getMemberId(),
                m.getFullName(),
                m.getPhone(),
                dobText,
                m.getGender(),
                formatNumber(m.getHeight()),
                formatNumber(m.getWeight()),
                m.getBmi(),
                m.getBmiComment()
            });
        }
    }

    private void fillForm(Member m) {
        txtMemberId.setText(m.getMemberId());
        txtName.setText(m.getFullName());
        txtPhone.setText(m.getPhone());
        txtBirth.setText(m.getDob() == null ? "" : m.getDob().format(UIConstants.DATE_FORMAT));
        cbGender.setSelectedItem(m.getGender());
        txtHeight.setText(formatNumber(m.getHeight()));
        txtWeight.setText(formatNumber(m.getWeight()));
        txtEmail.setText(m.getEmail() == null ? "" : m.getEmail());
    }

    /** Xóa trắng biểu mẫu, chỉ gọi khi bấm "Làm mới" hoặc vừa thêm/xóa thành công. */
    private void clearForm() {
        txtMemberId.setText("");
        txtName.setText("");
        txtPhone.setText("");
        txtBirth.setText("");
        cbGender.setSelectedIndex(0);
        txtHeight.setText("");
        txtWeight.setText("");
        txtEmail.setText("");
        tblMembers.clearSelection();
    }

    /** 175.0 hiện thành "175", 172.5 vẫn hiện "172.5". */
    private String formatNumber(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }
}
