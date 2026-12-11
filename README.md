# Quản lý phòng tập Gym (Java Swing + MySQL)

## Cấu trúc
- `src/` gồm 6 package: model, dao, controller, view, exception, util
- `lib/` đặt tệp driver `mysql-connector-j-26.10.0.jar`
- `sql/schema.sql` tạo cơ sở dữ liệu và 5 bảng (nguồn chuẩn duy nhất, không tự đổi tên cột)
- `sql/sample_data.sql` đổ bộ dữ liệu mẫu của Phụ lục A.2, chạy **sau** `schema.sql`, chạy lại được nhiều lần
- `docs/uml/` lưu tệp gốc `.drawio` của các sơ đồ, kèm ảnh `.png` xuất ra
- `docs/baocao/` lưu các chương báo cáo
- `config.properties.example` sao chép thành `config.properties` rồi sửa mật khẩu MySQL

## Cài đặt lần đầu
1. Chạy `sql/schema.sql` rồi `sql/sample_data.sql` trong MySQL Workbench. Câu kiểm tra ở cuối `sample_data.sql` phải in ra: doanh thu thuần 11.900.000, 6 thẻ bán trong tháng, 74 lượt tập, 12 lượt của HV005.
2. Chép `config.properties.example` thành `config.properties` ở thư mục gốc, sửa `db.password` thành mật khẩu MySQL của máy mình. File này đã nằm trong `.gitignore`, không đẩy lên Git.
3. Mở thư mục dự án bằng VS Code. `.vscode/settings.json` đã khai báo sẵn `lib/**/*.jar` nên không phải thêm thư viện bằng tay.

## Biên dịch và chạy (Windows, JDK 21)
```
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp "lib/*" -d out @sources.txt
java -cp "out;lib/*" view.MainFrame
```

## Quy tắc nhánh
Mỗi người một nhánh riêng (`feature-member`, `feature-card`, `feature-checkin`, `feature-report`, `feature-db-util`), xong báo Lead merge vào `main`. Không sửa file của người khác; cần thêm hàm vào file dùng chung thì nhắn cho người giữ file.
