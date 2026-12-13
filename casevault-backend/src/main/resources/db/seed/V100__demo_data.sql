-- =====================================================================
-- Du lieu mau GIONG HET du lieu gia trong frontend (script.js). CHI DUNG CHO MOI TRUONG DEV (BR-12).
-- Bat bang profile dev: --spring.profiles.active=dev  (xem application-dev.yml).
-- Mat khau chung cua tai khoan mau: CaseVault2026!
-- =====================================================================

INSERT INTO users (username, password_hash, full_name, email, status) VALUES
  ('quanly@casevault.vn', '$2a$10$6ysSsmcezewS2goJ.oy.j.iJer57J4JysiArwqaVbaFzbJJPDrgii', 'Nguyễn Văn An', 'quanly@casevault.vn', 'ACTIVE'),
  ('xem@casevault.vn',    '$2a$10$6ysSsmcezewS2goJ.oy.j.iJer57J4JysiArwqaVbaFzbJJPDrgii', 'Trần Minh Hà',   'xem@casevault.vn',    'ACTIVE'),
  ('baole@casevault.vn',  '$2a$10$6ysSsmcezewS2goJ.oy.j.iJer57J4JysiArwqaVbaFzbJJPDrgii', 'Lê Quốc Bảo',    'baole@casevault.vn',  'ACTIVE');

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM (VALUES
  ('quanly@casevault.vn', 'Quản lý'), ('xem@casevault.vn', 'Người xem'), ('baole@casevault.vn', 'Người xem')
) AS v (email, role_name)
JOIN users u ON u.email = v.email JOIN roles r ON r.name = v.role_name;

INSERT INTO case_files (case_code, title, case_type_id, description, received_date, priority, status_id, assignee_id, created_by)
SELECT v.code, v.title, t.id, 'Hồ sơ vụ việc mẫu. Cập nhật thông tin và tiến độ xử lý tại đây.', v.received::date, 'Trung bình',
       s.id, a.id, (SELECT id FROM users WHERE email = 'quanly@casevault.vn')
FROM (VALUES
  ('VV-2026-00001', 'Tranh chấp hợp đồng thuê kho', 'Hợp đồng', 'Mới', 'quanly@casevault.vn', '2026-01-01'),
  ('VV-2026-00002', 'Báo mất giấy tờ xe', 'Tài sản', 'Đã phân công', 'xem@casevault.vn', '2026-02-02'),
  ('VV-2026-00003', 'Khiếu nại chất lượng lô hàng', 'Khiếu nại', 'Đang xử lý', 'baole@casevault.vn', '2026-03-03'),
  ('VV-2026-00004', 'Vi phạm quy định lưu kho', 'Tuân thủ', 'Chờ duyệt', 'quanly@casevault.vn', '2026-04-04'),
  ('VV-2026-00005', 'Sự cố mất tài sản văn phòng', 'Hợp đồng', 'Đã duyệt', 'xem@casevault.vn', '2026-05-05'),
  ('VV-2026-00006', 'Đối chiếu hồ sơ nhập khẩu', 'Tài sản', 'Đã đóng', 'baole@casevault.vn', '2026-06-06'),
  ('VV-2026-00007', 'Kiểm tra giấy phép vận chuyển', 'Khiếu nại', 'Đã đóng', 'quanly@casevault.vn', '2026-07-07'),
  ('VV-2026-00008', 'Tiếp nhận phản ánh từ khách hàng', 'Tuân thủ', 'Đã đóng', 'xem@casevault.vn', '2026-08-08')
) AS v (code, title, category, status, assignee_email, received)
JOIN case_types t ON t.name = v.category
JOIN case_statuses s ON s.name = v.status
JOIN users a ON a.email = v.assignee_email
ORDER BY v.code;

SELECT setval('case_code_seq', (SELECT COALESCE(MAX(substring(case_code FROM 9)::BIGINT), 0) FROM case_files));

