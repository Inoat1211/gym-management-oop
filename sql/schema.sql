-- ============================================================
-- Quản lý phòng tập Gym - lược đồ cơ sở dữ liệu
-- Nguồn chuẩn duy nhất cho cấu trúc bảng (xem Đoạn mã 3.1, Chương 3)
-- Yêu cầu: MySQL 8.0.16 trở lên (để ràng buộc CHECK có hiệu lực)
-- Cách chạy: mysql -u root -p < sql/schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS gym_management
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE gym_management;

CREATE TABLE tbl_member (
    member_id  VARCHAR(20)  NOT NULL,
    full_name  VARCHAR(100) NOT NULL,
    phone      VARCHAR(15)  NOT NULL,
    dob        DATE         NOT NULL,
    gender     VARCHAR(10)  NOT NULL,
    height     DOUBLE       NOT NULL,
    weight     DOUBLE       NOT NULL,
    email      VARCHAR(100) NULL,
    created_at DATE         NOT NULL,
    PRIMARY KEY (member_id),
    UNIQUE KEY uq_member_phone (phone),
    CONSTRAINT chk_member_height CHECK (height > 0),
    CONSTRAINT chk_member_weight CHECK (weight > 0)
) ENGINE = InnoDB;

CREATE TABLE tbl_membership_plan (
    plan_id          VARCHAR(10)   NOT NULL,
    plan_name        VARCHAR(100)  NOT NULL,
    card_type        VARCHAR(20)   NOT NULL,
    duration_days    INT           NOT NULL,
    session_count    INT           NULL,
    list_price       DECIMAL(12,0) NOT NULL,
    discount_percent INT           NOT NULL DEFAULT 0,
    benefits         VARCHAR(255)  NULL,
    on_sale          BOOLEAN       NOT NULL DEFAULT TRUE,
    PRIMARY KEY (plan_id),
    UNIQUE KEY uq_plan_name (plan_name),
    CONSTRAINT chk_plan_type     CHECK (card_type IN ('SESSION','MONTHLY','YEARLY','VIP')),
    CONSTRAINT chk_plan_duration CHECK (duration_days BETWEEN 1 AND 1095),
    CONSTRAINT chk_plan_price    CHECK (list_price > 0),
    CONSTRAINT chk_plan_discount CHECK (discount_percent BETWEEN 0 AND 50),
    CONSTRAINT chk_plan_session  CHECK ((card_type =  'SESSION' AND session_count >= 1)
                                     OR (card_type <> 'SESSION' AND session_count IS NULL))
) ENGINE = InnoDB;

CREATE TABLE tbl_membership_card (
    card_id            VARCHAR(20)   NOT NULL,
    member_id          VARCHAR(20)   NOT NULL,
    plan_id            VARCHAR(10)   NOT NULL,
    card_type          VARCHAR(20)   NOT NULL,
    start_date         DATE          NOT NULL,
    end_date           DATE          NOT NULL,
    bought_sessions    INT           NULL,
    remaining_sessions INT           NULL,
    frozen_days_used   INT           NOT NULL DEFAULT 0,
    vip_benefit        VARCHAR(255)  NULL,
    price              DECIMAL(12,0) NOT NULL,
    is_cancelled       BOOLEAN       NOT NULL DEFAULT FALSE,
    cancelled_at       DATETIME      NULL,
    cancel_reason      VARCHAR(255)  NULL,
    PRIMARY KEY (card_id),
    CONSTRAINT fk_card_member FOREIGN KEY (member_id) REFERENCES tbl_member (member_id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_card_plan   FOREIGN KEY (plan_id)   REFERENCES tbl_membership_plan (plan_id)
        ON DELETE RESTRICT,
    CONSTRAINT chk_card_type     CHECK (card_type IN ('SESSION','MONTHLY','YEARLY','VIP')),
    CONSTRAINT chk_card_dates    CHECK (end_date >= start_date),
    CONSTRAINT chk_card_price    CHECK (price > 0),
    CONSTRAINT chk_card_sessions CHECK (remaining_sessions IS NULL OR remaining_sessions >= 0),
    CONSTRAINT chk_card_cancel   CHECK ((is_cancelled = 0 AND cancelled_at IS NULL)
                                     OR (is_cancelled = 1 AND cancelled_at IS NOT NULL
                                                          AND cancel_reason IS NOT NULL))
) ENGINE = InnoDB;

CREATE TABLE tbl_payment (
    id           INT           NOT NULL AUTO_INCREMENT,
    receipt_code VARCHAR(20)   NOT NULL,
    card_id      VARCHAR(20)   NOT NULL,
    type         VARCHAR(10)   NOT NULL,
    amount       DECIMAL(12,0) NOT NULL,
    method       VARCHAR(10)   NOT NULL,
    paid_at      DATETIME      NOT NULL,
    origin_id    INT           NULL,
    note         VARCHAR(255)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_payment_receipt (receipt_code),
    CONSTRAINT fk_payment_card   FOREIGN KEY (card_id)   REFERENCES tbl_membership_card (card_id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_payment_origin FOREIGN KEY (origin_id) REFERENCES tbl_payment (id)
        ON DELETE RESTRICT,
    CONSTRAINT chk_payment_type   CHECK (type   IN ('PAYMENT','REFUND')),
    CONSTRAINT chk_payment_method CHECK (method IN ('CASH','TRANSFER','CARD','EWALLET')),
    CONSTRAINT chk_payment_amount CHECK (amount > 0),
    CONSTRAINT chk_payment_origin CHECK ((type = 'PAYMENT' AND origin_id IS NULL)
                                      OR (type = 'REFUND'  AND origin_id IS NOT NULL))
) ENGINE = InnoDB;

CREATE TABLE tbl_checkin_log (
    log_id        INT          NOT NULL AUTO_INCREMENT,
    card_id       VARCHAR(20)  NOT NULL,
    checkin_time  DATETIME     NOT NULL,
    checkout_time DATETIME     NULL,
    note          VARCHAR(255) NULL,
    PRIMARY KEY (log_id),
    KEY idx_log_checkin_time (checkin_time),
    CONSTRAINT fk_log_card  FOREIGN KEY (card_id) REFERENCES tbl_membership_card (card_id)
        ON DELETE RESTRICT,
    CONSTRAINT chk_log_time CHECK (checkout_time IS NULL OR checkout_time >= checkin_time)
) ENGINE = InnoDB;
