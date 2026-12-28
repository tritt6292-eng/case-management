# casevault-backend (khung tối thiểu + SCRUM-325)

## Khớp với frontend `casevault` (index.html + script.js)

Backend giờ phục vụ **REST JSON dưới `/api/**`** theo đúng các màn hình, trường và quyền của frontend. Các controller Thymeleaf cũ (`/cases/...`, `/admin/...`, `/account/password`) đã được thay bằng controller trong `vn.casevault.api`; các service và test nghiệp vụ giữ nguyên.

| Màn hình frontend | API | Ghi chú |
|---|---|---|
| Đăng nhập / Đăng ký / Đăng xuất | `POST /api/auth/login`, `/register`, `/logout`, `GET /api/auth/me` | Đăng nhập bằng **email**; đăng ký tạo tài khoản "Người xem". `me` trả `{email, name, role, permissions{7 quyền}}` |
| Vụ việc | `GET/POST /api/cases`, `GET/PUT /api/cases/{id}`, `/stats`, `/meta`, `/{id}/history` | Trường: `title, category, status, assignee, created, description`. Tìm `q` theo mã, tiêu đề, người phụ trách; lọc `status` |
| Đối tượng | `GET/POST /api/subjects`, `GET/PUT /api/subjects/{id}` | `type, name, birth, idn, addr, note`; `idn`, `addr` bị che khi thiếu quyền |
| Phương tiện | `GET/POST /api/vehicles`, `GET/PUT /api/vehicles/{id}` | `vtype, plate, brand, color, chassis, engine, note`; `chassis`, `engine` bị che |
| Người dùng | `GET /api/admin/users`, `PUT /{id}/role`, `POST /{id}/lock`, `/unlock` | Mỗi tài khoản một vai trò; không tự đổi vai trò hay tự khóa mình |
| Vai trò và quyền | `GET/PUT /api/admin/roles` | Đúng 7 nhóm quyền `casesRead … rolesManage`; PUT nhận `{ "Quản lý": {...}, "Người xem": {...} }` |
| Đổi mật khẩu | `POST /api/account/password` | Nhận `{current, next, confirm}` |
| (landing) nhật ký | `GET /api/admin/audit-logs` | Chỉ người có `usersManage` |

Gắn đối tượng/phương tiện (frontend chỉ hiển thị, chưa có nút): `PUT/DELETE /api/cases/{id}/subjects/{sid}`, `/api/cases/{id}/vehicles/{vid}`, `/api/subjects/{id}/vehicles/{vid}` (body `{relation: OWNER|USER}`).

Lỗi trả JSON `{status, code, message}`; thông báo khớp chữ trên giao diện. Trùng giấy tờ/biển số: `409 MSG-X09`, gửi lại với `confirmDuplicate: true` (tương ứng bấm Lưu lần hai).

### Dùng với frontend
1. `mvn spring-boot:run -Dspring-boot.run.profiles=dev` — profile `dev` nạp thêm `db/seed/V100__demo_data.sql`: đúng dữ liệu giả của frontend (8 vụ việc, 10 đối tượng, 10 phương tiện), tài khoản `quanly@casevault.vn` (Quản lý), `xem@casevault.vn` (Người xem), mật khẩu `CaseVault2026!`. Có thêm tài khoản `baole@casevault.vn` (Người xem) vì dữ liệu mẫu có người phụ trách "Lê Quốc Bảo".
2. Phiên bằng cookie. CSRF: gọi `GET /api/auth/me` một lần để nhận cookie `XSRF-TOKEN`, rồi gửi header `X-XSRF-TOKEN` cho mọi POST/PUT/DELETE, và `credentials: 'include'`. Frontend ở origin khác thì khai `casevault.cors.allowed-origins`.
3. Frontend hiện **vẫn chạy bằng localStorage** (chưa sửa theo yêu cầu); backend chỉ cần sẵn sàng để nối.

