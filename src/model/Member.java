package model;

import java.time.LocalDate;

/**
 * Lớp thực thể Hội viên, tương ứng một dòng của bảng tbl_member.
 *
 * Lớp này chỉ chứa dữ liệu và vài phép tính nhỏ của riêng hội viên (chỉ số BMI).
 * Nó không biết gì về cơ sở dữ liệu và không biết gì về giao diện: việc đọc ghi
 * là của MemberDAO, việc hiển thị là của MemberPanel.
 */
public class Member {

    // ===== Thuộc tính, đóng gói bằng private =====
    private String memberId;      // HV001, HV002... do hệ thống sinh
    private String fullName;
    private String phone;         // 10 chữ số, bắt đầu bằng 0, không trùng
    private LocalDate dob;        // ngày sinh
    private String gender;        // "Nam" hoặc "Nữ"
    private double height;        // cm, từ 100 đến 250
    private double weight;        // kg, từ 20 đến 300
    private String email;         // có thể null hoặc rỗng
    private LocalDate createdAt;  // ngày đăng ký

    // ===== Hàm dựng =====

    /** Hàm dựng rỗng, dùng khi cần tạo đối tượng trống rồi set dần từng trường. */
    public Member() {
    }

    /**
     * Hàm dựng dùng khi thêm hội viên mới: chưa có mã, ngày đăng ký là hôm nay.
     * Mã hội viên sẽ do MemberDAO sinh ra trước khi lưu xuống cơ sở dữ liệu.
     */
    public Member(String fullName, String phone, LocalDate dob, String gender,
                  double height, double weight, String email) {
        this.fullName = fullName;
        this.phone = phone;
        this.dob = dob;
        this.gender = gender;
        this.height = height;
        this.weight = weight;
        this.email = email;
        this.createdAt = LocalDate.now();
    }

    /** Hàm dựng đầy đủ, dùng khi MemberDAO đọc một dòng từ cơ sở dữ liệu lên. */
    public Member(String memberId, String fullName, String phone, LocalDate dob, String gender,
                  double height, double weight, String email, LocalDate createdAt) {
        this.memberId = memberId;
        this.fullName = fullName;
        this.phone = phone;
        this.dob = dob;
        this.gender = gender;
        this.height = height;
        this.weight = weight;
        this.email = email;
        this.createdAt = createdAt;
    }

    // ===== Phép tính riêng của hội viên =====

    /**
     * Tính chỉ số khối cơ thể BMI theo công thức ở mục 1.4.1 của Chương 1:
     *     BMI = cân nặng (kg) chia cho bình phương chiều cao (m)
     * Kết quả làm tròn đến một chữ số thập phân.
     */
    public double getBmi() {
        if (height <= 0) {
            return 0;
        }
        double heightInMeter = height / 100.0;
        double bmi = weight / (heightInMeter * heightInMeter);
        // Nhân 10, làm tròn thành số nguyên, rồi chia 10 để lấy một chữ số thập phân.
        return Math.round(bmi * 10) / 10.0;
    }

    /** Nhận xét thể trạng kèm gợi ý tập luyện, theo ba mức ở mục 1.4.1. */
    public String getBmiComment() {
        double bmi = getBmi();
        if (bmi < 18.5) {
            return "Thiếu cân (gợi ý: tăng cơ)";
        } else if (bmi < 25.0) {
            return "Bình thường (gợi ý: duy trì)";
        } else {
            return "Thừa cân (gợi ý: giảm mỡ, cardio)";
        }
    }

    // ===== Getter và Setter =====

    public String getMemberId() {
        return memberId;
    }

    public void setMemberId(String memberId) {
        this.memberId = memberId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalDate getDob() {
        return dob;
    }

    public void setDob(LocalDate dob) {
        this.dob = dob;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public double getHeight() {
        return height;
    }

    public void setHeight(double height) {
        this.height = height;
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDate getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDate createdAt) {
        this.createdAt = createdAt;
    }

    /** Dùng khi in ra console lúc gỡ lỗi, và khi đổ tên hội viên vào JComboBox. */
    @Override
    public String toString() {
        return memberId + " - " + fullName + " - " + phone;
    }
}
