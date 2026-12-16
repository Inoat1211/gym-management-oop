package util;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Làm tròn và định dạng tiền. Tiền trong Java là double (CSDL là DECIMAL(12,0)),
 * hiển thị kiểu Việt Nam: ngăn nghìn bằng dấu chấm, ví dụ 4.500.000 đồng.
 */
public final class MoneyUtil {

    private static final long ROUND_UNIT = 1000;

    // Chống sai số dấu phẩy động: 299999.99999999994 vẫn phải tính là 300.000.
    private static final double EPSILON = 1e-9;

    private MoneyUtil() {
        // Lớp tiện ích, không tạo đối tượng.
    }

    /**
     * Làm tròn XUỐNG hàng nghìn đồng (dùng cho mọi số tiền hoàn, mục 1.4.7).
     * Ví dụ 3.402.739,7 thành 3.402.000. Số không dương trả về 0.
     * Trả về long cho khớp với RefundPolicy.calculateRefund trả về long.
     */
    public static long roundDownToThousand(double amount) {
        if (amount <= 0) {
            return 0;
        }
        long thousands = (long) Math.floor(amount / ROUND_UNIT + EPSILON);
        return thousands * ROUND_UNIT;
    }

    /** Định dạng tiền kiểu vi-VN kèm chữ đồng, ví dụ 500000 thành "500.000 đồng". */
    public static String format(double amount) {
        NumberFormat nf = NumberFormat.getInstance(Locale.of("vi", "VN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(Math.round(amount)) + " đồng";
    }
}
