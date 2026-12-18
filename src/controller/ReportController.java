package controller;

import dao.ReportDAO;
import exception.InvalidDataException;
import java.awt.Component;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import model.MembershipCard;
import util.DialogUtil;
import util.SessionContext;
import util.UIConstants;

public class ReportController {

    private final ReportDAO reportDAO;

    public ReportController() {
        this.reportDAO = new ReportDAO();
    }

    public long getNetRevenue(int month, int year) throws InvalidDataException {
        checkManagerRole();
        validateMonthYear(month, year);
        return reportDAO.getNetRevenue(month, year);
    }

    public int countNewCards(int month, int year) throws InvalidDataException {
        checkManagerRole();
        validateMonthYear(month, year);
        return reportDAO.countNewCards(month, year);
    }

    public Map<String, Object[]> getCardStatsByType(int month, int year) throws InvalidDataException {
        checkManagerRole();
        validateMonthYear(month, year);
        return reportDAO.getCardStatsByType(month, year);
    }

    public int countVisits(int month, int year) throws InvalidDataException {
        checkManagerRole();
        validateMonthYear(month, year);
        return reportDAO.countVisits(month, year);
    }

    public String getBusiestHourRange(int month, int year) throws InvalidDataException {
        checkManagerRole();
        validateMonthYear(month, year);
        return reportDAO.getBusiestHourRange(month, year);
    }

    public List<MembershipCard> findRenewAlerts(LocalDate today) throws InvalidDataException {
        checkManagerRole();
        if (today == null) {
            today = LocalDate.now();
        }
        return reportDAO.findRenewAlerts(today);
    }

    public List<Object[]> findTop5Members(int month, int year) throws InvalidDataException {
        checkManagerRole();
        validateMonthYear(month, year);
        return reportDAO.findTop5Members(month, year);
    }

    public String[] getMemberNameAndPhone(String memberId) throws InvalidDataException {
        checkManagerRole();
        return reportDAO.getMemberNameAndPhone(memberId);
    }

    /**
     * Xuất báo cáo thống kê tháng ra tệp CSV chuẩn UTF-8 có BOM (\uFEFF)
     * để Microsoft Excel hiển thị đúng dấu tiếng Việt.
     */
    public boolean exportMonthlyReportCsv(Component parent, int month, int year) {
        try {
            checkManagerRole();
            validateMonthYear(month, year);

            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Lưu báo cáo thống kê tháng " + month + "/" + year);
            chooser.setFileFilter(new FileNameExtensionFilter("Tệp CSV (*.csv)", "csv"));
            chooser.setSelectedFile(new File(String.format("bao_cao_thang_%02d_%d.csv", month, year)));

            int choice = chooser.showSaveDialog(parent);
            if (choice != JFileChooser.APPROVE_OPTION) {
                return false;
            }

            File file = chooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".csv")) {
                file = new File(file.getParentFile(), file.getName() + ".csv");
            }
            if (file.exists() && !DialogUtil.showConfirm(parent,
                    "Tệp \"" + file.getName() + "\" đã tồn tại. Bạn có muốn ghi đè không?")) {
                return false;
            }

            long netRevenue = reportDAO.getNetRevenue(month, year);
            int newCards = reportDAO.countNewCards(month, year);
            int totalVisits = reportDAO.countVisits(month, year);
            String busiestHour = reportDAO.getBusiestHourRange(month, year);
            if (busiestHour.isEmpty()) {
                busiestHour = "Chưa có dữ liệu";
            }
            List<MembershipCard> renewAlerts = reportDAO.findRenewAlerts(LocalDate.now());
            Map<String, Object[]> statsByType = reportDAO.getCardStatsByType(month, year);
            List<Object[]> payments = reportDAO.findMonthlyPaymentsForCsv(month, year);
            List<Object[]> visits = reportDAO.findMonthlyVisitsForCsv(month, year);

            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
                // Ghi BOM UTF-8 ở đầu tệp để Excel không bị lỗi font tiếng Việt
                writer.write('\uFEFF');

