package model;

import java.time.LocalDate;

/**
 * Giao diện tính tiền hoàn khi hủy thẻ — mẫu thiết kế Strategy (mục 3.2 của Chương 3).
 *
 * Bảng 1.4 của Chương 1 có năm trường hợp hoàn tiền A đến E với công thức khác nhau.
 * Thay vì viết một chuỗi if lồng nhau, mỗi trường hợp là một lớp riêng cài đặt giao diện
 * này, nên sửa chính sách nào thì chỉ mở đúng lớp đó, và kiểm thử được từng trường hợp
 * một mà không cần dựng cả luồng hủy thẻ.
 *
 * CÁCH DÙNG (mục 1.4.7: "xét các trường hợp theo thứ tự từ A đến E và dừng ở trường hợp
 * đầu tiên thỏa mãn"): nơi gọi giữ một danh sách năm chính sách theo ĐÚNG thứ tự
 * A, B, C, D, E rồi duyệt từ đầu; gặp chính sách đầu tiên có isApplicable() trả về true
 * thì gọi calculateRefund() của chính nó và dừng lại.
 *
 * Vì thứ tự đó do nơi gọi bảo đảm, mỗi lớp chính sách CHỈ kiểm tra điều kiện riêng của
 * mình, không tự kiểm tra lại "không rơi vào A, B". Ví dụ RefundSessionPolicy chỉ hỏi
 * "thẻ này có phải thẻ buổi không", vì nếu thẻ rơi vào A hay B thì vòng duyệt đã dừng
 * trước khi tới nó. Nhờ vậy mỗi lớp chỉ còn vài dòng và rất dễ đọc.
 *
 * Bốn tham số của cả hai phương thức giống hệt nhau, vì trường hợp B cần biết thêm hai
 * thông tin cuối: thẻ đã có lượt check-in nào chưa và thẻ được thanh toán ngày nào.
 */
public interface RefundPolicy {

    /**
     * Thẻ đang xét có rơi vào trường hợp của chính sách này không.
     *
     * @param card         thẻ cần hủy
     * @param today        ngày hủy
     * @param hasCheckedIn thẻ đã có lượt check-in nào chưa
     * @param paidDate     ngày thanh toán của thẻ, lấy từ hóa đơn gốc
     */
    boolean isApplicable(MembershipCard card, LocalDate today, boolean hasCheckedIn, LocalDate paidDate);

    /**
     * Số tiền hoàn của trường hợp này, đơn vị đồng, ĐÃ làm tròn xuống hàng nghìn
     * bằng MoneyUtil.roundDownToThousand theo mục 1.4.7.
     * Chỉ gọi sau khi isApplicable() đã trả về true.
     */
    long calculateRefund(MembershipCard card, LocalDate today, boolean hasCheckedIn, LocalDate paidDate);
}
