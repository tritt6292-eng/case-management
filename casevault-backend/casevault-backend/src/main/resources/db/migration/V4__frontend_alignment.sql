-- =====================================================================
-- V4: dua CSDL ve dung mo hinh cua frontend casevault (index.html + script.js)
--  - dang nhap bang email; vai tro chi con "Quản lý" va "Người xem"
--  - 7 nhom quyen cua man hinh "Vai tro va quyen" (casesRead ... rolesManage)
--  - doi tuong (subjects), phuong tien (vehicles) va cac bang lien ket
--  - ma vu viec tu cap bang sequence; uu tien co gia tri mac dinh (frontend khong co truong nay)
-- Khi ghep voi script day du cua nhom (SCRUM-141) thi doi chieu lai file nay.
-- =====================================================================

-- ---------- Tai khoan: email la dinh danh dang nhap ----------
UPDATE users SET email = lower(username) || '@casevault.local' WHERE email IS NULL OR btrim(email) = '';
UPDATE users SET email = lower(btrim(email));
ALTER TABLE users ALTER COLUMN email SET NOT NULL;
ALTER TABLE users ALTER COLUMN username TYPE VARCHAR(255);
CREATE UNIQUE INDEX uk_users_email_lower ON users (lower(email));
ALTER TABLE audit_logs ALTER COLUMN username_attempted TYPE VARCHAR(255);

-- ---------- Vai tro: gop ve hai vai tro cua frontend ----------
UPDATE roles SET name = 'Quản lý',
                 description = 'Toan quyen: ho so, doi tuong, phuong tien, nguoi dung, vai tro'
 WHERE name = 'Cán bộ quản lý';

-- Quan ly nhan them quyen cua Admin
INSERT INTO role_permissions (role_id, permission_id, own_only)
SELECT q.id, rp.permission_id, rp.own_only
FROM role_permissions rp
JOIN roles a ON a.id = rp.role_id AND a.name = 'Admin'
JOIN roles q ON q.name = 'Quản lý'
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- Admin -> Quan ly; Can bo nghiep vu -> Nguoi xem (ha quyen, khong nang quyen)
INSERT INTO user_roles (user_id, role_id)
SELECT ur.user_id, q.id
FROM user_roles ur
JOIN roles old ON old.id = ur.role_id AND old.name = 'Admin'
JOIN roles q ON q.name = 'Quản lý'
ON CONFLICT (user_id, role_id) DO NOTHING;

INSERT INTO user_roles (user_id, role_id)
SELECT ur.user_id, v.id
FROM user_roles ur
JOIN roles old ON old.id = ur.role_id AND old.name = 'Cán bộ nghiệp vụ'
JOIN roles v ON v.name = 'Người xem'
ON CONFLICT (user_id, role_id) DO NOTHING;

DELETE FROM user_roles WHERE role_id IN (SELECT id FROM roles WHERE name IN ('Admin', 'Cán bộ nghiệp vụ'));
DELETE FROM role_permissions WHERE role_id IN (SELECT id FROM roles WHERE name IN ('Admin', 'Cán bộ nghiệp vụ'));
DELETE FROM roles WHERE name IN ('Admin', 'Cán bộ nghiệp vụ');

-- Quan ly chi con quyen day du (khong con own_only)
UPDATE role_permissions SET own_only = FALSE
 WHERE role_id = (SELECT id FROM roles WHERE name = 'Quản lý');

-- ---------- Quyen moi cho cac man hinh cua frontend ----------
INSERT INTO permissions (code, description) VALUES
    ('CASE_READ',      'Xem ho so vu viec'),
    ('RECORD_READ',    'Xem doi tuong va phuong tien'),
    ('RECORD_WRITE',   'Tao va sua doi tuong, phuong tien, gan vao vu viec'),
    ('SENSITIVE_READ', 'Xem truong du lieu nhay cam'),
    ('ROLE_MANAGE',    'Thay doi vai tro va quyen');

