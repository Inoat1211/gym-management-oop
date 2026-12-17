package view;

import controller.CardController;
import model.Member;
import model.MembershipCard;
import model.MembershipPlan;
import model.Payment;
import util.DialogUtil;
import util.MoneyUtil;
import util.UIConstants;
import util.Validator;
import exception.InvalidDataException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Hộp thoại đăng ký thẻ, dùng cho CẢ HAI việc: bán thẻ mới (UC-07) và gia hạn thẻ (UC-08),
 * đúng như mục 3.5 của Chương 3 mô tả.
 *
 * Bố cục theo Hình 3.4: nhãn hội viên ở trên, bảng gói đang bán ở giữa, phần dưới gồm
 * ngày bắt đầu, ngày hết hạn chỉ đọc, số tiền phải trả in chữ lớn, hộp chọn hình thức
 * thanh toán và hai nút Thanh toán, Hủy bỏ.
 *
 * Khác nhau giữa hai chế độ:
 *   - Đăng ký: lễ tân tự chọn ngày bắt đầu, bảng hiện mọi gói đang bán.
 *   - Gia hạn: ngày bắt đầu do hệ thống tính theo mục 1.4.5 nên để chỉ đọc, kèm một dòng
 *     giải thích vì sao lại là ngày đó; bảng chỉ hiện gói CÙNG LOẠI THẺ với thẻ cũ; với
 *     thẻ buổi còn hiện thêm dòng gợi ý gói phù hợp hơn.
 */
public class RegisterCardDialog extends JDialog {

    // Bốn hình thức thanh toán của mục 1.4.4. Hai mảng đi song song: mảng trên là chữ
    // hiện cho người dùng, mảng dưới là mã lưu xuống cơ sở dữ liệu.
    private static final String[] METHOD_LABELS = {
            "Tiền mặt", "Chuyển khoản", "Quẹt thẻ ngân hàng", "Ví điện tử"};
    private static final String[] METHOD_CODES = {
            Payment.METHOD_CASH, Payment.METHOD_TRANSFER,
            Payment.METHOD_CARD, Payment.METHOD_EWALLET};

    private final CardController controller;
    private final Member member;
    private final MembershipCard oldCard;   // null nghĩa là đang bán thẻ mới
    private List<MembershipPlan> plans = new ArrayList<>();

    private JTable tblPlans;
    private DefaultTableModel planModel;
    private JTextField txtStartDate;
    private JLabel lblEndDate;
    private JLabel lblAmount;
    private JLabel lblExplain;
    private JComboBox<String> cbMethod;
    private JButton btnPay;

    /** Thẻ vừa bán hoặc vừa gia hạn; null nếu người dùng đóng hộp thoại mà không trả tiền. */
    private MembershipCard createdCard;

    /** Chế độ bán thẻ mới. */
    public RegisterCardDialog(Frame owner, CardController controller, Member member) {
        this(owner, controller, member, null);
    }

    /** Chế độ gia hạn; truyền thẻ cũ vào. */
    public RegisterCardDialog(Frame owner, CardController controller,
                              Member member, MembershipCard oldCard) {
        super(owner, oldCard == null ? "Đăng ký thẻ mới" : "Gia hạn thẻ " + oldCard.getCardId(), true);
        this.controller = controller;
        this.member = member;
        this.oldCard = oldCard;

        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildPlanTable(), BorderLayout.CENTER);
        add(buildBottom(), BorderLayout.SOUTH);

        loadPlans();
        updateSummary();

