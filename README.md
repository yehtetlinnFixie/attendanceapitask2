# Attendance Management API (勤怠管理API)

## Features / 機能概要

| Category                   | Description (English)                          | 説明 (日本語)                |
| -------------------------- | ---------------------------------------------- | ----------------------- |
|  Attendance Registration | Employees can record start/end times           | 社員が出勤・退勤時間を登録可能         |
|  Manager Approval     | Managers can approve/reject attendance         | 管理者が承認または差し戻し可能         |
| Monthly Summary         | Returns total hours and working days per month | 月ごとの勤務時間と日数を集計          |
| Role-Based Security     | MANAGER / EMPLOYEE roles via Spring Security   | Spring Securityによるロール認可 |
| Validation              | DTO-level validation with clear error messages | バリデーションと日本語エラーメッセージ対応   |
| Unified Error Handling  | Custom `GlobalExceptionHandler`                | 共通例外ハンドラを実装             |
| Extensible Design       | Easily replaceable DB and auth system          | DB・認証方式の拡張が容易           |

---

## Tech Stack / 技術構成

| Layer      | Technology                        |
| ---------- | --------------------------------- |
| Backend    | Spring Boot 3.x                   |
| Security   | Spring Security (Basic Auth)      |
| ORM        | Spring Data JPA + Hibernate       |
| Database   | MySQL / PostgreSQL (configurable) |
| Build Tool | Maven                             |
| Language   | Java 17+                          |
| Validation | Jakarta Bean Validation           |
| JSON       | Jackson                           |
| Lombok     | Used for concise model classes    |

---

##  Project Structure / プロジェクト構成

```
src/main/java/com/fixie/AttendanceAPIT2/
├── AttendanceApit2Application.java     # Main entry point
│
├── config/                             # Configuration & Security
│   ├── SecurityConfig.java
│   └── CustomAuthenticationEntryPoint.java
│
├── controller/                         # REST Controllers
│   └── AttendanceController.java
│
├── dto/                                # Request/Response DTOs
│   ├── AttendanceRequest.java
│   ├── AttendanceResponse.java
│   ├── MonthlySummaryResponse.java
│   ├── StandardApiResponse.java
│   └── ErrorResponse.java
│
├── entity/                             # JPA Entities
│   ├── Employee.java
│   └── Attendance.java
│
├── repository/                         # JPA Repositories
│   ├── AttendanceRepository.java
│   └── EmployeeRepository.java
│
├── service/                            # Business Logic
│   └── AttendanceService.java
│
└── exception/                          # Exception Handling
    ├── GlobalExceptionHandler.java
    ├── ApiException.java
    └── (Legacy) NotFoundException, BadRequestException, etc.
```

---

##  Setup & Run / セットアップ手順

### 1️ Prerequisites / 前提条件

* Java 17+
* Maven 3.8+
* MySQL (or any relational DB)
* IDE: IntelliJ IDEA / Eclipse / VS Code

---

#### Endpoints:

| Method | Endpoint                      | Description                   | Role          |
| ------ | ----------------------------- | ----------------------------- | ------------- |
| POST   | `/attendance`                 | Register attendance           | EMPLOYEE      |
| POST   | `/attendance/{id}/approve`    | Approve attendance            | MANAGER       |
| POST   | `/attendance/{id}/reject`     | Reject attendance with reason | MANAGER       |
| GET    | `/attendance`                 | List attendance records       | AUTHENTICATED |
| GET    | `/attendance/summary/monthly` | Get monthly summary           | AUTHENTICATED |

---

## Example Request / 使用例

###  Register Attendance (出勤登録)

**POST** `/attendance`

```json
{
  "employeeId": 101,
  "workDate": "2025-12-24",
  "startTime": "09:00",
  "endTime": "18:00",
  "note": "在宅勤務"
}
```

**Response:**

```json
{
  "status": 201,
  "message": "出勤登録が成功しました。",
  "data": {
    "社員番号": 101,
    "勤務日": "2025-12-24",
    "勤務時間": "9h 00m",
    "状態": "PENDING"
  }
}
```

---

##  Security (セキュリティ)

* Uses **Spring Security Basic Auth** (for demo)
* Default credentials (InMemory):

| Username   | Password | Role     |
| ---------- | -------- | -------- |
| `manager`  | `1234`   | MANAGER  |
| `employee` | `1234`   | EMPLOYEE |

>  For production, replace with DB-based authentication or JWT-based security.

---