### Các điểm frontend và nghiệp vụ backend không trùng (cần Trí xác nhận)
1. **Trạng thái và người phụ trách:** form frontend cho chọn tự do, backend vẫn giữ quy trình BR-02..BR-08. Tạo mới luôn ở "Mới" (gửi trạng thái khác: 409 MSG-E05). Sửa trạng thái đi qua `assign`/`changeStatus` nên chỉ chuyển đúng bảng `status_transitions`; trả về từ "Chờ duyệt" và mở lại cần `reason` (frontend chưa có ô này nên hai thao tác đó chưa làm được từ form). Đổi người phụ trách dùng `CaseWorkflowService.reassign` (mới, cần `CASE_ASSIGN`, có lịch sử).
2. **Hồ sơ đã đóng:** frontend cho sửa, backend 409 MSG-E12 (BR-05); chỉ mở lại được.
3. **Người phụ trách** là họ tên của một tài khoản đang hoạt động (frontend gõ tự do); tên không khớp tài khoản nào: 400 MSG-E10. **Loại vụ việc** là chữ tự do: chưa có thì tạo mới trong `case_types`. **Mức ưu tiên** frontend không có: mặc định "Trung bình". **Mô tả** không bắt buộc.
4. **Vai trò gộp còn hai:** `Quản lý` (toàn quyền) và `Người xem`. Migration V4 đổi tên "Cán bộ quản lý" thành "Quản lý", chuyển Admin sang Quản lý và **hạ** "Cán bộ nghiệp vụ" xuống "Người xem" (không nâng quyền), rồi xóa 2 vai trò cũ. Kiểm tra lại nếu đã có dữ liệu thật.
5. **Nhóm quyền ↔ mã quyền:** `casesWrite` bật cả `CASE_EDIT, CASE_ASSIGN, CASE_PROCESS, CASE_REVIEW, CASE_REOPEN` (vì form sửa đổi cả trạng thái); `usersManage` bật thêm `AUDIT_VIEW`; `rolesManage` bật `ROLE_MANAGE` và `ROLE_VIEW`. Quyền được đọc lại từ CSDL ở **mỗi yêu cầu**, nên đổi quyền, đổi vai trò, khóa tài khoản có hiệu lực ngay (khác ghi chú 8 cũ). Không cho lưu phân quyền nếu người lưu mất `rolesManage` của chính mình.
6. **Mật khẩu:** frontend chỉ yêu cầu ≥ 8 ký tự, backend giữ `PasswordPolicy` (≥ 8, có chữ và số, ≤ 72 byte).
7. **Email** thành định danh đăng nhập, bắt buộc và duy nhất (không phân biệt hoa thường); `username` rộng 255 ký tự, tài khoản đăng ký có `username = email`.
8. Mã `MSG-X02..X10` là **tạm** (nội dung khớp chữ trên giao diện, chưa có trong SRS 9.2).
9. **Chưa chạy được build và test** trong môi trường soạn thảo này (không tải được thư viện Maven). Chỉ kiểm tra cú pháp bằng `javac`. Cần chạy `mvn test` và chạy thử với PostgreSQL trước khi dùng.

---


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

**(Đã thay)** Các route Thymeleaf ở đây đã chuyển thành API JSON, xem mục "Khớp với frontend" ở đầu file.

## Module Tài liệu, ghi chú xử lý và API tra cứu (bổ sung)

Bổ sung phần backend còn thiếu so với SRS v0.2: ATT (tài liệu), FR-HIST-02 (ghi chú xử lý) và hai API tra cứu cho giao diện.
Migration mới: `V5__attachments_and_notes.sql` (bảng `attachments`, 3 quyền mới).

### API mới

| Phương thức, đường dẫn | Quyền | Mô tả |
|---|---|---|
| `GET /api/cases/{id}/attachments` | `CASE_READ` | Danh sách tài liệu của hồ sơ, mới nhất trước. Ghi nhật ký `VIEW_ATTACHMENTS` |
| `POST /api/cases/{id}/attachments` | `ATTACHMENT_UPLOAD` | Tải lên một hoặc nhiều tệp. `multipart/form-data`: `files` (nhiều tệp), `previousVersionId` (tuỳ chọn, chỉ với một tệp), `description` (tuỳ chọn). Trả 201 `{items, code: "MSG-S03", message}` |
| `GET /api/attachments/{id}/preview` | `CASE_READ` | Xem trước ảnh (jpg, jpeg, png), `Content-Disposition: inline`. Người chỉ đọc dùng được |
| `GET /api/attachments/{id}/download` | `ATTACHMENT_DOWNLOAD` | Tải xuống. Header `X-File-Integrity: OK` hoặc `MISMATCH` (kèm `X-Message-Code: MSG-W01` khi mã băm không khớp, FR-ATT-08) |
| `POST /api/cases/{id}/notes` | `CASE_NOTE` | Thêm ghi chú xử lý `{content}`, trả 201. Ghi vào lịch sử (action `ADD_NOTE`), xem qua `GET /api/cases/{id}/history` |
| `GET /api/cases/{id}/transitions` | `CASE_READ` | Các hành động chuyển trạng thái người dùng được phép làm ngay lúc này: `[{toStatusId, toStatus, requiresReason, needsAssignee}]`. Dùng `toStatusId` để gọi `POST /api/cases/{id}/transitions` |
| `GET /api/cases/assignees` | `CASE_EDIT` | Danh sách tài khoản đang hoạt động `[{id, name}]` để chọn người phụ trách |

