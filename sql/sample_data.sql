-- ============================================================
-- Quản lý phòng tập Gym - bộ dữ liệu mẫu thống nhất (Phụ lục A.2)
-- Ngày chuẩn của bộ dữ liệu: 26/11/2026
-- Chạy sau sql/schema.sql. Chạy lại được nhiều lần: tệp tự xóa dữ liệu cũ trước.
-- Cách chạy: mysql -u root -p < sql/sample_data.sql
-- ============================================================

USE gym_management;

-- Tắt safe update mode của MySQL Workbench, nếu không các lệnh DELETE bên dưới
-- sẽ bị chặn với lỗi 1175 (safe update mode)
SET SQL_SAFE_UPDATES = 0;

SET FOREIGN_KEY_CHECKS = 0;
DELETE FROM tbl_checkin_log;
DELETE FROM tbl_payment;
DELETE FROM tbl_membership_card;
DELETE FROM tbl_membership_plan;
DELETE FROM tbl_member;
SET FOREIGN_KEY_CHECKS = 1;
ALTER TABLE tbl_payment     AUTO_INCREMENT = 1;
ALTER TABLE tbl_checkin_log AUTO_INCREMENT = 1;

-- ---------- 1. Sáu gói tập khởi tạo (Bảng 1.2) ----------
INSERT INTO tbl_membership_plan
    (plan_id, plan_name, card_type, duration_days, session_count, list_price, discount_percent, benefits, on_sale) VALUES
    ('GOI001', 'Thẻ 1 ngày',  'SESSION',   1,    1,   50000, 0,  'Tập trong ngày, dùng chung thiết bị', 1),
    ('GOI002', 'Thẻ 10 buổi', 'SESSION',  60,   10,  300000, 0,  'Mỗi lượt đến tập trừ một buổi', 1),
    ('GOI003', 'Thẻ 1 tháng', 'MONTHLY',  30, NULL,  500000, 0,  'Tập không giới hạn số buổi trong thời hạn', 1),
    ('GOI004', 'Thẻ 3 tháng', 'MONTHLY',  90, NULL, 1500000, 10, 'Tập không giới hạn, ưu đãi 10%', 1),
    ('GOI005', 'Thẻ năm',     'YEARLY',  365, NULL, 6000000, 25, 'Tập không giới hạn, ưu đãi 25%, bảo lưu tối đa 15 ngày', 1),
    ('GOI006', 'Thẻ VIP',     'VIP',     365, NULL, 6000000, 0,  'Khăn tập, nước uống miễn phí, tủ đồ riêng, 2 buổi huấn luyện viên, 2 lượt dẫn khách mỗi tháng, bảo lưu tối đa 30 ngày', 1);

-- ---------- 2. Năm hội viên ----------
INSERT INTO tbl_member
    (member_id, full_name, phone, dob, gender, height, weight, email, created_at) VALUES
    ('HV001', 'Nguyễn Văn An',  '0912345678', '1998-05-15', 'Nam', 175, 70, 'an.nguyen@example.com',  '2026-11-01'),
    ('HV002', 'Trần Thị Mai',   '0987654321', '2001-10-20', 'Nữ',  160, 45, 'mai.tran@example.com',   '2026-11-05'),
    ('HV003', 'Lê Hoàng Nam',   '0903112233', '1995-03-02', 'Nam', 170, 68, NULL,                     '2026-11-03'),
    ('HV004', 'Phạm Quốc Bảo',  '0935001122', '1990-07-11', 'Nam', 172, 85, 'bao.pham@example.com',   '2026-11-04'),
    ('HV005', 'Vũ Minh Khoa',   '0978221133', '2000-09-08', 'Nam', 168, 62, NULL,                     '2026-11-01');

