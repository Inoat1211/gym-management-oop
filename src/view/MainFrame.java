package view;

import util.SessionContext;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class MainFrame extends JFrame {
    private static final Color SIDEBAR_BG = new Color(0x1E293B);       
    private static final Color BTN_INACTIVE_BG = new Color(0x1E293B);  
    private static final Color BTN_HOVER_BG = new Color(0x334155);     
    private static final Color BTN_ACTIVE_BG = new Color(0x2563EB);    
    private static final Color TEXT_ACTIVE = Color.WHITE;
    private static final Color TEXT_INACTIVE = new Color(0xCBD5E1);

    private CardLayout cardLayout;
    private JPanel pnlContent;
    private JLabel lblPageTitle;

    private MemberPanel memberPanel;
    private MemberLookupPanel memberLookupPanel;
    private PlanPanel planPanel;
    private CardPanel cardPanel;
    private CheckInPanel checkInPanel;
    private PaymentPanel paymentPanel;
    private ReportPanel reportPanel;

    private JButton btnMember;
    private JButton btnMemberLookup;
    private JButton btnPlan;
    private JButton btnCard;
    private JButton btnCheckIn;
    private JButton btnPayment;
    private JButton btnReport;
    private JButton activeMenuButton;

    private JComboBox<String> cbRole;
    private String currentRole = "MANAGER";

    public MainFrame() {
        setTitle("Hệ thống Quản lý Phòng Gym");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setLayout(new BorderLayout());
        JPanel pnlSidebar = new JPanel();
        pnlSidebar.setLayout(new BoxLayout(pnlSidebar, BoxLayout.Y_AXIS));
        pnlSidebar.setPreferredSize(new Dimension(220, 720));
        pnlSidebar.setBackground(SIDEBAR_BG);
        pnlSidebar.setBorder(BorderFactory.createEmptyBorder(24, 14, 24, 14));
        JLabel lblLogo = new JLabel("GYM MANAGER");
        lblLogo.setForeground(Color.WHITE);
        lblLogo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblLogo.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlSidebar.add(lblLogo);
        JLabel lblSubLogo = new JLabel("Phần mềm quản lý hội viên");
        lblSubLogo.setForeground(new Color(0x94A3B8));
        lblSubLogo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSubLogo.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlSidebar.add(Box.createRigidArea(new Dimension(0, 4)));
        pnlSidebar.add(lblSubLogo);
        pnlSidebar.add(Box.createRigidArea(new Dimension(0, 32)));
        btnMember = createMenuButton("Quản lý hội viên");
        btnMemberLookup = createMenuButton("Tra cứu hội viên");
        btnPlan = createMenuButton("Quản lý gói tập");
        btnCard = createMenuButton("Quản lý thẻ tập");
        btnCheckIn = createMenuButton("Check-in / Check-out");
        btnPayment = createMenuButton("Hóa đơn & hoàn tiền");
        btnReport = createMenuButton("Thống kê & Báo cáo");
        pnlSidebar.add(btnMember);
        pnlSidebar.add(Box.createRigidArea(new Dimension(0, 10)));
        pnlSidebar.add(btnMemberLookup);
        pnlSidebar.add(Box.createRigidArea(new Dimension(0, 10)));
        pnlSidebar.add(btnPlan);
        pnlSidebar.add(Box.createRigidArea(new Dimension(0, 10)));
        pnlSidebar.add(btnCard);
        pnlSidebar.add(Box.createRigidArea(new Dimension(0, 10)));
        pnlSidebar.add(btnCheckIn);
        pnlSidebar.add(Box.createRigidArea(new Dimension(0, 10)));
        pnlSidebar.add(btnPayment);
        pnlSidebar.add(Box.createRigidArea(new Dimension(0, 10)));
        pnlSidebar.add(btnReport);
        add(pnlSidebar, BorderLayout.WEST);
        JPanel pnlRight = new JPanel(new BorderLayout());
        pnlRight.setPreferredSize(new Dimension(980, 720));
        JPanel pnlHeader = new JPanel(new BorderLayout());
        pnlHeader.setPreferredSize(new Dimension(980, 50));
        pnlHeader.setBackground(Color.WHITE);
        pnlHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xE2E8F0)),
                BorderFactory.createEmptyBorder(0, 20, 0, 20)
        ));
        lblPageTitle = new JLabel("Quản lý hội viên");
        lblPageTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblPageTitle.setForeground(new Color(0x0F172A));
        pnlHeader.add(lblPageTitle, BorderLayout.WEST);
        JPanel pnlRoleBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 11));
        pnlRoleBox.setOpaque(false);
        JLabel lblRole = new JLabel("Vai trò:");
        lblRole.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblRole.setForeground(new Color(0x475569));
        cbRole = new JComboBox<>(new String[]{"Hội viên", "Lễ tân", "Quản lý"});
        cbRole.setFont(new Font("Segoe UI", Font.BOLD, 13));
        cbRole.setPreferredSize(new Dimension(120, 28));
        cbRole.setFocusable(false);
        pnlRoleBox.add(lblRole);
        pnlRoleBox.add(cbRole);
        pnlHeader.add(pnlRoleBox, BorderLayout.EAST);
        pnlRight.add(pnlHeader, BorderLayout.NORTH);

        cardLayout = new CardLayout();
        pnlContent = new JPanel(cardLayout);
        pnlContent.setPreferredSize(new Dimension(980, 670));

        memberPanel = new MemberPanel();
        memberLookupPanel = new MemberLookupPanel();
        planPanel = new PlanPanel();
        cardPanel = new CardPanel();
        checkInPanel = new CheckInPanel();
        paymentPanel = new PaymentPanel();
        reportPanel = new ReportPanel();

        pnlContent.add(memberPanel, "MEMBER");
        pnlContent.add(memberLookupPanel, "LOOKUP");
        pnlContent.add(planPanel, "PLAN");
        pnlContent.add(cardPanel, "CARD");
        pnlContent.add(checkInPanel, "CHECKIN");
        pnlContent.add(paymentPanel, "PAYMENT");
        pnlContent.add(reportPanel, "REPORT");

        pnlRight.add(pnlContent, BorderLayout.CENTER);
        add(pnlRight, BorderLayout.CENTER);

        initEvents();
        cbRole.setSelectedItem("Quản lý");
        applyRole("Quản lý");
        switchTab("MEMBER", "Quản lý hội viên", btnMember);
        pack();
        setLocationRelativeTo(null);
    }

    private JButton createMenuButton(String text) {
        JButton btn = new JButton(text);
        btn.setMaximumSize(new Dimension(192, 42));
        btn.setPreferredSize(new Dimension(192, 42));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setForeground(TEXT_INACTIVE);
        btn.setBackground(BTN_INACTIVE_BG);
        btn.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled() && btn != activeMenuButton) {
                    btn.setBackground(BTN_HOVER_BG);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (btn.isEnabled() && btn != activeMenuButton) {
                    btn.setBackground(BTN_INACTIVE_BG);
                }
            }
        });

        return btn;
    }

    private void updateActiveButton(JButton selectedBtn) {
        activeMenuButton = selectedBtn;
        JButton[] allButtons = {btnMember, btnMemberLookup, btnPlan, btnCard,
                btnCheckIn, btnPayment, btnReport};
        for (JButton btn : allButtons) {
            if (btn == selectedBtn) {
                btn.setBackground(BTN_ACTIVE_BG);
                btn.setForeground(TEXT_ACTIVE);
            } else {
                btn.setBackground(BTN_INACTIVE_BG);
                btn.setForeground(TEXT_INACTIVE);
            }
        }
    }

    private void initEvents() {
        btnMember.addActionListener(e -> switchTab("MEMBER", "Quản lý hội viên", btnMember));
        btnMemberLookup.addActionListener(e -> switchTab("LOOKUP", "Tra cứu hội viên", btnMemberLookup));
        btnPlan.addActionListener(e -> switchTab("PLAN", "Quản lý gói tập", btnPlan));
        btnCard.addActionListener(e -> switchTab("CARD", "Quản lý thẻ tập", btnCard));
        btnCheckIn.addActionListener(e -> switchTab("CHECKIN", "Check-in / Check-out", btnCheckIn));
        btnPayment.addActionListener(e -> switchTab("PAYMENT", "Hóa đơn & hoàn tiền", btnPayment));
        btnReport.addActionListener(e -> switchTab("REPORT", "Thống kê & Báo cáo", btnReport));

        cbRole.addActionListener(e -> applyRole((String) cbRole.getSelectedItem()));
    }

    /**
     * Bật hoặc tắt các mục menu theo vai trò đang chọn, theo Bảng 1.5 của Chương 1.
     * Hội viên chỉ được dùng màn hình tra cứu của chính mình; Lễ tân dùng mọi màn
     * hình trừ Thống kê; Quản lý dùng tất cả.
     */
    private void applyRole(String roleLabel) {
        if ("Hội viên".equals(roleLabel)) {
            currentRole = "MEMBER";
        } else if ("Lễ tân".equals(roleLabel)) {
            currentRole = "RECEPTIONIST";
        } else {
            currentRole = "MANAGER";
        }

        // Báo vai trò mới cho SessionContext. BẮT BUỘC phải có dòng này: mọi Controller
        // đều hỏi SessionContext chứ không hỏi MainFrame, mà SessionContext mặc định là
        // "MEMBER". Thiếu nó thì dù hộp chọn đang là Quản lý, các màn hình vẫn tưởng
        // người dùng là Hội viên nên khóa sạch nút (mục 1.4.9 của Chương 1).
        SessionContext.setCurrentRole(currentRole);

        boolean isMember = "MEMBER".equals(currentRole);
        boolean isManager = "MANAGER".equals(currentRole);

        btnMember.setEnabled(!isMember);
        // Hội viên VẪN xem được bảng giá gói tập: Bảng 1.5 ghi "Xem bảng giá gói tập |
        // Hội viên: Có", và Bảng 3.12 ghi PlanPanel với vai trò Hội viên là "Chỉ xem bảng
        // giá" chứ không phải Ẩn. Việc khóa ba nút Thêm, Sửa, Ngừng bán là của PlanPanel.
        btnPlan.setEnabled(true);
        btnCard.setEnabled(!isMember);
        btnCheckIn.setEnabled(!isMember);
        btnPayment.setEnabled(!isMember);
        btnMemberLookup.setEnabled(true);
        btnReport.setEnabled(isManager);

        if (isMember) {
            switchTab("LOOKUP", "Tra cứu hội viên", btnMemberLookup);
        } else if (!isManager && activeMenuButton == btnReport) {
            switchTab("MEMBER", "Quản lý hội viên", btnMember);
        } else if (activeMenuButton == btnMemberLookup) {
            switchTab("MEMBER", "Quản lý hội viên", btnMember);
        } else {
            // Ở lại đúng màn hình đang mở, nhưng VẪN phải nạp lại nó. Mỗi panel tự ẩn
            // hiện nút theo vai trò ngay trong refreshData(), nên không gọi thì đổi từ
            // Quản lý sang Lễ tân mà ba nút Thêm, Sửa, Ngừng bán của màn Gói tập vẫn còn
            // nguyên trên màn hình (bấm vào thì Controller chặn, nhưng nhìn là sai).
            refreshActivePanel();
        }
    }

    /**
     * Mở màn hình Thẻ tập và tra sẵn thẻ của một hội viên theo số điện thoại.
     * MemberPanel gọi hàm này khi bấm nút "Xem thẻ", nhờ vậy sau khi thêm hội viên mới
     * là bán thẻ được ngay mà không phải gõ lại số (Bảng 2.4a: UC-01 thường kéo sang UC-07).
     */
    public void showCardsOfMember(String phone) {
        switchTab("CARD", "Quản lý thẻ tập", btnCard);
        cardPanel.showCardsOf(phone);
    }

    /** Nạp lại đúng panel đang hiển thị, dùng khi đổi vai trò mà không chuyển màn hình. */
    private void refreshActivePanel() {
        if (activeMenuButton == btnMember) {
            memberPanel.refreshData();
        } else if (activeMenuButton == btnMemberLookup) {
            memberLookupPanel.refreshData();
        } else if (activeMenuButton == btnPlan) {
            planPanel.refreshData();
        } else if (activeMenuButton == btnCard) {
            cardPanel.refreshData();
        } else if (activeMenuButton == btnCheckIn) {
            checkInPanel.refreshData();
        } else if (activeMenuButton == btnPayment) {
            paymentPanel.refreshData();
        } else if (activeMenuButton == btnReport) {
            reportPanel.refreshData();
        }
    }
    private void switchTab(String cardName, String pageTitle, JButton menuButton) {
        cardLayout.show(pnlContent, cardName);
        lblPageTitle.setText(pageTitle);
        updateActiveButton(menuButton);
        switch (cardName) {
            case "MEMBER":
                memberPanel.refreshData();
                break;
            case "LOOKUP":
                memberLookupPanel.refreshData();
                break;
            case "PLAN":
                planPanel.refreshData();
                break;
            case "CARD":
                cardPanel.refreshData();
                break;
            case "CHECKIN":
                checkInPanel.refreshData();
                break;
            case "PAYMENT":
                paymentPanel.refreshData();
                break;
            case "REPORT":
                reportPanel.refreshData();
                break;
        }
    }

    public String getCurrentRole() {
        return currentRole;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new MainFrame().setVisible(true);
        });
    }
}