INSERT INTO role_permissions (role_id, permission_id, own_only)
SELECT r.id, p.id, FALSE
FROM roles r
JOIN permissions p ON p.code IN ('CASE_READ', 'RECORD_READ', 'RECORD_WRITE', 'SENSITIVE_READ', 'ROLE_MANAGE')
WHERE r.name = 'Quản lý';

INSERT INTO role_permissions (role_id, permission_id, own_only)
SELECT r.id, p.id, FALSE
FROM roles r
JOIN permissions p ON p.code IN ('CASE_READ', 'RECORD_READ')
WHERE r.name = 'Người xem';

-- ---------- Vu viec ----------
-- Frontend khong co "muc uu tien"; mo ta la tuy chon (luu chuoi rong)
ALTER TABLE case_files ALTER COLUMN priority SET DEFAULT 'Trung bình';

-- Danh muc loai vu viec mac dinh cua frontend
INSERT INTO case_types (name) VALUES ('Hợp đồng'), ('Tài sản'), ('Khiếu nại'), ('Tuân thủ')
ON CONFLICT (name) DO NOTHING;

-- Ma vu viec tu cap: VV-<nam>-<so 5 chu so>, so tiep theo sau ma lon nhat dang co
DO $$
DECLARE
    start_value BIGINT;
BEGIN
    SELECT COALESCE(MAX(substring(case_code FROM 9)::BIGINT), 0) + 1 INTO start_value FROM case_files;
    EXECUTE format('CREATE SEQUENCE case_code_seq START WITH %s MINVALUE 1', start_value);
END
$$;

-- ---------- Doi tuong ----------
CREATE TABLE subjects (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    subject_type VARCHAR(20)  NOT NULL CHECK (subject_type IN ('INDIVIDUAL', 'ORGANIZATION')),
    name         VARCHAR(255) NOT NULL,
    birth_date   DATE,
    id_number    VARCHAR(50),
    address      VARCHAR(500),
    note         TEXT,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at   TIMESTAMPTZ
);
CREATE INDEX idx_subjects_id_number ON subjects (id_number);

-- ---------- Phuong tien ----------
CREATE TABLE vehicles (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    vehicle_type   VARCHAR(30) NOT NULL CHECK (vehicle_type IN ('Xe máy', 'Ô tô', 'Xe tải', 'Xe đạp điện')),
    plate          VARCHAR(20),
    brand          VARCHAR(50),
    color          VARCHAR(30),
    chassis_number VARCHAR(50),
    engine_number  VARCHAR(50),
    note           TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at     TIMESTAMPTZ
);
CREATE INDEX idx_vehicles_plate ON vehicles (plate);

-- ---------- Lien ket ----------
-- Mot doi tuong hoac phuong tien co the thuoc nhieu vu viec
CREATE TABLE case_subjects (
    case_file_id BIGINT      NOT NULL REFERENCES case_files (id),
    subject_id   BIGINT      NOT NULL REFERENCES subjects (id),
    relation     VARCHAR(20) NOT NULL DEFAULT 'RELATED' CHECK (relation IN ('RELATED', 'REPRESENTATIVE', 'WITNESS')),
    PRIMARY KEY (case_file_id, subject_id)
);

CREATE TABLE case_vehicles (
    case_file_id BIGINT NOT NULL REFERENCES case_files (id),
    vehicle_id   BIGINT NOT NULL REFERENCES vehicles (id),
    PRIMARY KEY (case_file_id, vehicle_id)
);

CREATE TABLE subject_vehicles (
    subject_id BIGINT      NOT NULL REFERENCES subjects (id),
    vehicle_id BIGINT      NOT NULL REFERENCES vehicles (id),
    relation   VARCHAR(10) NOT NULL CHECK (relation IN ('OWNER', 'USER')),
    PRIMARY KEY (subject_id, vehicle_id)
);
