package view;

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
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

public class ReportPanel extends JPanel {
    private static final Color BG_MAIN = new Color(245, 247, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color BORDER_COLOR = new Color(0xE2E8F0);
    private static final Color TEXT_PRIMARY = new Color(0x0F172A);
    private static final Color TEXT_SECONDARY = new Color(0x64748B);
    private static final Color PRIMARY_BLUE = new Color(0x2563EB);
    private static final Color EMERALD_GREEN = new Color(0x059669);
    private static final Color AMBER_ORANGE = new Color(0xD97706);
    private static final Color DANGER_RED = new Color(0xDC2626);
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
    private final NumberFormat currencyFormat = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
    public ReportPanel() {
        setLayout(new BorderLayout(0, 14));
        setPreferredSize(new Dimension(980, 670));
        setBackground(BG_MAIN);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        JPanel pnlFilterBar = new JPanel(new BorderLayout());
        pnlFilterBar.setBackground(CARD_BG);
        pnlFilterBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));
        JPanel pnlFilterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pnlFilterLeft.setOpaque(false);
        JLabel lblMonth = new JLabel("Tháng:");
        lblMonth.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblMonth.setForeground(TEXT_PRIMARY);
        String[] months = {
            "Tháng 1", "Tháng 2", "Tháng 3", "Tháng 4", "Tháng 5", "Tháng 6",
            "Tháng 7", "Tháng 8", "Tháng 9", "Tháng 10", "Tháng 11", "Tháng 12"
        };
        cbMonth = new JComboBox<>(months);
        cbMonth.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cbMonth.setPreferredSize(new Dimension(110, 32));
        cbMonth.setSelectedIndex(LocalDate.now().getMonthValue() - 1);

        JLabel lblYear = new JLabel("Năm:");
        lblYear.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblYear.setForeground(TEXT_PRIMARY);

        int currentYear = LocalDate.now().getYear();
        cbYear = new JComboBox<>(new Integer[]{currentYear - 1, currentYear, currentYear + 1});
        cbYear.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cbYear.setPreferredSize(new Dimension(90, 32));
        cbYear.setSelectedItem(currentYear);

        btnViewReport = new JButton("Xem thống kê");
        btnViewReport.setFont(new Font("Segoe UI", Font.BOLD, 13));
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
        btnExportCsv.setFont(new Font("Segoe UI", Font.BOLD, 13));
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

        JPanel pnlBody = new JPanel(new BorderLayout(0, 14));
        pnlBody.setOpaque(false);

        JPanel pnlCards = new JPanel(new GridLayout(1, 4, 14, 0));
        pnlCards.setOpaque(false);
        pnlCards.setPreferredSize(new Dimension(940, 96));

        lblRevenueValue = new JLabel("0 đ");
        lblNewCardsValue = new JLabel("0 thẻ");
        lblCheckInValue = new JLabel("0 lượt");
        lblExpiringValue = new JLabel("0 thẻ");

        pnlCards.add(createStatCard("DOANH THU THÁNG", lblRevenueValue, "Tổng thu đăng ký & gia hạn", PRIMARY_BLUE));
        pnlCards.add(createStatCard("SỐ THẺ MỚI", lblNewCardsValue, "Thẻ kích hoạt trong tháng", EMERALD_GREEN));
        pnlCards.add(createStatCard("LƯỢT TẬP & CAO ĐIỂM", lblCheckInValue, "Khung giờ đông: 17h00 - 19h00", AMBER_ORANGE));
        pnlCards.add(createStatCard("SỐ THẺ SẮP HẾT HẠN", lblExpiringValue, "Còn < 7 ngày hoặc <= 2 buổi", DANGER_RED));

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
                "Danh sách hội viên cần nhắc gia hạn thẻ tháng (< 7 ngày) hoặc thẻ buổi (<= 2 buổi)",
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