-- ---------- 3. Bảy thẻ ----------
INSERT INTO tbl_membership_card
    (card_id, member_id, plan_id, card_type, start_date, end_date, bought_sessions, remaining_sessions,
     frozen_days_used, vip_benefit, price, is_cancelled, cancelled_at, cancel_reason) VALUES
    ('THE001', 'HV001', 'GOI003', 'MONTHLY', '2026-11-01', '2026-11-30', NULL, NULL, 0, NULL, 500000, 0, NULL, NULL),
    ('THE002', 'HV002', 'GOI002', 'SESSION', '2026-11-05', '2027-01-03',   10,    2, 0, NULL, 300000, 0, NULL, NULL),
    ('THE003', 'HV003', 'GOI005', 'YEARLY',  '2026-11-03', '2027-11-02', NULL, NULL, 0, NULL, 4500000, 0, NULL, NULL),
    ('THE004', 'HV004', 'GOI006', 'VIP',     '2026-11-04', '2027-11-03', NULL, NULL, 0,
     'Khăn tập, nước uống miễn phí, tủ đồ riêng, 2 buổi huấn luyện viên, 2 lượt dẫn khách mỗi tháng', 6000000, 0, NULL, NULL),
    ('THE005', 'HV002', 'GOI003', 'MONTHLY', '2026-11-10', '2026-12-09', NULL, NULL, 0, NULL, 500000, 1,
     '2026-11-11 09:10:00', 'Hội viên chuyển công tác'),
    ('THE006', 'HV005', 'GOI002', 'SESSION', '2026-11-01', '2026-12-30',   10,    0, 0, NULL, 300000, 0, NULL, NULL),
    ('THE007', 'HV005', 'GOI002', 'SESSION', '2026-11-20', '2027-01-18',   10,    8, 0, NULL, 300000, 0, NULL, NULL);

-- ---------- 4. Bảy hóa đơn thanh toán ----------
INSERT INTO tbl_payment (receipt_code, card_id, type, amount, method, paid_at, origin_id, note) VALUES
    ('HD001', 'THE001', 'PAYMENT',  500000, 'CASH',     '2026-11-01 08:15:00', NULL, NULL),
    ('HD002', 'THE002', 'PAYMENT',  300000, 'TRANSFER', '2026-11-05 17:00:00', NULL, NULL),
    ('HD003', 'THE003', 'PAYMENT', 4500000, 'CARD',     '2026-11-03 09:30:00', NULL, NULL),
    ('HD004', 'THE004', 'PAYMENT', 6000000, 'TRANSFER', '2026-11-04 10:00:00', NULL, NULL),
    ('HD005', 'THE005', 'PAYMENT',  500000, 'CASH',     '2026-11-10 14:20:00', NULL, NULL),
    ('HD006', 'THE006', 'PAYMENT',  300000, 'CASH',     '2026-11-01 08:40:00', NULL, NULL),
    ('HD007', 'THE007', 'PAYMENT',  300000, 'TRANSFER', '2026-11-20 18:05:00', NULL, NULL);

-- ---------- 5. Một phiếu hoàn tiền (hủy THE005, trường hợp B, hoàn 100%) ----------
INSERT INTO tbl_payment (receipt_code, card_id, type, amount, method, paid_at, origin_id, note)
SELECT 'HT001', 'THE005', 'REFUND', 500000, 'CASH', '2026-11-11 09:10:00', x.id,
       'Hoàn 100% theo trường hợp B: hủy trong 3 ngày và chưa check-in'
FROM (SELECT id FROM tbl_payment WHERE receipt_code = 'HD005') AS x;

