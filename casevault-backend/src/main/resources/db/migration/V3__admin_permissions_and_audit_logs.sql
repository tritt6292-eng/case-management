-- SCRUM-405/406/407: quyen quan tri (ma tran muc 7: chi Admin) va bang nhat ky truy cap.
-- Neu script day du cua nhom (SCRUM-141) da co audit_logs va cac quyen nay thi bo file nay va
-- doi hang so trong PermissionCodes cho khop.

INSERT INTO permissions (code, description) VALUES
    ('USER_MANAGE', 'Quan ly nguoi dung, gan vai tro'),
    ('ROLE_VIEW',   'Xem vai tro va quyen'),
    ('AUDIT_VIEW',  'Xem nhat ky truy cap');

INSERT INTO role_permissions (role_id, permission_id, own_only)
SELECT r.id, p.id, FALSE
FROM roles r
JOIN permissions p ON p.code IN ('USER_MANAGE', 'ROLE_VIEW', 'AUDIT_VIEW')
WHERE r.name = 'Admin';

-- FR-AUDIT-02: moi ban ghi gom thoi diem, nguoi dung (hoac ten dang nhap da thu), hanh dong,
-- loai va ma doi tuong, ket qua, dia chi IP. Khong co cot mat khau, ma phien, noi dung tep (FR-AUDIT-07).
CREATE TABLE audit_logs (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    created_at         TIMESTAMPTZ NOT NULL,
    user_id            BIGINT      REFERENCES users (id),
    username_attempted VARCHAR(50),
    action             VARCHAR(50) NOT NULL,
    object_type        VARCHAR(50),
    object_id          BIGINT,
    result             VARCHAR(20) NOT NULL CHECK (result IN ('SUCCESS', 'FAILURE', 'DENIED')),
    ip_address         VARCHAR(45)
);

CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at DESC, id DESC);
CREATE INDEX idx_audit_logs_user_id ON audit_logs (user_id);

-- BR-09: nhat ky chi duoc them, chan sua/xoa o tang CSDL (dung lai ham o V1)
CREATE TRIGGER trg_audit_logs_no_update_delete
    BEFORE UPDATE OR DELETE ON audit_logs
    FOR EACH ROW EXECUTE FUNCTION forbid_modification();

CREATE TRIGGER trg_audit_logs_no_truncate
    BEFORE TRUNCATE ON audit_logs
    FOR EACH STATEMENT EXECUTE FUNCTION forbid_modification();