Không có API xoá hoặc ghi đè tài liệu (BR-06, FR-ATT-07). Tải lại tệp là một bản ghi mới, tuỳ chọn trỏ về bản trước bằng `previousVersionId`.

**Đóng và mở lại hồ sơ** đã có sẵn qua `POST /api/cases/{id}/transitions` (Đã duyệt → Đã đóng cần `CASE_REVIEW`; Đã đóng → Đang xử lý cần `CASE_REOPEN` và lý do). **Gửi duyệt** (Đang xử lý → Chờ duyệt) bắt buộc đã có ít nhất một ghi chú xử lý (MSG-X01), nên giao diện cần cho nhập ghi chú trước.

### Quy tắc tải lên (FR-ATT-02, NFR-SEC-03)

- Thứ tự kiểm tra: hồ sơ tồn tại (404) → quyền (403) → hồ sơ đã đóng (409) → dữ liệu (400, 413, 415).
- Cho phép `jpg, jpeg, png, pdf, docx, xlsx`, tối đa 20 MB mỗi tệp (cấu hình `casevault.attachments.*`; `mp4` là mức "Nên có", chỉ bật khi OTS xác nhận).
- Không tin tên tệp hay `Content-Type` của trình duyệt: kiểm tra đuôi tệp **và** chữ ký nội dung (ví dụ `.exe` đổi tên thành `.pdf` bị từ chối, MSG-E08).
- Tên lưu trong kho là UUID do hệ thống sinh, không dùng tên người dùng đặt, nên không ghi đè được và không đi ra ngoài thư mục kho.
- Tính SHA-256 trong lúc ghi tệp, lưu ở cột `file_hash`. Tải nhiều tệp: tất cả hoặc không (một tệp sai thì không lưu tệp nào).
- Mỗi tệp tải lên ghi một dòng lịch sử `UPLOAD_ATTACHMENT` và một bản ghi nhật ký `UPLOAD_ATTACHMENT`.
- Kho tệp ở `casevault.attachments.storage-dir` (mặc định `./data/attachments`; trong Docker là volume `casevault-files` gắn vào `/data/attachments`).

### Quyền mới và nhóm quyền trên màn hình Vai trò

| Mã quyền | Thuộc nhóm trên giao diện | Mặc định |
|---|---|---|
| `ATTACHMENT_UPLOAD`, `CASE_NOTE` | "Tạo và sửa hồ sơ vụ việc" (`casesWrite`) | Quản lý có, Người xem không |
| `ATTACHMENT_DOWNLOAD` | "Xem trường dữ liệu nhạy cảm" (`sensitiveRead`) | Quản lý có, Người xem không |

Nhờ gộp vào các nhóm có sẵn nên màn hình Vai trò và quyền không cần thêm công tắc mới. Xem danh sách và xem trước ảnh dùng `CASE_READ`, nên Người xem xem được nhưng không tải xuống (SRS mục 7).

### Lưu ý khi nâng cấp CSDL đã có dữ liệu mẫu

`V100__demo_data.sql` (profile `dev`) đã được áp dụng trên CSDL cũ, nên V5 có số thấp hơn. Đã bật `spring.flyway.out-of-order: true` để V5 vẫn được áp dụng. Cách khác: `docker compose down -v` rồi chạy lại (mất dữ liệu thử).

### Cần Trí/Nhóm xác nhận

- Giới hạn ghi chú 2000 ký tự (`CaseNoteService.MAX_LENGTH`) là do nhóm chọn, SRS chưa nêu.
- Gộp 3 quyền mới vào nhóm quyền hiện có (bảng trên) thay vì thêm công tắc riêng.
- Chưa làm (mức "Nên có" hoặc "Có thể"): xoá mềm và khôi phục tài liệu (FR-EXT-06), video mp4 (FR-ATT-09), gắn nhãn tài liệu qua API sửa (FR-ATT-10, hiện chỉ nhập `description` lúc tải lên).
