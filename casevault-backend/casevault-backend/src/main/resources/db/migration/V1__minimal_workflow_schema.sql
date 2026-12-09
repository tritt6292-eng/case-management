-- =====================================================================
-- V1: tap con bang cua ERD can cho SCRUM-325 (phan cong, chuyen trang thai)
-- Ten bang/cot bam theo "Thuc the, thuoc tinh, quan he" (SCRUM-139/140).
-- Khi ghep voi tao_csdl_postgresql.sql (SCRUM-141) thi THAY file nay bang
-- script day du cua nhom; khong chay ca hai.
-- =====================================================================

CREATE TABLE users (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username           VARCHAR(50)  NOT NULL UNIQUE,
    password_hash      VARCHAR(255) NOT NULL,
    full_name          VARCHAR(100) NOT NULL,
    email              VARCHAR(255),
    status             VARCHAR(10)  NOT NULL CHECK (status IN ('ACTIVE', 'LOCKED')),
    failed_login_count INT          NOT NULL DEFAULT 0 CHECK (failed_login_count >= 0),
    locked_until       TIMESTAMPTZ,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE roles (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE permissions (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users (id),
    role_id BIGINT NOT NULL REFERENCES roles (id),
    PRIMARY KEY (user_id, role_id)
);

-- own_only = ky hieu ◐ cua ma tran phan quyen (SRS muc 7)
CREATE TABLE role_permissions (
    role_id       BIGINT  NOT NULL REFERENCES roles (id),
    permission_id BIGINT  NOT NULL REFERENCES permissions (id),
    own_only      BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE case_types (
    id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE case_statuses (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(50) NOT NULL UNIQUE,
    sort_order INT         NOT NULL,
    is_closed  BOOLEAN     NOT NULL
);

CREATE TABLE status_transitions (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    from_status_id         BIGINT NOT NULL REFERENCES case_statuses (id),
    to_status_id           BIGINT NOT NULL REFERENCES case_statuses (id),
    required_permission_id BIGINT REFERENCES permissions (id),
    UNIQUE (from_status_id, to_status_id)
);

CREATE TABLE case_files (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    case_code     VARCHAR(30)  NOT NULL UNIQUE CHECK (case_code ~ '^VV-[0-9]{4}-[0-9]{5}$'),
    title         VARCHAR(255) NOT NULL,
    case_type_id  BIGINT       NOT NULL REFERENCES case_types (id),
    description   TEXT         NOT NULL,
    received_date DATE         NOT NULL,
    priority      VARCHAR(20)  NOT NULL,
    status_id     BIGINT       NOT NULL REFERENCES case_statuses (id),
    assignee_id   BIGINT       REFERENCES users (id),
    created_by    BIGINT       NOT NULL REFERENCES users (id),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at    TIMESTAMPTZ
);

CREATE TABLE processing_history (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    case_file_id  BIGINT       NOT NULL REFERENCES case_files (id),
    performed_by  BIGINT       NOT NULL REFERENCES users (id),
    performed_at  TIMESTAMPTZ  NOT NULL,
    action        VARCHAR(100) NOT NULL,
    content       TEXT,
    old_status_id BIGINT       REFERENCES case_statuses (id),
    new_status_id BIGINT       REFERENCES case_statuses (id)
);

-- BR-09: lich su xu ly chi duoc them, chan sua/xoa o tang CSDL
CREATE FUNCTION forbid_modification() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Bang % chi duoc them, khong duoc sua hoac xoa', TG_TABLE_NAME;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_processing_history_no_update_delete
    BEFORE UPDATE OR DELETE ON processing_history
    FOR EACH ROW EXECUTE FUNCTION forbid_modification();

CREATE TRIGGER trg_processing_history_no_truncate
    BEFORE TRUNCATE ON processing_history
    FOR EACH STATEMENT EXECUTE FUNCTION forbid_modification();

-- ---------------------------------------------------------------------
-- Du lieu khoi tao
-- ---------------------------------------------------------------------
INSERT INTO roles (name, description) VALUES
    ('Admin',            'Quan tri he thong'),
    ('Cán bộ quản lý',   'Xem toan bo, phan cong, duyet, tra ve, dong ho so'),
    ('Cán bộ nghiệp vụ', 'Tao va xu ly ho so do minh tao hoac duoc giao'),
    ('Người xem',        'Chi doc');

-- 4 quyen workflow (cac dong "Phan cong", "Bat dau xu ly, gui duyet",
-- "Duyet, tra ve, dong", "Mo lai" cua ma tran muc 7). 16 quyen con lai
-- se do script day du cua nhom them vao.
INSERT INTO permissions (code, description) VALUES
    ('CASE_ASSIGN',  'Phan cong nguoi phu trach'),
    ('CASE_PROCESS', 'Bat dau xu ly, gui duyet'),
    ('CASE_REVIEW',  'Duyet, tra ve, dong ho so'),
    ('CASE_REOPEN',  'Mo lai ho so da dong');

INSERT INTO role_permissions (role_id, permission_id, own_only)
SELECT r.id, p.id, v.own_only
FROM (VALUES
        ('Cán bộ quản lý',   'CASE_ASSIGN',  FALSE),
        ('Cán bộ quản lý',   'CASE_PROCESS', FALSE),
        ('Cán bộ quản lý',   'CASE_REVIEW',  FALSE),
        ('Cán bộ nghiệp vụ', 'CASE_PROCESS', TRUE),
        ('Admin',            'CASE_REOPEN',  FALSE)
     ) AS v (role_name, perm_code, own_only)
JOIN roles r       ON r.name = v.role_name
JOIN permissions p ON p.code = v.perm_code;

INSERT INTO case_statuses (name, sort_order, is_closed) VALUES
    ('Mới',          1, FALSE),
    ('Đã phân công', 2, FALSE),
    ('Đang xử lý',   3, FALSE),
    ('Chờ duyệt',    4, FALSE),
    ('Đã duyệt',     5, FALSE),
    ('Đã đóng',      6, TRUE);

-- BR-02: 7 chuyen trang thai hop le
INSERT INTO status_transitions (from_status_id, to_status_id, required_permission_id)
SELECT f.id, t.id, p.id
FROM (VALUES
        ('Mới',          'Đã phân công', 'CASE_ASSIGN'),
        ('Đã phân công', 'Đang xử lý',   'CASE_PROCESS'),
        ('Đang xử lý',   'Chờ duyệt',    'CASE_PROCESS'),
        ('Chờ duyệt',    'Đã duyệt',     'CASE_REVIEW'),
        ('Chờ duyệt',    'Đang xử lý',   'CASE_REVIEW'),
        ('Đã duyệt',     'Đã đóng',      'CASE_REVIEW'),
        ('Đã đóng',      'Đang xử lý',   'CASE_REOPEN')
     ) AS v (from_name, to_name, perm_code)
JOIN case_statuses f ON f.name = v.from_name
JOIN case_statuses t ON t.name = v.to_name
JOIN permissions   p ON p.code = v.perm_code;
