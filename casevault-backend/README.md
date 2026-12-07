# casevault-backend (khung tối thiểu + SCRUM-325)

Hệ thống quản lý vụ việc và hồ sơ nghiệp vụ, HKDN OTS 02. Spring Boot 3.3 (Java 21), Thymeleaf phía server (SCRUM-273), PostgreSQL, Flyway.

## Đã làm trong gói này

| Jira | Nội dung | File chính |
|---|---|---|
| SCRUM-345 | Service kiểm tra chuyển hợp lệ từ bảng `status_transitions` | `caseflow/service/StatusTransitionService.java` |
| SCRUM-346 | Phân công và đổi trạng thái (`POST /cases/{id}/assign`, `POST /cases/{id}/transitions`) | `CaseWorkflowService.java`, `web/CaseWorkflowController.java` |
| SCRUM-347 | Unit test các nhánh BR-02 đến BR-08 | `src/test/.../CaseWorkflowServiceTest.java`, `StatusTransitionServiceTest.java` |
| SCRUM-408 | Chặn mọi thay đổi khi hồ sơ đã đóng (BR-05, MSG-E12), dùng cột `is_closed` | `CaseLockGuard.java` |
| SCRUM-409 | Sửa hồ sơ, ghi giá trị cũ và mới vào lịch sử (FR-CASE-08); `POST /cases/{id}` | `CaseUpdateService.java`, `web/CaseEditController.java` |
| SCRUM-398 | Không có chức năng xóa cứng hồ sơ (FR-CASE-14) | `CaseFileRepository.java` + `CaseFileRepositoryContractTest.java` |
| SCRUM-425 | Tạo, sửa tài khoản: mật khẩu băm, trùng tên đăng nhập MSG-E11, ít nhất một vai trò | `user/service/UserAdminService.java` |
| SCRUM-426 | Khóa, mở khóa, gán vai trò; không tự khóa mình (BR-10, BR-11) | `UserAdminService.java`, `user/web/UserAdminController.java` |
| SCRUM-427 | Admin xem vai trò và quyền từng vai trò (kèm ký hiệu ◐) | `RoleQueryService.java`, `user/web/RoleController.java` |
| SCRUM-428 | Đổi mật khẩu của chính mình (kiểm tra mật khẩu cũ, chính sách mật khẩu) | `PasswordService.java`, `security/PasswordPolicy.java` |
| SCRUM-429 | Admin xem và lọc nhật ký, phân trang, mới nhất trước; việc xem cũng được ghi | `audit/AuditLogQueryService.java`, `audit/web/AuditLogController.java` |
| SCRUM-430 | Ghi nhật ký vào `audit_logs`; bị từ chối ghi trong transaction riêng; log tầng bộ lọc | `audit/DbAccessAuditLogger.java`, `security/AuditingAccessDeniedHandler.java` |
| (khung) | Security tối thiểu, Flyway V1, xử lý lỗi theo MSG | `config/`, `security/`, `common/`, `db/migration/` |

Phần khung chỉ để SCRUM-325 chạy được. Đăng nhập đầy đủ (SCRUM-146), CRUD hồ sơ (SCRUM-150/152) và khung dự án (SCRUM-134) là việc của Bảo và Hào; khi họ merge thì giữ package `caseflow` và thay phần khung.

## Cách chạy

```bash
# 1. PostgreSQL
docker run -d --name casevault-db -e POSTGRES_DB=casevault -e POSTGRES_USER=casevault \
  -e POSTGRES_PASSWORD=casevault -p 5432:5432 postgres:16

# 2. Test (không cần CSDL)
mvn test

# 3. Chạy ứng dụng (Flyway tự tạo bảng và dữ liệu khởi tạo)
mvn spring-boot:run
```

## Dữ liệu thử (chỉ dữ liệu giả, BR-12)

