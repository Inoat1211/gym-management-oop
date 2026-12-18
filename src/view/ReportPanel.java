package view;

import controller.ReportController;
import exception.InvalidDataException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import model.MembershipCard;
import util.DialogUtil;
import util.SessionContext;
import util.UIConstants;

public class ReportPanel extends JPanel {

    // Mọi cỡ chữ đều dẫn xuất từ UIConstants.FONT_NORMAL bằng deriveFont, KHÔNG viết
    // new Font("Segoe UI", ...). Quy ước mục 5 bắt font phải tự lùi về SansSerif khi máy
    // không có Segoe UI; gõ thẳng tên font là bỏ qua cơ chế đó, chạy trên macOS hay Linux
    // sẽ ra một font khác hẳn các màn hình còn lại.
    private static final Color BG_MAIN = UIConstants.COLOR_BG;
    private static final Color CARD_BG = Color.WHITE;
    private static final Color BORDER_COLOR = new Color(0xE2E8F0);
    private static final Color TEXT_PRIMARY = new Color(0x0F172A);
    private static final Color TEXT_SECONDARY = UIConstants.COLOR_STATUS_NONE;
    private static final Color PRIMARY_BLUE = new Color(0x2563EB);
    private static final Color EMERALD_GREEN = new Color(0x059669);
    private static final Color AMBER_ORANGE = new Color(0xD97706);
    private static final Color DANGER_RED = UIConstants.COLOR_STATUS_ERROR;