                writeLine(writer, "BÁO CÁO THỐNG KÊ THÁNG " + String.format("%02d/%d", month, year));
                writeLine(writer, "Doanh thu thuần (đồng)," + netRevenue);
                writeLine(writer, "Số thẻ bán mới (bỏ thẻ đã hủy)," + newCards);
                writeLine(writer, "Tổng lượt đến tập," + totalVisits);
                writeLine(writer, "Khung giờ cao điểm," + escapeCsv(busiestHour));
                writeLine(writer, "Số thẻ cảnh báo gia hạn," + renewAlerts.size());
                writer.newLine();

                // Phần 1: Thống kê theo loại thẻ
                writeLine(writer, "1. THỐNG KÊ THEO LOẠI THẺ");
                writeLine(writer, "Loại thẻ,Số thẻ mới,Doanh thu (đồng)");
                for (Map.Entry<String, Object[]> entry : statsByType.entrySet()) {
                    Object[] val = entry.getValue();
                    writeLine(writer,
                            escapeCsv(entry.getKey()) + ","
                            + formatNumberValue(val[0]) + ","
                            + formatNumberValue(val[1]));
                }
                writer.newLine();

                // Phần 2: Danh sách giao dịch thanh toán và hoàn tiền
                writeLine(writer, "2. DANH SÁCH GIAO DỊCH THANH TOÁN VÀ HOÀN TIỀN");
                writeLine(writer, "Số phiếu,Loại,Mã thẻ,Hội viên,Số tiền (đồng),Hình thức,Thời điểm");
                for (Object[] row : payments) {
                    writeLine(writer,
                            escapeCsv(row[0]) + ","
                            + escapeCsv(row[1]) + ","
                            + escapeCsv(row[2]) + ","
                            + escapeCsv(row[3]) + ","
                            + formatNumberValue(row[4]) + ","
                            + escapeCsv(row[5]) + ","
                            + escapeCsv(formatDateTimeValue(row[6])));
                }
                writer.newLine();

                // Phần 3: Danh sách lượt đến tập
                writeLine(writer, "3. DANH SÁCH LƯỢT ĐẾN TẬP");
                writeLine(writer, "Mã lượt,Mã thẻ,Hội viên,Giờ vào,Giờ ra,Ghi chú");
                for (Object[] row : visits) {
                    writeLine(writer,
                            escapeCsv(row[0]) + ","
                            + escapeCsv(row[1]) + ","
                            + escapeCsv(row[2]) + ","
                            + escapeCsv(formatDateTimeValue(row[3])) + ","
                            + escapeCsv(formatDateTimeValue(row[4])) + ","
                            + escapeCsv(row[5]));
                }
            }

            DialogUtil.showInfo(parent, "Xuất báo cáo CSV thành công!\nTệp: " + file.getAbsolutePath());
            return true;
        } catch (InvalidDataException | IOException | RuntimeException e) {
            DialogUtil.showError(parent, "Không xuất được báo cáo CSV: " + e.getMessage());
            return false;
        }
    }

    private void checkManagerRole() throws InvalidDataException {
        if (!SessionContext.isManager()) {
            throw new InvalidDataException("Chỉ Quản lý mới có quyền xem thống kê và xuất báo cáo!");
        }
    }

    private void validateMonthYear(int month, int year) throws InvalidDataException {
        if (month < 1 || month > 12) {
            throw new InvalidDataException("Tháng phải từ 1 đến 12!");
        }
        if (year < 2000 || year > 2100) {
            throw new InvalidDataException("Năm phải từ 2000 đến 2100!");
        }
    }

    private void writeLine(BufferedWriter writer, String line) throws IOException {
        writer.write(line);
        writer.newLine();
    }

    private String formatNumberValue(Object value) {
        if (value == null) {
            return "0";
        }
        if (value instanceof Number) {
            return String.valueOf(Math.round(((Number) value).doubleValue()));
        }
        return String.valueOf(value);
    }

    private String formatDateTimeValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof LocalDateTime) {
            return ((LocalDateTime) value).format(UIConstants.DATETIME_SHORT_FORMAT);
        }
        return String.valueOf(value);
    }

    private String escapeCsv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