```sql
CREATE EXTENSION IF NOT EXISTS pgcrypto;   -- hash $2a$ tương thích BCryptPasswordEncoder
INSERT INTO users (username, password_hash, full_name, status) VALUES
 ('quanly',   crypt('Test1234', gen_salt('bf')), 'Quản lý A',   'ACTIVE'),
 ('nghiepvu', crypt('Test1234', gen_salt('bf')), 'Nghiệp vụ B', 'ACTIVE');
INSERT INTO user_roles SELECT u.id, r.id FROM users u, roles r
 WHERE (u.username, r.name) IN (('quanly','Cán bộ quản lý'), ('nghiepvu','Cán bộ nghiệp vụ'));
INSERT INTO case_types (name) VALUES ('Loại A');
INSERT INTO case_files (case_code, title, case_type_id, description, received_date, priority, status_id, created_by)
 SELECT 'VV-2026-00001', 'Vụ việc mẫu', 1, 'Mô tả', CURRENT_DATE, 'Cao', s.id, u.id
 FROM case_statuses s, users u WHERE s.name = 'Mới' AND u.username = 'nghiepvu';
```

Đăng nhập tại `/login`, rồi gửi POST (có `_csrf`) tới `/cases/1/assign` với `assigneeId`. Trang chi tiết `GET /cases/{id}` (SCR-03) chưa có (SCRUM-338), nên redirect sau khi thành công sẽ ra 404 cho tới lúc đó.

## Quyết định và giả định cần Trí xác nhận

1. **MSG-X01 (tạm):** gửi duyệt khi chưa có ghi chú xử lý (GĐ-08). SRS 9.2 chưa có thông báo.
2. **BR-04** trả 403 với MSG-E04 (GĐ-07).
3. **Reopen thiếu lý do** trả 400 với MSG-E10.
4. **Phân công chỉ khi hồ sơ ở Mới** (GĐ-06), tự đúng nhờ bảng chuyển trạng thái, không hard-code.
5. **Quyền theo dòng chuyển** (cột `required_permission_id`): `CASE_ASSIGN`, `CASE_PROCESS`, `CASE_REVIEW`, `CASE_REOPEN`. Cần khớp với 20 quyền trong script đầy đủ (SCRUM-141).
6. **Ghi chú xử lý:** service đếm bản ghi `processing_history.action = 'ADD_NOTE'`; module ghi chú (UC-HIST-02) phải ghi đúng giá trị này.
7. **Nhật ký:** chỉ có điểm gọi `AccessAuditLogger` (bản tạm ghi ra log). SCRUM-407/430 thay bằng ghi vào `audit_logs`.
8. Tên trạng thái được tham chiếu bằng tên (`StatusNames`) cho BR-03/04/08; nếu OTS đổi tên trạng thái thì sửa một file này.

## SCRUM-398: cách các module khác dùng khóa hồ sơ đã đóng

Mọi chức năng ghi dữ liệu gắn với hồ sơ phải gọi `CaseLockGuard.assertEditable(caseId)` trước khi ghi (nó trả 404 nếu không có hồ sơ, 409 MSG-E12 nếu đã đóng):
tải lên và xóa tài liệu, gắn và gỡ đối tượng, gắn và gỡ phương tiện, thêm ghi chú xử lý. Mở lại hồ sơ là chuyển trạng thái nên không qua guard.

Giả định cần Trí xác nhận (SCRUM-398):
1. **Quyền sửa hồ sơ** là `CASE_EDIT` (Quản lý ✔, Nghiệp vụ ◐), thêm bằng `V2__case_edit_permission.sql`. Phải khớp mã quyền trong script đầy đủ của SCRUM-141.
2. **Thứ tự kiểm tra khi sửa:** 404, rồi quyền (403), rồi hồ sơ đã đóng (409 MSG-E12), rồi dữ liệu (400 MSG-E10). Người không có quyền không biết hồ sơ đã đóng.
3. **Một lần sửa là một bản ghi lịch sử** liệt kê các trường đã đổi (dạng `Tiêu đề: "cũ" → "mới"`). Sửa mà không có gì khác thì không ghi lịch sử và không đổi `updated_at`.
4. **Không sửa** mã vụ việc (BR-01), trạng thái và người phụ trách; hai trường sau đi qua chuyển trạng thái.
5. **SCRUM-152 (Hào) ghi "sửa và xóa hồ sơ":** "xóa" chỉ được là xóa mềm (`deleted_at`) theo FR-CASE-14 và BR-06. `CaseFileRepository` cố ý không có `delete*`.
6. `POST /cases/{caseId}` hiện nằm trong `CaseEditController`; khi Hào có `CaseController` thì chuyển route vào đó, giữ nguyên `CaseUpdateService`.
7. `GET /cases/{caseId}/edit` (form sửa, SCR-04) chưa làm vì phụ thuộc SCRUM-150/338.

