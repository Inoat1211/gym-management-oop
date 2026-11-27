package view;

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
    private CardPanel cardPanel;
    private CheckInPanel checkInPanel;
    private ReportPanel reportPanel;

    private JButton btnMember;
    private JButton btnCard;
    private JButton btnCheckIn;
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
        btnCard = createMenuButton("Quản lý thẻ tập");
        btnCheckIn = createMenuButton("Check-in / Check-out");
        btnReport = createMenuButton("Thống kê & Báo cáo");
        pnlSidebar.add(btnMember);
        pnlSidebar.add(Box.createRigidArea(new Dimension(0, 10)));
        pnlSidebar.add(btnCard);
        pnlSidebar.add(Box.createRigidArea(new Dimension(0, 10)));
        pnlSidebar.add(btnCheckIn);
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
        cbRole = new JComboBox<>(new String[]{"Lễ tân", "Quản lý"});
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
        cardPanel = new CardPanel();
        checkInPanel = new CheckInPanel();
        reportPanel = new ReportPanel();

        pnlContent.add(memberPanel, "MEMBER");
        pnlContent.add(cardPanel, "CARD");
        pnlContent.add(checkInPanel, "CHECKIN");
        pnlContent.add(reportPanel, "REPORT");

        pnlRight.add(pnlContent, BorderLayout.CENTER);
        add(pnlRight, BorderLayout.CENTER);

        initEvents();
        cbRole.setSelectedItem("Quản lý");
        currentRole = "MANAGER";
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
        JButton[] allButtons = {btnMember, btnCard, btnCheckIn, btnReport};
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
        btnCard.addActionListener(e -> switchTab("CARD", "Quản lý thẻ tập", btnCard));
        btnCheckIn.addActionListener(e -> switchTab("CHECKIN", "Check-in / Check-out", btnCheckIn));
        btnReport.addActionListener(e -> switchTab("REPORT", "Thống kê & Báo cáo", btnReport));

        cbRole.addActionListener(e -> {
            String roleLabel = (String) cbRole.getSelectedItem();
            boolean isManager = "Quản lý".equals(roleLabel);

            currentRole = isManager ? "MANAGER" : "RECEPTIONIST";
            btnReport.setEnabled(isManager);
            if (!isManager && activeMenuButton == btnReport) {
                switchTab("MEMBER", "Quản lý hội viên", btnMember);
            }
        });
    }
    private void switchTab(String cardName, String pageTitle, JButton menuButton) {
        cardLayout.show(pnlContent, cardName);
        lblPageTitle.setText(pageTitle);
        updateActiveButton(menuButton);
        switch (cardName) {
            case "MEMBER":
                memberPanel.refreshData();
                break;
            case "CARD":
                cardPanel.refreshData();
                break;
            case "CHECKIN":
                checkInPanel.refreshData();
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