        pack();
        setLocationRelativeTo(owner);
    }

    public MembershipCard getCreatedCard() {
        return createdCard;
    }

    // ------------------------------------------------------------------
    // Dựng giao diện
    // ------------------------------------------------------------------

    private JPanel buildHeader() {
        JPanel header = new JPanel(new GridLayout(0, 1, 0, 4));
        header.setOpaque(false);

        JLabel lblMember = new JLabel("Hội viên: " + member.getMemberId()
                + " - " + member.getFullName() + " - " + member.getPhone());
        lblMember.setFont(UIConstants.FONT_NORMAL);
        header.add(lblMember);

        // Dòng giải thích: ở chế độ gia hạn nói rõ vì sao thẻ mới bắt đầu từ ngày đó,
        // và với thẻ buổi thì nối thêm câu gợi ý gói phù hợp hơn (mục 1.4.5).
        lblExplain = new JLabel(" ");
        lblExplain.setFont(UIConstants.FONT_NORMAL);
        header.add(lblExplain);
        return header;
    }

    private JScrollPane buildPlanTable() {
        planModel = new DefaultTableModel(
                new String[]{"Mã gói", "Tên gói", "Loại thẻ", "Thời hạn", "Số buổi",
                             "Giá niêm yết", "Ưu đãi", "Giá bán"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblPlans = new JTable(planModel);
        tblPlans.setFont(UIConstants.FONT_NORMAL);
        tblPlans.getTableHeader().setFont(UIConstants.FONT_NORMAL);
        tblPlans.setRowHeight(24);
        tblPlans.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblPlans.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSummary();
            }
        });

        JScrollPane scroll = new JScrollPane(tblPlans);
        scroll.setBorder(BorderFactory.createTitledBorder("Gói tập đang bán"));
        scroll.setPreferredSize(new java.awt.Dimension(760, 220));
        return scroll;
    }

    private JPanel buildBottom() {
        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);

        // Hai hàng riêng biệt thay vì một hàng FlowLayout duy nhất. Lý do: FlowLayout tự
        // xuống dòng khi thiếu bề ngang, mà chiều cao vùng NORTH đã chốt lúc pack() nên
        // phần xuống dòng bị cắt mất. Nhãn "Ngày hết hạn" dài ra khi chọn gói là vỡ ngay.
        JPanel form = new JPanel(new GridLayout(2, 1, 0, 4));
        form.setOpaque(false);

        JPanel rowDate = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        rowDate.setOpaque(false);
        JPanel rowMethod = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        rowMethod.setOpaque(false);

        JLabel lblStart = new JLabel("Ngày bắt đầu (dd/MM/yyyy):");
        lblStart.setFont(UIConstants.FONT_NORMAL);
        txtStartDate = new JTextField(10);
        txtStartDate.setFont(UIConstants.FONT_NORMAL);
        rowDate.add(lblStart);
        rowDate.add(txtStartDate);

        JLabel lblEndTitle = new JLabel("     Ngày hết hạn:");
        lblEndTitle.setFont(UIConstants.FONT_NORMAL);
        lblEndDate = new JLabel("—");
        lblEndDate.setFont(UIConstants.FONT_NORMAL);
        rowDate.add(lblEndTitle);
        rowDate.add(lblEndDate);

        JLabel lblMethodTitle = new JLabel("Hình thức thanh toán:");
        lblMethodTitle.setFont(UIConstants.FONT_NORMAL);
        cbMethod = new JComboBox<>();
        cbMethod.setFont(UIConstants.FONT_NORMAL);
        cbMethod.addItem("-- Chọn hình thức --");
        for (String label : METHOD_LABELS) {
            cbMethod.addItem(label);
        }
        cbMethod.addActionListener(e -> updatePayButton());
        rowMethod.add(lblMethodTitle);
        rowMethod.add(cbMethod);

        form.add(rowDate);
        form.add(rowMethod);
        bottom.add(form, BorderLayout.NORTH);

        // Số tiền phải trả in chữ lớn, theo Hình 3.4.
        lblAmount = new JLabel("Số tiền phải trả: —");
        lblAmount.setFont(UIConstants.FONT_TITLE);
        bottom.add(lblAmount, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        btnPay = new JButton("Thanh toán");
        btnPay.setFont(UIConstants.FONT_NORMAL);
        btnPay.setEnabled(false);   // chỉ bật khi đã chọn đủ gói và hình thức
        JButton btnCancel = new JButton("Hủy bỏ");
        btnCancel.setFont(UIConstants.FONT_NORMAL);
        btnPay.addActionListener(e -> doPay());
        btnCancel.addActionListener(e -> dispose());
        buttons.add(btnPay);
        buttons.add(btnCancel);
        bottom.add(buttons, BorderLayout.SOUTH);

        return bottom;
    }

    // ------------------------------------------------------------------
    // Nạp dữ liệu
    // ------------------------------------------------------------------

    private void loadPlans() {
        plans = controller.findPlansOnSale(this);

        // Mục 1.4.5: thẻ gia hạn phải CÙNG LOẠI THẺ với thẻ cũ, nên lọc bớt cho lễ tân
        // khỏi chọn nhầm. Muốn đổi loại thẻ thì làm như mua thẻ mới.
        if (oldCard != null) {
            List<MembershipPlan> sameType = new ArrayList<>();
            for (MembershipPlan p : plans) {
                if (oldCard.getCardType().equals(p.getCardType())) {
                    sameType.add(p);
                }
            }
            plans = sameType;
        }

        planModel.setRowCount(0);
        for (MembershipPlan p : plans) {
            planModel.addRow(new Object[]{
                    p.getPlanId(),
                    p.getPlanName(),
                    p.getCardType(),
                    p.getDurationDays() + " ngày",
                    p.getSessionCount() == null ? "không giới hạn" : p.getSessionCount(),
                    MoneyUtil.format(p.getListPrice()),
                    p.getDiscountPercent() + "%",
                    MoneyUtil.format(p.getSellingPrice())});
        }

        if (plans.isEmpty()) {
            DialogUtil.showError(this, oldCard == null
                    ? "Chưa có gói tập nào đang bán."
                    : "Không có gói nào đang bán cùng loại thẻ với thẻ cũ.");
        }

        if (oldCard == null) {
            // Bán thẻ mới: mặc định bắt đầu hôm nay, lễ tân sửa được sang ngày tương lai.
            txtStartDate.setText(LocalDate.now().format(UIConstants.DATE_FORMAT));
        } else {
            prepareRenewMode();
        }
    }

    /** Chuẩn bị chế độ gia hạn: ngày bắt đầu do hệ thống tính, kèm lời giải thích và gợi ý. */
    private void prepareRenewMode() {
        LocalDate start = controller.countRenewStartDate(oldCard, LocalDate.now());
        txtStartDate.setText(start.format(UIConstants.DATE_FORMAT));
        txtStartDate.setEditable(false);   // ngày này là quy tắc, lễ tân không sửa được

        String explain;
        if (MembershipCard.TYPE_SESSION.equals(oldCard.getCardType())) {
            explain = "Thẻ buổi luôn bắt đầu từ ngày gia hạn, vì buổi tập nay thuộc về thẻ mới.";
        } else if (!oldCard.getEndDate().isBefore(LocalDate.now())) {
            explain = "Thẻ cũ còn hạn đến " + oldCard.getEndDate().format(UIConstants.DATE_FORMAT)
                    + " nên thẻ mới bắt đầu từ ngày kế tiếp, hội viên không mất ngày đã trả tiền.";
        } else {
            explain = "Thẻ cũ đã hết hạn nên thẻ mới bắt đầu từ hôm nay.";
        }

        String suggest = controller.suggestBetterPlan(oldCard);
        if (suggest != null) {
            explain = explain + "  |  Gợi ý: " + suggest;
        }
        lblExplain.setText(explain);

        // Chọn sẵn gói cũ nếu gói đó còn bán (mục 1.4.5).
        for (int i = 0; i < plans.size(); i++) {
            if (plans.get(i).getPlanId().equals(oldCard.getPlanId())) {
                tblPlans.setRowSelectionInterval(i, i);
                break;
            }
        }
    }

    // ------------------------------------------------------------------
    // Tính và hiển thị
    // ------------------------------------------------------------------

    /** Cập nhật ngày hết hạn và số tiền mỗi khi đổi gói hoặc đổi ngày bắt đầu. */
    private void updateSummary() {
        MembershipPlan plan = getSelectedPlan();
        if (plan == null) {
            lblEndDate.setText("—");
            lblAmount.setText("Số tiền phải trả: —");
            updatePayButton();
            return;
        }

        lblAmount.setText("Số tiền phải trả: " + MoneyUtil.format(plan.getSellingPrice()));

        LocalDate start = readStartDateQuietly();
        if (start == null) {
            lblEndDate.setText("—");
        } else {
            // Công thức của mục 1.4.2; đây chỉ là bản xem trước, con số chính thức
            // vẫn do CardFactory tính lại khi bấm Thanh toán.
            lblEndDate.setText(start.plusDays(plan.getDurationDays() - 1L)
                    .format(UIConstants.DATE_FORMAT));
        }
        updatePayButton();
    }

    /** Nút Thanh toán chỉ bật khi đã chọn đủ gói VÀ hình thức thanh toán (mục 3.5). */
    private void updatePayButton() {
        btnPay.setEnabled(getSelectedPlan() != null && cbMethod.getSelectedIndex() > 0);
    }

    private MembershipPlan getSelectedPlan() {
        int row = tblPlans.getSelectedRow();
        return (row < 0 || row >= plans.size()) ? null : plans.get(row);
    }

    /** Đọc ngày bắt đầu, sai định dạng thì trả null mà không kêu ca, vì người dùng còn đang gõ. */
    private LocalDate readStartDateQuietly() {
        try {
            return Validator.validateDate(txtStartDate.getText(), "Ngày bắt đầu");
        } catch (InvalidDataException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Thanh toán
    // ------------------------------------------------------------------

    private void doPay() {
        MembershipPlan plan = getSelectedPlan();
        String method = METHOD_CODES[cbMethod.getSelectedIndex() - 1];

        LocalDate start;
        try {
            start = Validator.validateDate(txtStartDate.getText(), "Ngày bắt đầu");
        } catch (InvalidDataException e) {
            DialogUtil.showError(this, e.getMessage());
            return;
        }

        MembershipCard result = (oldCard == null)
                ? controller.registerCard(this, member.getMemberId(), plan, start, method)
                : controller.renewCard(this, oldCard, plan, method);

        if (result != null) {
            createdCard = result;
            dispose();
        }
        // Thất bại thì controller đã hiện lý do, giữ nguyên hộp thoại để lễ tân sửa lại.
    }
}