## SCRUM-405, 406, 407: quyết định và giả định cần Trí xác nhận

**Cấu trúc:** `Actor` và `PermissionCodes` chuyển sang package `security` để module `user` và `audit` dùng chung. Migration thêm `V3__admin_permissions_and_audit_logs.sql` (3 quyền `USER_MANAGE`, `ROLE_VIEW`, `AUDIT_VIEW` cho Admin và bảng `audit_logs` có trigger chặn sửa/xóa). Cũng như V1, V2: khi ghép với script đầy đủ của SCRUM-141 thì bỏ file trùng và khớp lại mã quyền.

1. **Ghi nhật ký bị từ chối trong transaction riêng.** Nếu ghi cùng transaction với thao tác bị từ chối thì việc ném lỗi 403 sẽ rollback luôn dòng nhật ký. Bản ghi SUCCESS thì tham gia transaction của thao tác.
2. **Lỗi ghi nhật ký không bị nuốt:** thao tác sẽ lỗi theo (UC-AUDIT-02 ghi "chờ quyết định nhóm"). Cần nhóm chốt.
3. **SCRUM-158 (log cơ bản, đã xong) có thể trùng:** điểm nối là interface `AccessAuditLogger`; khi ghép, thống nhất tên hành động theo `AuditActions` và để một implementation duy nhất.
4. **Mô-đun tải xuống tài liệu chưa có trong khung này:** khi làm UC-ATT-03, phải gọi `audit.record(userId, AuditActions.DOWNLOAD_ATTACHMENT, "Attachment", id, result)` kể cả khi bị từ chối. Đăng nhập thành công/thất bại và đăng xuất cũng thuộc 146/158.
5. **Chính sách mật khẩu:** tối thiểu 8 ký tự (cấu hình `casevault.security.password-min-length`, chờ OTS), có chữ và số, tối đa 72 byte vì BCrypt cắt từ byte 73 trở đi.
6. **Tự khóa mình** trả 400 MSG-E10 (theo openapi). **Mật khẩu hiện tại sai** hoặc **mật khẩu mới yếu** cũng trả 400 MSG-E10; sai mật khẩu hiện tại ghi nhật ký FAILURE.
7. **Chưa có bảo vệ chống Admin tự gỡ vai trò Admin của mình hoặc khóa Admin cuối cùng:** SRS chưa nêu. Nên bổ sung nếu OTS đồng ý.
8. **Chưa vô hiệu hóa phiên đang đăng nhập** khi khóa tài khoản hoặc đổi mật khẩu; tài khoản bị khóa chỉ không đăng nhập mới được.
9. **IP trong nhật ký** lấy từ `getRemoteAddr()`. Sau reverse proxy cần bật `server.forward-headers-strategy` để không ghi IP của proxy.
10. **Chưa làm:** sửa vai trò, gán quyền từ giao diện (FR-AUTH-09, Nên có), xuất nhật ký CSV (FR-AUDIT-06, Có thể), các trang biểu mẫu `GET /admin/users/new` và `/edit`.

**Template còn thiếu (nhóm frontend):** `admin/users/list`, `admin/roles/list`, `admin/audit-logs`, `account/password` nhận thuộc tính `view`. Tới khi có thì các route GET tương ứng trả lỗi; các POST đã chạy (redirect).