-- ---------- 6. Lượt đến tập trong tháng 11/2026 ----------
INSERT INTO tbl_checkin_log (card_id, checkin_time, checkout_time, note) VALUES
    ('THE001', '2026-11-01 17:30:00', '2026-11-01 18:45:00', NULL),
    ('THE001', '2026-11-02 18:15:00', '2026-11-02 19:30:00', NULL),
    ('THE001', '2026-11-03 17:45:00', '2026-11-03 19:00:00', NULL),
    ('THE001', '2026-11-04 18:40:00', '2026-11-04 19:55:00', NULL),
    ('THE001', '2026-11-05 19:10:00', '2026-11-05 20:25:00', NULL),
    ('THE001', '2026-11-06 07:30:00', '2026-11-06 08:45:00', NULL),
    ('THE001', '2026-11-07 17:15:00', '2026-11-07 18:30:00', NULL),
    ('THE001', '2026-11-09 18:00:00', '2026-11-09 19:15:00', NULL),
    ('THE001', '2026-11-10 09:20:00', '2026-11-10 10:35:00', NULL),
    ('THE001', '2026-11-11 17:50:00', '2026-11-11 19:05:00', NULL),
    ('THE001', '2026-11-12 17:30:00', '2026-11-12 18:45:00', NULL),
    ('THE001', '2026-11-13 18:15:00', '2026-11-13 19:30:00', NULL),
    ('THE001', '2026-11-14 17:45:00', '2026-11-14 19:00:00', NULL),
    ('THE001', '2026-11-15 18:40:00', '2026-11-15 19:55:00', NULL),
    ('THE001', '2026-11-16 19:10:00', '2026-11-16 20:25:00', NULL),
    ('THE001', '2026-11-17 07:30:00', '2026-11-17 08:45:00', NULL),
    ('THE001', '2026-11-18 17:15:00', '2026-11-18 18:30:00', NULL),
    ('THE001', '2026-11-19 18:00:00', '2026-11-19 19:15:00', NULL),
    ('THE001', '2026-11-20 09:20:00', '2026-11-20 10:35:00', NULL),
    ('THE001', '2026-11-21 17:50:00', '2026-11-21 19:05:00', NULL),
    ('THE001', '2026-11-23 17:30:00', '2026-11-23 18:45:00', NULL),
    ('THE001', '2026-11-24 18:15:00', '2026-11-24 19:30:00', NULL),
    ('THE001', '2026-11-25 17:45:00', '2026-11-25 19:00:00', NULL),
    ('THE002', '2026-11-06 18:40:00', '2026-11-06 19:55:00', NULL),
    ('THE002', '2026-11-09 19:10:00', '2026-11-09 20:25:00', NULL),
    ('THE002', '2026-11-12 07:30:00', '2026-11-12 08:45:00', NULL),
    ('THE002', '2026-11-15 17:15:00', '2026-11-15 18:30:00', NULL),
    ('THE002', '2026-11-18 18:00:00', '2026-11-18 19:15:00', NULL),
    ('THE002', '2026-11-21 09:20:00', '2026-11-21 10:35:00', NULL),
    ('THE002', '2026-11-24 17:50:00', '2026-11-24 19:05:00', NULL),
    ('THE003', '2026-11-03 18:15:00', '2026-11-03 19:30:00', NULL),
    ('THE003', '2026-11-04 17:45:00', '2026-11-04 19:00:00', NULL),
    ('THE003', '2026-11-05 18:40:00', '2026-11-05 19:55:00', NULL),
    ('THE003', '2026-11-06 19:10:00', '2026-11-06 20:25:00', NULL),
    ('THE003', '2026-11-08 07:30:00', '2026-11-08 08:45:00', NULL),
    ('THE003', '2026-11-09 17:15:00', '2026-11-09 18:30:00', NULL),
    ('THE003', '2026-11-10 18:00:00', '2026-11-10 19:15:00', NULL),
    ('THE003', '2026-11-11 09:20:00', '2026-11-11 10:35:00', NULL),
    ('THE003', '2026-11-12 17:50:00', '2026-11-12 19:05:00', NULL),
    ('THE003', '2026-11-13 17:30:00', '2026-11-13 18:45:00', NULL),
    ('THE003', '2026-11-15 18:15:00', '2026-11-15 19:30:00', NULL),
    ('THE003', '2026-11-16 17:45:00', '2026-11-16 19:00:00', NULL),
    ('THE003', '2026-11-17 18:40:00', '2026-11-17 19:55:00', NULL),
    ('THE003', '2026-11-18 19:10:00', '2026-11-18 20:25:00', NULL),
    ('THE003', '2026-11-20 07:30:00', '2026-11-20 08:45:00', NULL),
    ('THE003', '2026-11-21 17:15:00', '2026-11-21 18:30:00', NULL),
    ('THE003', '2026-11-22 18:00:00', '2026-11-22 19:15:00', NULL),
    ('THE003', '2026-11-23 09:20:00', '2026-11-23 10:35:00', NULL),
    ('THE003', '2026-11-24 17:50:00', '2026-11-24 19:05:00', NULL),
    ('THE003', '2026-11-25 17:30:00', '2026-11-25 18:45:00', NULL),
    ('THE004', '2026-11-04 17:45:00', '2026-11-04 19:00:00', NULL),
    ('THE004', '2026-11-06 18:40:00', '2026-11-06 19:55:00', NULL),
    ('THE004', '2026-11-09 19:10:00', '2026-11-09 20:25:00', NULL),
    ('THE004', '2026-11-11 07:30:00', '2026-11-11 08:45:00', NULL),
    ('THE004', '2026-11-13 17:15:00', '2026-11-13 18:30:00', NULL),
    ('THE004', '2026-11-16 18:00:00', '2026-11-16 19:15:00', NULL),
    ('THE004', '2026-11-18 09:20:00', '2026-11-18 10:35:00', NULL),
    ('THE004', '2026-11-20 17:50:00', '2026-11-20 19:05:00', NULL),
    ('THE004', '2026-11-23 17:30:00', '2026-11-23 18:45:00', NULL),
    ('THE004', '2026-11-25 18:15:00', '2026-11-25 19:30:00', NULL),
    ('THE006', '2026-11-01 17:30:00', '2026-11-01 18:45:00', NULL),
    ('THE006', '2026-11-03 18:15:00', '2026-11-03 19:30:00', NULL),
    ('THE006', '2026-11-05 17:45:00', '2026-11-05 19:00:00', NULL),
    ('THE006', '2026-11-07 18:40:00', '2026-11-07 19:55:00', NULL),
    ('THE006', '2026-11-09 19:10:00', '2026-11-09 20:25:00', NULL),
    ('THE006', '2026-11-11 07:30:00', '2026-11-11 08:45:00', NULL),
    ('THE006', '2026-11-13 17:15:00', '2026-11-13 18:30:00', NULL),
    ('THE006', '2026-11-15 18:00:00', '2026-11-15 19:15:00', NULL),
    ('THE006', '2026-11-17 09:20:00', '2026-11-17 10:35:00', NULL),
    ('THE006', '2026-11-19 17:50:00', '2026-11-19 19:05:00', NULL),
    ('THE007', '2026-11-21 19:10:00', '2026-11-21 20:25:00', NULL),
    ('THE007', '2026-11-24 07:30:00', '2026-11-24 08:45:00', NULL);

