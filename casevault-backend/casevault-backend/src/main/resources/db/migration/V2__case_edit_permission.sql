-- SCRUM-398: quyen "Sua ho so chua dong" (ma tran muc 7): Quan ly ✔, Nghiep vu ◐.
-- Neu script day du cua nhom (SCRUM-141) da co ma quyen tuong ung (vi du CASE_UPDATE)
-- thi doi hang so PermissionCodes.CASE_EDIT cho khop va bo file nay.
INSERT INTO permissions (code, description) VALUES
    ('CASE_EDIT', 'Sua ho so chua dong');

INSERT INTO role_permissions (role_id, permission_id, own_only)
SELECT r.id, p.id, v.own_only
FROM (VALUES
        ('Cán bộ quản lý',   FALSE),
        ('Cán bộ nghiệp vụ', TRUE)
     ) AS v (role_name, own_only)
JOIN roles r       ON r.name = v.role_name
JOIN permissions p ON p.code = 'CASE_EDIT';
