# case-management
Xây dựng hệ thống quản lý vụ việc và hồ sơ nghiệp vụ

## Cấu trúc thư mục

```
case-management/
├── casevault/            Frontend (HTML, CSS, JavaScript)
├── casevault-backend/    Backend (Spring Boot 3.3, Java 21, PostgreSQL, Flyway)
├── docker-compose.yml    Chạy cả hệ thống bằng Docker
├── .env.example          Mẫu biến môi trường (sao chép thành .env)
└── README.md
```

Chi tiết backend (API, migration, dữ liệu mẫu): xem `casevault-backend/README.md`.

## Chạy bằng Docker

Yêu cầu: Docker Desktop đã chạy.

```powershell
copy .env.example .env
docker compose up -d --build
```

- Frontend: http://localhost:5500
- Backend: http://localhost:8080/api/auth/me (trả về 401 dạng JSON là backend đang chạy)
- Xem log backend: `docker compose logs -f backend`
- Tắt: `docker compose down`; xóa cả dữ liệu DB: `docker compose down -v`

Lưu ý: frontend hiện chưa gọi API backend (dữ liệu còn lưu bằng localStorage).
