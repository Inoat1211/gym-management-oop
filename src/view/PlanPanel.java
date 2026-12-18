package view;

import controller.PlanController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.MembershipPlan;
import util.DialogUtil;
import util.MoneyUtil;
import util.SessionContext;
import util.UIConstants;

/**
 * Màn hình Bảng giá & Quản lý gói tập.
 * Giữ nguyên tên lớp PlanPanel và hàm refreshData() để MainFrame gọi được.
 */
public class PlanPanel extends JPanel {

    private static final String[] COLUMN_NAMES = {
        "Mã gói", "Tên gói", "Loại thẻ", "Thời hạn", "Số buổi",
        "Giá niêm yết", "Ưu đãi", "Giá bán", "Quyền lợi", "Trạng thái"
    };

    private static final int[] COLUMN_WIDTHS = {
        65, 120, 80, 75, 95, 110, 55, 110, 150, 85
    };

    private final PlanController planController;
    private List<MembershipPlan> currentPlans = new ArrayList<>();

    private JLabel lblTitle;
    private JTable tblPlans;
    private DefaultTableModel tableModel;
    private JButton btnAddPlan;
    private JButton btnEditPlan;
    private JButton btnToggleSale;

    public PlanPanel() {
        this.planController = new PlanController();
        initUI();
        refreshData();
    }

    private void initUI() {
        setLayout(new BorderLayout(10, 10));
        setPreferredSize(new Dimension(980, 700));
        setBackground(UIConstants.COLOR_BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // Thanh tiêu đề và nhóm nút thao tác phía trên
        JPanel pnlHeader = new JPanel(new BorderLayout());
        pnlHeader.setBackground(UIConstants.COLOR_BG);

        lblTitle = new JLabel("BẢNG GIÁ GÓI TẬP");
        lblTitle.setFont(UIConstants.FONT_TITLE);
        lblTitle.setForeground(UIConstants.COLOR_SIDEBAR);
        pnlHeader.add(lblTitle, BorderLayout.WEST);

        JPanel pnlButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlButtons.setBackground(UIConstants.COLOR_BG);

        btnAddPlan = new JButton("Thêm gói");
        btnEditPlan = new JButton("Sửa gói");
        btnToggleSale = new JButton("Ngừng bán");

        btnAddPlan.setFont(UIConstants.FONT_NORMAL);
        btnEditPlan.setFont(UIConstants.FONT_NORMAL);
        btnToggleSale.setFont(UIConstants.FONT_NORMAL);

        pnlButtons.add(btnAddPlan);
        pnlButtons.add(btnEditPlan);
        pnlButtons.add(btnToggleSale);
        pnlHeader.add(pnlButtons, BorderLayout.EAST);

        add(pnlHeader, BorderLayout.NORTH);

        // Bảng danh sách gói tập
        tableModel = new DefaultTableModel(COLUMN_NAMES, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblPlans = new JTable(tableModel);
        tblPlans.setFont(UIConstants.FONT_NORMAL);
        tblPlans.setRowHeight(28);
        tblPlans.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblPlans.getTableHeader().setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD));
        tblPlans.getTableHeader().setBackground(UIConstants.COLOR_SIDEBAR);
        tblPlans.getTableHeader().setForeground(Color.WHITE);
        tblPlans.getTableHeader().setReorderingAllowed(false);

        for (int i = 0; i < COLUMN_WIDTHS.length; i++) {
            tblPlans.getColumnModel().getColumn(i).setPreferredWidth(COLUMN_WIDTHS[i]);
        }

        // Tô màu cột Trạng thái (cột thứ 10, chỉ số 9) theo UIConstants
        tblPlans.getColumnModel().getColumn(9).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                if (!isSelected) {
                    String text = (value == null) ? "" : value.toString();
                    if ("Đang bán".equals(text)) {
                        c.setForeground(UIConstants.COLOR_STATUS_OK);
                    } else {
                        c.setForeground(UIConstants.COLOR_STATUS_ERROR);
                    }
                }
                return c;
            }
        });

        add(new JScrollPane(tblPlans), BorderLayout.CENTER);

        // Sự kiện chọn dòng và bấm nút
        tblPlans.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateToggleButtonText();
            }
        });
        btnAddPlan.addActionListener(e -> onAddPlan());
        btnEditPlan.addActionListener(e -> onEditPlan());
        btnToggleSale.addActionListener(e -> onToggleSale());
    }

    /**
     * Tải lại bảng gói tập và cập nhật hiển thị nút theo vai trò hiện tại.
     */
    public void refreshData() {
        boolean isManager = SessionContext.isManager();

        lblTitle.setText(isManager ? "QUẢN LÝ GÓI TẬP" : "BẢNG GIÁ GÓI TẬP");
        btnAddPlan.setVisible(isManager);
        btnEditPlan.setVisible(isManager);
        btnToggleSale.setVisible(isManager);

        try {
            currentPlans = isManager ? planController.getAllPlans() : planController.getOnSalePlans();
        } catch (RuntimeException e) {
            currentPlans = new ArrayList<>();
            DialogUtil.showError(this, e.getMessage());
        }

        tableModel.setRowCount(0);
        for (MembershipPlan plan : currentPlans) {
            String sessionsText;
            if (plan.isSessionPlan() && plan.getSessionCount() != null) {
                sessionsText = String.valueOf(plan.getSessionCount());
            } else {
                sessionsText = "Không giới hạn";
            }
            String benefitsText = (plan.getBenefits() == null) ? "" : plan.getBenefits();

            tableModel.addRow(new Object[]{
                plan.getPlanId(),
                plan.getPlanName(),
                PlanController.getCardTypeName(plan.getCardType()),
                plan.getDurationDays() + " ngày",
                sessionsText,
                MoneyUtil.format(plan.getListPrice()),
                plan.getDiscountPercent() + "%",
                MoneyUtil.format(plan.getSellingPrice()),
                benefitsText,
                plan.isOnSale() ? "Đang bán" : "Ngừng bán"
            });
        }

        updateToggleButtonText();
    }

    private MembershipPlan getSelectedPlan() {
        int row = tblPlans.getSelectedRow();
        if (row < 0 || row >= currentPlans.size()) {
            return null;
        }
        return currentPlans.get(row);
    }

    private void updateToggleButtonText() {
        MembershipPlan selected = getSelectedPlan();
        if (selected != null && !selected.isOnSale()) {
            btnToggleSale.setText("Mở bán lại");
        } else {
            btnToggleSale.setText("Ngừng bán");
        }
    }

    private void onAddPlan() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        PlanDialog dialog = new PlanDialog(owner, planController, null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshData();
        }
    }

    private void onEditPlan() {
        MembershipPlan selected = getSelectedPlan();
        if (selected == null) {
            DialogUtil.showError(this, "Vui lòng chọn gói tập cần sửa!");
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        PlanDialog dialog = new PlanDialog(owner, planController, selected);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshData();
        }
    }

    private void onToggleSale() {
        MembershipPlan selected = getSelectedPlan();
        if (selected == null) {
            DialogUtil.showError(this, "Vui lòng chọn gói tập cần đổi trạng thái bán!");
            return;
        }
        if (planController.toggleOnSale(this, selected)) {
            refreshData();
        }
    }
}
