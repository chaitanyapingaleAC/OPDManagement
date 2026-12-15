# OPD Live - Smart Clinic Queue Management System

A simple Spring Boot 3.5.16 + Java 17 + Thymeleaf + MySQL + Spring Security web application and REST API for managing outpatient clinic services and OPD tokens.

## Features

- **Public Pages**: Home page with active clinic services, patient registration, and login.
- **Patient Portal** (`ROLE_USER`):
  - Patient dashboard with today's active token and recent token summary
  - Service listing and OPD token booking (today or future date, one active token per day)
  - Token confirmation slip and full token history
- **Admin Portal** (`ROLE_ADMIN`):
  - Admin dashboard with daily token and clinic statistics
  - Clinic service CRUD (add, edit, activate, deactivate)
  - Live queue management (filter by date/service, call next patient, mark called/completed/cancelled)
  - Full token history table
- **Security**:
  - Session-based form login (`BCryptPasswordEncoder`) for Thymeleaf web pages
  - Stateless JWT authentication (`Authorization: Bearer <token>`) for `/api/**` REST endpoints
- **REST APIs for Postman**:
  - `POST /api/auth/register` (public)
  - `POST /api/auth/login` (public)
  - `GET /api/services` (public)
  - `POST /api/tokens` (authenticated)
  - `GET /api/tokens/my` (authenticated)
  - `GET /api/tokens/{id}` (owner or admin)
  - `GET /api/tokens` (admin only, optional `?date=YYYY-MM-DD&serviceId=1`)
  - `PUT /api/tokens/call-next` (admin only, optional `?date=YYYY-MM-DD&serviceId=1`)
  - `PUT /api/tokens/{id}/status` (admin only)
  - `DELETE /api/tokens/{id}` (admin only)

## Prerequisites

- Java 17+
- MySQL 8+ running on `localhost:3306`
- Maven Wrapper (`mvnw.cmd` / `./mvnw`)

## Database Configuration

Create the database in MySQL (or run `sample-data.sql`):

```sql
CREATE DATABASE IF NOT EXISTS opd_management_db;
```

Default credentials in `src/main/resources/application.properties`:
- `spring.datasource.url=jdbc:mysql://localhost:3306/opd_management_db`
- `spring.datasource.username=root`
- `spring.datasource.password=1234`

To load sample services, a sample patient, and a sample token without deleting existing records:

```bash
mysql -u root -p1234 < sample-data.sql
```

## Default Credentials

- **Admin** (seeded automatically on startup by `DataSeeder`):
  - Email: `admin@opdlive.com`
  - Password: `Admin@123` (or `OPD_ADMIN_PASSWORD` env var)
- **Sample Patient** (if `sample-data.sql` is imported, or register a new patient at `/register`):
  - Email: `patient@opdlive.com`
  - Password: `Patient@123`

## Running the Application

```powershell
.\mvnw.cmd spring-boot:run
```

Open in browser: `http://localhost:8080`

Run tests:

```powershell
.\mvnw.cmd test
```

## Postman Testing Guide

1. **Login as Patient or Admin**:
   - `POST http://localhost:8080/api/auth/login`
   - Body (JSON):
     ```json
     {
       "email": "admin@opdlive.com",
       "password": "Admin@123"
     }
     ```
   - Copy the returned `token`.

2. **Register a New Patient**:
   - `POST http://localhost:8080/api/auth/register`
   - Body (JSON):
     ```json
     {
       "name": "Priya Verma",
       "email": "priya@example.com",
       "password": "Password@123",
       "mobile": "9876501234"
     }
     ```

3. **List Active Services**:
   - `GET http://localhost:8080/api/services`

4. **Book a Token** (Patient/User Bearer token):
   - `POST http://localhost:8080/api/tokens`
   - Header: `Authorization: Bearer <patient_jwt>`
   - Body (JSON):
     ```json
     {
       "serviceId": 1,
       "visitDate": "2026-12-14"
     }
     ```

5. **Get My Tokens**:
   - `GET http://localhost:8080/api/tokens/my`
   - Header: `Authorization: Bearer <patient_jwt>`

6. **Admin Queue Operations** (Admin Bearer token):
   - `GET http://localhost:8080/api/tokens`
   - `PUT http://localhost:8080/api/tokens/call-next`
   - `PUT http://localhost:8080/api/tokens/{id}/status` with `{"status": "COMPLETED"}`
   - `DELETE http://localhost:8080/api/tokens/{id}`
