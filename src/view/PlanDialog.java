package view;

import controller.PlanController;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.MembershipPlan;
import util.DialogUtil;
import util.MoneyUtil;
import util.UIConstants;

public class PlanDialog extends JDialog {

    private static final String[] CARD_TYPE_CODES = {
        MembershipPlan.TYPE_SESSION,
        MembershipPlan.TYPE_MONTHLY,
        MembershipPlan.TYPE_YEARLY,
        MembershipPlan.TYPE_VIP
    };

    private static final String[] CARD_TYPE_LABELS = {
        "Thẻ buổi (SESSION)",
        "Thẻ tháng (MONTHLY)",
        "Thẻ năm (YEARLY)",
        "Thẻ VIP (VIP)"
    };

    private final PlanController planController;
    private final MembershipPlan editingPlan;
    private boolean hasSoldCards;
    private boolean saved;

    private JTextField txtPlanName;
    private JComboBox<String> cbCardType;
    private JTextField txtDuration;
    private JTextField txtSessions;
    private JTextField txtListPrice;
    private JTextField txtDiscount;
    private JTextArea txtBenefits;
    private JLabel lblSalePrice;
    private JLabel lblLockNote;
    private JButton btnSave;
    private JButton btnCancel;

    public PlanDialog(Window owner, PlanController planController, MembershipPlan editingPlan) {
        super(owner,
                editingPlan == null ? "Thêm gói tập mới" : "Sửa gói tập - " + editingPlan.getPlanId(),
                ModalityType.APPLICATION_MODAL);
        this.planController = planController;
        this.editingPlan = editingPlan;
        this.saved = false;

        initUI();
        initData();
        initListeners();

        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    public boolean isSaved() {
        return saved;
    }

    private void initUI() {
        JPanel pnlRoot = new JPanel(new BorderLayout(10, 10));
        pnlRoot.setBackground(UIConstants.COLOR_BG);
        pnlRoot.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel lblHeading = new JLabel(editingPlan == null ? "THÊM GÓI TẬP MỚI" : "CẬP NHẬT GÓI TẬP");
        lblHeading.setFont(UIConstants.FONT_TITLE);
        lblHeading.setForeground(UIConstants.COLOR_SIDEBAR);
        pnlRoot.add(lblHeading, BorderLayout.NORTH);

        JPanel pnlForm = new JPanel(new GridBagLayout());
        pnlForm.setBackground(UIConstants.COLOR_BG);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        txtPlanName = new JTextField(24);
        cbCardType = new JComboBox<>(CARD_TYPE_LABELS);
        txtDuration = new JTextField(24);
        txtSessions = new JTextField(24);
        txtListPrice = new JTextField(24);
        txtDiscount = new JTextField(24);

        txtBenefits = new JTextArea(3, 24);
        txtBenefits.setLineWrap(true);
        txtBenefits.setWrapStyleWord(true);
        txtBenefits.setFont(UIConstants.FONT_NORMAL);
        JScrollPane scrollBenefits = new JScrollPane(txtBenefits);

        lblSalePrice = new JLabel("—");
        lblSalePrice.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD));
        lblSalePrice.setForeground(UIConstants.COLOR_STATUS_OK);