-- Hai lượt của ngày chuẩn 26/11/2026 mang mã 101 và 102 đúng như Phụ lục A.2
ALTER TABLE tbl_checkin_log AUTO_INCREMENT = 101;
INSERT INTO tbl_checkin_log (card_id, checkin_time, checkout_time, note) VALUES
    ('THE001', '2026-11-26 07:30:00', '2026-11-26 09:00:00', NULL),
    ('THE002', '2026-11-26 17:15:00', NULL, 'Mượn khóa tủ số 12');

-- ---------- 7. Kiểm tra nhanh: các số phải khớp với Phụ lục A.2 ----------
SELECT 'Doanh thu thuần tháng 11' AS chi_tieu,
       SUM(CASE WHEN type = 'PAYMENT' THEN amount ELSE -amount END) AS gia_tri
FROM tbl_payment WHERE YEAR(paid_at) = 2026 AND MONTH(paid_at) = 11
UNION ALL
SELECT 'Số thẻ bán trong tháng (không tính thẻ đã hủy)', COUNT(*)
FROM tbl_membership_card WHERE is_cancelled = 0 AND YEAR(start_date) = 2026 AND MONTH(start_date) = 11
UNION ALL
SELECT 'Tổng lượt đến tập trong tháng', COUNT(*)
FROM tbl_checkin_log WHERE YEAR(checkin_time) = 2026 AND MONTH(checkin_time) = 11
UNION ALL
SELECT 'Số lượt của HV005 trong 30 ngày tính đến 26/11', COUNT(*)
FROM tbl_checkin_log l JOIN tbl_membership_card c ON c.card_id = l.card_id
WHERE c.member_id = 'HV005' AND l.checkin_time >= '2026-10-28' AND l.checkin_time < '2026-11-27';