        btnViewReport.addActionListener(e -> refreshData());
        btnExportCsv.addActionListener(e -> {
            String selectedMonth = (String) cbMonth.getSelectedItem();
            Integer selectedYear = (Integer) cbYear.getSelectedItem();
            JOptionPane.showMessageDialog(
                    this,
                    "Giao diện xuất báo cáo CSV cho " + selectedMonth + "/" + selectedYear + " đã sẵn sàng.\n(Chức năng ghi file CSV chuẩn BOM UTF-8 sẽ kết nối DAO ở giai đoạn sau).",
                    "Thông báo",
                    JOptionPane.INFORMATION_MESSAGE
            );
        });

        refreshData();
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
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblTitle.setForeground(TEXT_SECONDARY);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblValue.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblValue.setForeground(TEXT_PRIMARY);
        lblValue.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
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
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblTitle.setForeground(TEXT_PRIMARY);

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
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
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT_PRIMARY);
        table.setRowHeight(30);
        table.setShowGrid(true);
        table.setGridColor(new Color(0xF1F5F9));
        table.setSelectionBackground(new Color(0xEFF6FF));
        table.setSelectionForeground(TEXT_PRIMARY);
        table.getTableHeader().setReorderingAllowed(false);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBackground(new Color(0xF8FAFC));
        header.setForeground(new Color(0x334155));
        header.setPreferredSize(new Dimension(0, 32));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
    }

    private void configureWarningTableColumns() {
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);

        int[] widths = {85, 80, 175, 110, 100, 105, 85, 170};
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
        remainRenderer.setFont(new Font("Segoe UI", Font.BOLD, 12));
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
        rankRenderer.setFont(new Font("Segoe UI", Font.BOLD, 13));
        rankRenderer.setForeground(PRIMARY_BLUE);

        tblTopMembers.getColumnModel().getColumn(0).setCellRenderer(rankRenderer);
        tblTopMembers.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);
        tblTopMembers.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
    }
    public void refreshData() {
        // Cập nhật 4 ô chỉ số tổng quan
        lblRevenueValue.setText(currencyFormat.format(14500000L) + " đ");
        lblNewCardsValue.setText("18 thẻ");
        lblCheckInValue.setText("342 lượt (17h - 19h)");
        lblExpiringValue.setText("3 thẻ");

        // Đổ 3 dòng dữ liệu mẫu vào Bảng 1: Cảnh báo thẻ sắp hết hạn / sắp hết buổi
        warningModel.setRowCount(0);
        warningModel.addRow(new Object[]{
            "THE002", "HV002", "Trần Thị Thu Hà", "0912345678",
            "Thẻ tháng", "02/12/2026", "5 ngày", "Thẻ tháng sắp hết hạn (< 7 ngày)"
        });
        warningModel.addRow(new Object[]{
            "THE004", "HV004", "Phạm Minh Tuấn", "0987654321",
            "Thẻ buổi", "15/01/2027", "1 buổi", "Thẻ buổi sắp hết lượt (<= 2 buổi)"
        });
        warningModel.addRow(new Object[]{
            "THE007", "HV007", "Lê Hoàng Nam", "0905112233",
            "Thẻ VIP", "30/11/2026", "3 ngày", "Thẻ VIP sắp hết hạn (< 7 ngày)"
        });
        topMembersModel.setRowCount(0);
        topMembersModel.addRow(new Object[]{"#1", "HV001", "Nguyễn Văn An", "26 lượt"});
        topMembersModel.addRow(new Object[]{"#2", "HV003", "Đỗ Lan Trinh", "23 lượt"});
        topMembersModel.addRow(new Object[]{"#3", "HV005", "Vũ Quang Huy", "19 lượt"});
    }
    private static class CsvExportIcon implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            // Mũi tên tải xuống
            g2.fillRect(x + 6, y + 1, 2, 7);
            int[] xPts = {x + 3, x + 11, x + 7};
            int[] yPts = {y + 6, y + 6, y + 10};
            g2.fillPolygon(xPts, yPts, 3);
            // Khay chứa bên dưới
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