        lblLockNote = new JLabel("Gói đã có thẻ bán ra: không đổi được loại thẻ, thời hạn và số buổi.");
        lblLockNote.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.ITALIC));
        lblLockNote.setForeground(UIConstants.COLOR_STATUS_ERROR);
        lblLockNote.setVisible(false);

        int row = 0;
        addFormRow(pnlForm, gbc, row++, "Tên gói tập (*):", txtPlanName);
        addFormRow(pnlForm, gbc, row++, "Loại thẻ (*):", cbCardType);
        addFormRow(pnlForm, gbc, row++, "Thời hạn - ngày (*):", txtDuration);
        addFormRow(pnlForm, gbc, row++, "Số buổi (thẻ buổi):", txtSessions);
        addFormRow(pnlForm, gbc, row++, "Giá niêm yết - đồng (*):", txtListPrice);
        addFormRow(pnlForm, gbc, row++, "Ưu đãi - % (0 đến 50) (*):", txtDiscount);
        addFormRow(pnlForm, gbc, row++, "Giá bán sau ưu đãi:", lblSalePrice);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        JLabel lblBenefits = new JLabel("Mô tả quyền lợi:");
        lblBenefits.setFont(UIConstants.FONT_NORMAL);
        pnlForm.add(lblBenefits, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.anchor = GridBagConstraints.WEST;
        pnlForm.add(scrollBenefits, gbc);
        row++;

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        pnlForm.add(lblLockNote, gbc);

        pnlRoot.add(pnlForm, BorderLayout.CENTER);

        JPanel pnlButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlButtons.setBackground(UIConstants.COLOR_BG);

        btnSave = new JButton("Lưu");
        btnCancel = new JButton("Hủy");
        btnSave.setFont(UIConstants.FONT_NORMAL);
        btnCancel.setFont(UIConstants.FONT_NORMAL);

        pnlButtons.add(btnSave);
        pnlButtons.add(btnCancel);
        pnlRoot.add(pnlButtons, BorderLayout.SOUTH);

        setContentPane(pnlRoot);
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row,
                            String labelText, Component component) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        JLabel label = new JLabel(labelText);
        label.setFont(UIConstants.FONT_NORMAL);
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        component.setFont(UIConstants.FONT_NORMAL);
        panel.add(component, gbc);
    }

    private void initData() {
        hasSoldCards = false;
        if (editingPlan != null) {
            try {
                hasSoldCards = planController.hasSoldCards(editingPlan.getPlanId());
            } catch (RuntimeException e) {
                // Nếu lỗi CSDL khi kiểm tra thì khóa tạm 3 trường cấu trúc cho an toàn
                hasSoldCards = true;
                DialogUtil.showError(this, e.getMessage());
            }

            txtPlanName.setText(editingPlan.getPlanName());
            for (int i = 0; i < CARD_TYPE_CODES.length; i++) {
                if (CARD_TYPE_CODES[i].equals(editingPlan.getCardType())) {
                    cbCardType.setSelectedIndex(i);
                    break;
                }
            }
            txtDuration.setText(String.valueOf(editingPlan.getDurationDays()));
            if (editingPlan.getSessionCount() != null) {
                txtSessions.setText(String.valueOf(editingPlan.getSessionCount()));
            } else {
                txtSessions.setText("");
            }
            txtListPrice.setText(String.valueOf(Math.round(editingPlan.getListPrice())));
            txtDiscount.setText(String.valueOf(editingPlan.getDiscountPercent()));
            txtBenefits.setText(editingPlan.getBenefits() == null ? "" : editingPlan.getBenefits());

            if (hasSoldCards) {
                cbCardType.setEnabled(false);
                txtDuration.setEnabled(false);
                txtSessions.setEnabled(false);
                lblLockNote.setVisible(true);
            }
        } else {
            cbCardType.setSelectedIndex(0);
            txtDiscount.setText("0");
        }

        updateSessionFieldState();
        updateSalePricePreview();
    }

    private void initListeners() {
        cbCardType.addActionListener(e -> updateSessionFieldState());

        DocumentListener priceListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateSalePricePreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateSalePricePreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateSalePricePreview();
            }
        };
        txtListPrice.getDocument().addDocumentListener(priceListener);
        txtDiscount.getDocument().addDocumentListener(priceListener);

        btnSave.addActionListener(e -> onSave());
        btnCancel.addActionListener(e -> dispose());
    }

    private String getSelectedCardTypeCode() {
        int index = cbCardType.getSelectedIndex();
        if (index < 0 || index >= CARD_TYPE_CODES.length) {
            return "";
        }
        return CARD_TYPE_CODES[index];
    }

    /**
     * Chỉ bật ô Số buổi khi chọn thẻ buổi (SESSION) và gói chưa bị khóa sửa cấu trúc.
     */
    private void updateSessionFieldState() {
        if (hasSoldCards) {
            txtSessions.setEnabled(false);
            return;
        }
        boolean isSession = MembershipPlan.TYPE_SESSION.equals(getSelectedCardTypeCode());
        txtSessions.setEnabled(isSession);
        if (!isSession) {
            txtSessions.setText("");
        }
    }

    /**
     * Tự động tính lại nhãn giá bán ngay khi gõ giá niêm yết hoặc ưu đãi.
     */
    private void updateSalePricePreview() {
        try {
            String priceText = txtListPrice.getText().trim();
            String discountText = txtDiscount.getText().trim();
            if (priceText.isEmpty() || discountText.isEmpty()) {
                lblSalePrice.setText("—");
                return;
            }
            long listPrice = Long.parseLong(priceText);
            int discount = Integer.parseInt(discountText);
            if (listPrice <= 0 || listPrice > 100_000_000L || discount < 0 || discount > 50) {
                lblSalePrice.setText("—");
                return;
            }
            double sellingPrice = planController.calculateSellingPrice(listPrice, discount);
            lblSalePrice.setText(MoneyUtil.format(sellingPrice));
        } catch (NumberFormatException e) {
            lblSalePrice.setText("—");
        }
    }

    private void onSave() {
        String cardType = getSelectedCardTypeCode();
        boolean ok;
        if (editingPlan == null) {
            ok = planController.addPlan(
                    this,
                    txtPlanName.getText(),
                    cardType,
                    txtDuration.getText(),
                    txtSessions.getText(),
                    txtListPrice.getText(),
                    txtDiscount.getText(),
                    txtBenefits.getText());
        } else {
            ok = planController.updatePlan(
                    this,
                    editingPlan.getPlanId(),
                    txtPlanName.getText(),
                    cardType,
                    txtDuration.getText(),
                    txtSessions.getText(),
                    txtListPrice.getText(),
                    txtDiscount.getText(),
                    txtBenefits.getText());
        }

        if (ok) {
            saved = true;
            dispose();
        }
    }
}