    private final ReportController reportController;
    private final NumberFormat currencyFormat = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));

    private JComboBox<String> cbMonth;
    private JComboBox<Integer> cbYear;
    private JButton btnViewReport;
    private JButton btnExportCsv;
    private JLabel lblRevenueValue;
    private JLabel lblNewCardsValue;
    private JLabel lblCheckInValue;
    private JLabel lblExpiringValue;
    private JTable tblWarning;
    private DefaultTableModel warningModel;
    private JTable tblTopMembers;
    private DefaultTableModel topMembersModel;

    public ReportPanel() {
        this.reportController = new ReportController();

        setLayout(new BorderLayout(0, 14));
        setPreferredSize(new Dimension(980, 670));
        setBackground(BG_MAIN);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        // Thanh lọc tháng / năm và các nút thao tác
        JPanel pnlFilterBar = new JPanel(new BorderLayout());
        pnlFilterBar.setBackground(CARD_BG);
        pnlFilterBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));

        JPanel pnlFilterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pnlFilterLeft.setOpaque(false);

        JLabel lblMonth = new JLabel("Tháng:");
        lblMonth.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD, 13f));
        lblMonth.setForeground(TEXT_PRIMARY);

        String[] months = {
            "Tháng 1", "Tháng 2", "Tháng 3", "Tháng 4", "Tháng 5", "Tháng 6",
            "Tháng 7", "Tháng 8", "Tháng 9", "Tháng 10", "Tháng 11", "Tháng 12"
        };
        cbMonth = new JComboBox<>(months);
        cbMonth.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.PLAIN, 13f));
        cbMonth.setPreferredSize(new Dimension(110, 32));
        cbMonth.setSelectedIndex(LocalDate.now().getMonthValue() - 1);

        JLabel lblYear = new JLabel("Năm:");
        lblYear.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD, 13f));
        lblYear.setForeground(TEXT_PRIMARY);

        int currentYear = LocalDate.now().getYear();
        cbYear = new JComboBox<>(new Integer[]{currentYear - 1, currentYear, currentYear + 1});
        cbYear.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.PLAIN, 13f));
        cbYear.setPreferredSize(new Dimension(90, 32));
        cbYear.setSelectedItem(currentYear);

        btnViewReport = new JButton("Xem thống kê");
        btnViewReport.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD, 13f));
        btnViewReport.setForeground(Color.WHITE);
        btnViewReport.setBackground(PRIMARY_BLUE);
        btnViewReport.setPreferredSize(new Dimension(130, 32));
        btnViewReport.setFocusPainted(false);
        btnViewReport.setBorderPainted(false);
        btnViewReport.setOpaque(true);
        btnViewReport.setCursor(new Cursor(Cursor.HAND_CURSOR));

        pnlFilterLeft.add(lblMonth);
        pnlFilterLeft.add(cbMonth);
        pnlFilterLeft.add(Box.createHorizontalStrut(4));
        pnlFilterLeft.add(lblYear);
        pnlFilterLeft.add(cbYear);
        pnlFilterLeft.add(Box.createHorizontalStrut(6));
        pnlFilterLeft.add(btnViewReport);

        btnExportCsv = new JButton("Xuất báo cáo CSV", new CsvExportIcon());
        btnExportCsv.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD, 13f));
        btnExportCsv.setForeground(Color.WHITE);
        btnExportCsv.setBackground(EMERALD_GREEN);
        btnExportCsv.setPreferredSize(new Dimension(170, 32));
        btnExportCsv.setIconTextGap(8);
        btnExportCsv.setFocusPainted(false);
        btnExportCsv.setBorderPainted(false);
        btnExportCsv.setOpaque(true);
        btnExportCsv.setCursor(new Cursor(Cursor.HAND_CURSOR));

        pnlFilterBar.add(pnlFilterLeft, BorderLayout.WEST);
        pnlFilterBar.add(btnExportCsv, BorderLayout.EAST);
        add(pnlFilterBar, BorderLayout.NORTH);

        // Phần nội dung chính gồm 4 ô chỉ số và 2 bảng
        JPanel pnlBody = new JPanel(new BorderLayout(0, 14));
        pnlBody.setOpaque(false);

        JPanel pnlCards = new JPanel(new GridLayout(1, 4, 14, 0));
        pnlCards.setOpaque(false);
        pnlCards.setPreferredSize(new Dimension(940, 96));

        lblRevenueValue = new JLabel("0 đ");
        lblNewCardsValue = new JLabel("0 thẻ");
        lblCheckInValue = new JLabel("0 lượt");
        lblExpiringValue = new JLabel("0 thẻ");

        pnlCards.add(createStatCard("DOANH THU THÁNG", lblRevenueValue, "Doanh thu thuần (thu - hoàn)", PRIMARY_BLUE));
        pnlCards.add(createStatCard("SỐ THẺ MỚI", lblNewCardsValue, "Thẻ bán mới (bỏ thẻ đã hủy)", EMERALD_GREEN));
        pnlCards.add(createStatCard("LƯỢT TẬP & CAO ĐIỂM", lblCheckInValue, "Tổng lượt check-in & giờ đông", AMBER_ORANGE));
        pnlCards.add(createStatCard("SỐ THẺ SẮP HẾT HẠN", lblExpiringValue, "Còn <= 7 ngày hoặc <= 2 buổi", DANGER_RED));

        // Giảm nhẹ cỡ chữ ô thứ 3 để chuỗi "74 lượt, 17:00-19:00" không bị cắt dấu ...
        lblCheckInValue.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD, 16f));

        pnlBody.add(pnlCards, BorderLayout.NORTH);

        JPanel pnlTables = new JPanel(new GridLayout(2, 1, 0, 14));
        pnlTables.setOpaque(false);

        String[] warningColumns = {
            "Mã thẻ", "Mã HV", "Tên hội viên", "SĐT", "Loại thẻ", "Ngày hết hạn", "Còn lại", "Lý do"
        };
        warningModel = new DefaultTableModel(warningColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblWarning = new JTable(warningModel);
        styleTable(tblWarning);
        configureWarningTableColumns();

        JPanel pnlWarningSection = createTableCard(
                "Cảnh báo thẻ sắp hết hạn / sắp hết buổi",
                "Danh sách hội viên cần nhắc gia hạn thẻ còn <= 7 ngày hoặc thẻ buổi còn <= 2 buổi",
                tblWarning
        );

        String[] topColumns = {
            "Hạng", "Mã HV", "Tên hội viên", "Số lượt tập"
        };
        topMembersModel = new DefaultTableModel(topColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblTopMembers = new JTable(topMembersModel);
        styleTable(tblTopMembers);
        configureTopMembersTableColumns();

        JPanel pnlTopSection = createTableCard(
                "Top 5 hội viên chăm chỉ nhất",
                "Xếp hạng hội viên có tần suất check-in tập luyện cao nhất trong tháng",
                tblTopMembers
        );

        pnlTables.add(pnlWarningSection);
        pnlTables.add(pnlTopSection);
        pnlBody.add(pnlTables, BorderLayout.CENTER);

        add(pnlBody, BorderLayout.CENTER);

        // Nút Xem thống kê gọi lại refreshData() theo tháng / năm đang chọn
        btnViewReport.addActionListener(e -> refreshData());

        // Nút Xuất báo cáo CSV gọi ReportController
        btnExportCsv.addActionListener(e -> {
            int month = cbMonth.getSelectedIndex() + 1;
            int year = (Integer) cbYear.getSelectedItem();
            reportController.exportMonthlyReportCsv(this, month, year);
        });

        refreshData();
    }

    /**
     * Nạp dữ liệu thống kê thật từ ReportController theo tháng và năm đang chọn.
     */
    public void refreshData() {
        // Khi MainFrame mới khởi tạo, SessionContext vẫn mặc định là "MEMBER" nên chưa gọi DAO.
        // Khi Quản lý bấm vào tab Thống kê & Báo cáo, MainFrame sẽ gọi lại hàm này.
        if (!SessionContext.isManager()) {
            return;
        }

        int month = cbMonth.getSelectedIndex() + 1;
        int year = (Integer) cbYear.getSelectedItem();
        LocalDate today = LocalDate.now();

        // Xóa dữ liệu cũ trước khi tải mới
        lblRevenueValue.setText("0 đ");
        lblNewCardsValue.setText("0 thẻ");
        lblCheckInValue.setText("0 lượt");
        lblExpiringValue.setText("0 thẻ");
        warningModel.setRowCount(0);
        topMembersModel.setRowCount(0);

        try {
            // 1. Ô doanh thu thuần
            long netRevenue = reportController.getNetRevenue(month, year);
            lblRevenueValue.setText(currencyFormat.format(netRevenue) + " đ");

            // 2. Ô số thẻ bán mới
            int newCards = reportController.countNewCards(month, year);
            lblNewCardsValue.setText(newCards + " thẻ");

            // 3. Ô lượt tập & khung giờ cao điểm (xử lý khi tháng không có lượt tập nào)
            int totalVisits = reportController.countVisits(month, year);
            String busiestHour = reportController.getBusiestHourRange(month, year);
            if (busiestHour == null || busiestHour.isEmpty()) {
                lblCheckInValue.setText(totalVisits + " lượt");
            } else {
                lblCheckInValue.setText(totalVisits + " lượt, " + busiestHour);
            }

            // 4. Ô số thẻ sắp hết hạn & Bảng 1: Cảnh báo gia hạn
            List<MembershipCard> alerts = reportController.findRenewAlerts(today);
            lblExpiringValue.setText(alerts.size() + " thẻ");

            for (MembershipCard card : alerts) {
                String[] memberInfo = reportController.getMemberNameAndPhone(card.getMemberId());
                String memberName = memberInfo[0];
                String phone = memberInfo[1];

                long daysLeft = card.getRemainingDays(today);
                boolean expiringSoon = daysLeft <= 7;
                boolean lowSessions = MembershipCard.TYPE_SESSION.equals(card.getCardType())
                        && card.getRemainingSessions() != null
                        && card.getRemainingSessions() <= 2;

                String remainText;
                String reasonText;
                if (expiringSoon && lowSessions) {
                    remainText = daysLeft + " ngày / " + card.getRemainingSessions() + " buổi";
                    reasonText = card.getCardTypeName() + " sắp hết hạn (<= 7 ngày) và sắp hết buổi (<= 2 buổi)";
                } else if (lowSessions) {
                    remainText = card.getRemainingSessions() + " buổi";
                    reasonText = "Thẻ buổi sắp hết lượt (<= 2 buổi)";
                } else {
                    remainText = daysLeft + " ngày";
                    reasonText = card.getCardTypeName() + " sắp hết hạn (<= 7 ngày)";
                }

                warningModel.addRow(new Object[]{
                    card.getCardId(),
                    card.getMemberId(),
                    memberName,
                    phone,
                    card.getCardTypeName(),
                    card.getEndDate().format(UIConstants.DATE_FORMAT),
                    remainText,
                    reasonText
                });
            }

            // 5. Bảng 2: Top 5 hội viên chăm chỉ nhất
            // Mỗi Object[] gồm: {member_id, full_name, phone, visit_count}
            List<Object[]> topMembers = reportController.findTop5Members(month, year);
            for (int i = 0; i < topMembers.size(); i++) {
                Object[] row = topMembers.get(i);
                topMembersModel.addRow(new Object[]{
                    "#" + (i + 1),
                    row[0],            // member_id
                    row[1],            // full_name
                    row[3] + " lượt"   // visit_count (row[2] là số điện thoại)
                });
            }
        } catch (InvalidDataException | RuntimeException e) {
            DialogUtil.showError(this, e.getMessage());
        }
    }

    private JPanel createStatCard(String title, JLabel lblValue, String subtitle, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createMatteBorder(0, 4, 0, 0, accentColor)
        ));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD, 11f));
        lblTitle.setForeground(TEXT_SECONDARY);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblValue.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD, 20f));
        lblValue.setForeground(TEXT_PRIMARY);
        lblValue.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.PLAIN, 11f));
        lblSub.setForeground(accentColor);
        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(lblTitle);
        content.add(Box.createVerticalStrut(6));
        content.add(lblValue);
        content.add(Box.createVerticalStrut(4));
        content.add(lblSub);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel createTableCard(String title, String subtitle, JTable table) {
        JPanel container = new JPanel(new BorderLayout(0, 8));
        container.setBackground(CARD_BG);
        container.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD, 14f));
        lblTitle.setForeground(TEXT_PRIMARY);

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.PLAIN, 12f));
        lblSub.setForeground(TEXT_SECONDARY);

        header.add(lblTitle, BorderLayout.WEST);
        header.add(lblSub, BorderLayout.EAST);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        scrollPane.getViewport().setBackground(Color.WHITE);

        container.add(header, BorderLayout.NORTH);
        container.add(scrollPane, BorderLayout.CENTER);
        return container;
    }

    private void styleTable(JTable table) {
        table.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.PLAIN, 13f));
        table.setForeground(TEXT_PRIMARY);
        table.setRowHeight(30);
        table.setShowGrid(true);
        table.setGridColor(new Color(0xF1F5F9));
        table.setSelectionBackground(new Color(0xEFF6FF));
        table.setSelectionForeground(TEXT_PRIMARY);
        table.getTableHeader().setReorderingAllowed(false);

        JTableHeader header = table.getTableHeader();
        header.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD, 12f));
        header.setBackground(new Color(0xF8FAFC));
        header.setForeground(new Color(0x334155));
        header.setPreferredSize(new Dimension(0, 32));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
    }

    private void configureWarningTableColumns() {
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);

        int[] widths = {75, 70, 150, 105, 85, 100, 105, 220};
        for (int i = 0; i < widths.length; i++) {
            tblWarning.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        tblWarning.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        tblWarning.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);
        tblWarning.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        tblWarning.getColumnModel().getColumn(4).setCellRenderer(centerRenderer);
        tblWarning.getColumnModel().getColumn(5).setCellRenderer(centerRenderer);

        DefaultTableCellRenderer remainRenderer = new DefaultTableCellRenderer();
        remainRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        remainRenderer.setForeground(DANGER_RED);
        remainRenderer.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD, 12f));
        tblWarning.getColumnModel().getColumn(6).setCellRenderer(remainRenderer);
    }

    private void configureTopMembersTableColumns() {
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);

        int[] widths = {100, 150, 420, 180};
        for (int i = 0; i < widths.length; i++) {
            tblTopMembers.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        DefaultTableCellRenderer rankRenderer = new DefaultTableCellRenderer();
        rankRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        rankRenderer.setFont(UIConstants.FONT_NORMAL.deriveFont(Font.BOLD, 13f));
        rankRenderer.setForeground(PRIMARY_BLUE);

        tblTopMembers.getColumnModel().getColumn(0).setCellRenderer(rankRenderer);
        tblTopMembers.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);
        tblTopMembers.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
    }

    private static class CsvExportIcon implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 6, y + 1, 2, 7);
            int[] xPts = {x + 3, x + 11, x + 7};
            int[] yPts = {y + 6, y + 6, y + 10};
            g2.fillPolygon(xPts, yPts, 3);
            g2.fillRect(x + 2, y + 11, 10, 2);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 14;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }
    }
}