-- Doi tuong (thu tu = ma 1..10, giong frontend)
INSERT INTO subjects (subject_type, name, birth_date, id_number, address, note) VALUES
  ('INDIVIDUAL', 'Nguyễn Văn Hưng', '1985-03-12', '079085001234', '12 Lê Lợi, Quận 1, TP.HCM', NULL),
  ('INDIVIDUAL', 'Trần Thị Mai', '1990-07-25', '001190004567', '45 Nguyễn Trãi, Quận 5, TP.HCM', 'Liên hệ qua số điện thoại cơ quan'),
  ('ORGANIZATION', 'Công ty TNHH Vận tải Đại Phát', '2012-05-02', '0312345678', '88 Xa lộ Hà Nội, TP. Thủ Đức', NULL),
  ('INDIVIDUAL', 'Lê Quốc Bảo', '1978-11-03', '048078002345', '7 Hùng Vương, Đà Nẵng', NULL),
  ('INDIVIDUAL', 'Phạm Thanh Tùng', '1995-01-30', '079095003456', '21 Cách Mạng Tháng 8, Quận 3, TP.HCM', NULL),
  ('ORGANIZATION', 'Công ty CP Kho vận Sao Việt', '2008-09-15', '0301234567', '15 Tôn Đức Thắng, Quận 1, TP.HCM', NULL),
  ('INDIVIDUAL', 'Võ Minh Khoa', '1982-06-18', '079082004567', '102 Pasteur, Quận 3, TP.HCM', NULL),
  ('INDIVIDUAL', 'Đặng Thu Hà', '1988-12-09', '001188005678', '33 Trần Phú, Hà Nội', NULL),
  ('INDIVIDUAL', 'Hoàng Gia Phúc', '1999-04-21', '079099006789', '9 Điện Biên Phủ, Bình Thạnh, TP.HCM', NULL),
  ('ORGANIZATION', 'Công ty TNHH Thương mại Minh Long', '2015-02-11', NULL, '235 Nguyễn Văn Cừ, Quận 5, TP.HCM', NULL);

-- Phuong tien (thu tu = ma 1..10, giong frontend)
INSERT INTO vehicles (vehicle_type, plate, brand, color, chassis_number, engine_number, note) VALUES
  ('Ô tô', '51A-123.45', 'Toyota', 'Trắng', 'RL4BA0C0000012345', '1NZ0123456', NULL),
  ('Xe máy', '59X1-678.90', 'Honda', 'Đỏ', 'RLHJF1234567890', 'JF5612345', 'Có vết xước bên phải'),
  ('Xe tải', '51C-456.78', 'Hyundai', 'Xanh', 'KMFWB2LSAHU123456', 'D4DB9876543', NULL),
  ('Xe máy', '30F-111.22', 'Yamaha', 'Đen', 'RLCUG1234567', 'G3E1234567', NULL),
  ('Ô tô', '51H-999.88', 'Kia', 'Bạc', 'RNKMC1234567890', 'G4LA123456', NULL),
  ('Xe tải', '29C-333.44', 'Isuzu', 'Trắng', 'JAAN1R5E123456', '4JJ1123456', NULL),
  ('Xe đạp điện', NULL, 'VinFast', 'Xanh', NULL, NULL, 'Chưa có biển số'),
  ('Xe máy', '43B1-222.33', 'Honda', 'Xám', 'RLHJA7654321', 'JA3987654', NULL),
  ('Ô tô', '51F-246.80', 'Mazda', 'Đen', 'JM7BP1234567890', 'PE1234567', NULL),
  ('Xe máy', '59P1-135.79', 'SYM', 'Trắng', 'RFVSA1234567', 'SA1234567', NULL);

INSERT INTO case_subjects (subject_id, case_file_id, relation)
SELECT v.sid, c.id, v.rel FROM (VALUES
  (1, 'VV-2026-00001', 'RELATED'),
  (1, 'VV-2026-00007', 'REPRESENTATIVE'),
  (2, 'VV-2026-00001', 'WITNESS'),
  (3, 'VV-2026-00003', 'REPRESENTATIVE'),
  (3, 'VV-2026-00004', 'RELATED'),
  (4, 'VV-2026-00002', 'RELATED'),
  (5, 'VV-2026-00005', 'RELATED'),
  (6, 'VV-2026-00001', 'REPRESENTATIVE'),
  (6, 'VV-2026-00006', 'REPRESENTATIVE'),
  (8, 'VV-2026-00008', 'RELATED'),
  (9, 'VV-2026-00007', 'WITNESS')
) AS v (sid, code, rel) JOIN case_files c ON c.case_code = v.code;

INSERT INTO case_vehicles (vehicle_id, case_file_id)
SELECT v.vid, c.id FROM (VALUES
  (1, 'VV-2026-00001'),
  (2, 'VV-2026-00002'),
  (3, 'VV-2026-00003'),
  (3, 'VV-2026-00004'),
  (4, 'VV-2026-00005'),
  (5, 'VV-2026-00007'),
  (6, 'VV-2026-00006'),
  (8, 'VV-2026-00008'),
  (9, 'VV-2026-00001'),
  (9, 'VV-2026-00007')
) AS v (vid, code) JOIN case_files c ON c.case_code = v.code;

INSERT INTO subject_vehicles (subject_id, vehicle_id, relation) VALUES
  (1, 1, 'OWNER'),
  (4, 2, 'OWNER'),
  (3, 3, 'OWNER'),
  (2, 3, 'USER'),
  (5, 4, 'USER'),
  (6, 5, 'OWNER'),
  (9, 5, 'USER'),
  (6, 6, 'OWNER'),
  (8, 7, 'OWNER'),
  (8, 8, 'USER'),
  (1, 9, 'USER');
