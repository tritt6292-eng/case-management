-- =====================================================================
-- V5: module Tai lieu (ATT) va ghi chu xu ly (HIST)
--  - bang attachments theo ERD v5 (FR-ATT-03, 04, 07): tep nam o kho tep, CSDL giu metadata va ma bam SHA-256
--  - 3 quyen moi: ATTACHMENT_UPLOAD, ATTACHMENT_DOWNLOAD, CASE_NOTE (ma tran phan quyen muc 7)
--    Xem danh sach va xem truoc tai lieu dung lai quyen CASE_READ (Nguoi xem duoc phep, SRS muc 7).
-- Khi ghep voi script day du cua nhom (SCRUM-141) thi doi chieu lai ten bang, ten cot va ma quyen.
-- =====================================================================

INSERT INTO permissions (code, description) VALUES
    ('ATTACHMENT_UPLOAD',   'Tai tai lieu len ho so chua dong'),
    ('ATTACHMENT_DOWNLOAD', 'Tai tai lieu xuong'),
    ('CASE_NOTE',           'Them ghi chu xu ly');

-- Quan ly co day du; Nguoi xem khong co (khong tai len, khong tai xuong, khong them ghi chu)
INSERT INTO role_permissions (role_id, permission_id, own_only)
SELECT r.id, p.id, FALSE
FROM roles r
JOIN permissions p ON p.code IN ('ATTACHMENT_UPLOAD', 'ATTACHMENT_DOWNLOAD', 'CASE_NOTE')
WHERE r.name = 'Quản lý'
ON CONFLICT (role_id, permission_id) DO NOTHING;

CREATE TABLE attachments (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    case_file_id        BIGINT       NOT NULL REFERENCES case_files (id),
    -- FR-ATT-07: tai lai tep la mot ban ghi moi, tro ve ban truoc; khong ghi de
    previous_version_id BIGINT       REFERENCES attachments (id),
    original_name       VARCHAR(255) NOT NULL,
    -- ten luu trong kho tep (UUID + duoi tep), khong lay tu nguoi dung
    stored_name         VARCHAR(255) NOT NULL UNIQUE,
    -- duoi tep viet thuong: jpg, jpeg, png, pdf, docx, xlsx (FR-ATT-02)
    file_type           VARCHAR(100) NOT NULL,
    file_size           BIGINT       NOT NULL CHECK (file_size >= 0),
    -- FR-ATT-04: SHA-256 dang hex viet thuong, tinh khi tai len
    file_hash           CHAR(64)     NOT NULL CHECK (file_hash ~ '^[0-9a-f]{64}$'),
    description         VARCHAR(500),
    uploaded_by         BIGINT       NOT NULL REFERENCES users (id),
    uploaded_at         TIMESTAMPTZ  NOT NULL,
    -- BR-06: khong xoa cung
    deleted_at          TIMESTAMPTZ
);

CREATE INDEX idx_attachments_case ON attachments (case_file_id, uploaded_at DESC, id DESC);
