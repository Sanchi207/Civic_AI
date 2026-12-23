# CivicAI – Smart Public Issue Reporting MVP

## Included features
- Citizen registration and login (passwords stored using BCrypt).
- Administrator login with a server-provisioned ADMIN account.
- Citizens can submit complaints and track only their own complaints.
- Admin can view all complaints, change status and review possible duplicate suggestions.
- Existing category suggestion, department assignment, map pin/GPS and image upload are retained.

## Requirements
- Java 17+
- Apache Maven 3.8+
- MySQL 8+

## 1. Database
The application connects to `civicai_db` and can create the database automatically. Configure your MySQL username/password in `src/main/resources/application.properties`:
```properties
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD
```
Hibernate uses `ddl-auto=update` to add the new `users` table and new complaint columns. Back up your database before running this upgraded version.

## 2. Initial admin account
By default, the first startup creates:
- Email: `admin@civicai.local`
- Password: `ChangeMe123!`

Change the default password immediately. You can override the bootstrap credentials before startup with environment variables:
- `CIVICAI_ADMIN_EMAIL`
- `CIVICAI_ADMIN_PASSWORD`

The bootstrap account is created only if that email does not already exist. Public signup always creates CITIZEN accounts; users cannot choose the ADMIN role.

## 3. Run
From this project directory:
```powershell
mvn spring-boot:run
```
Open:
- Citizen portal: http://localhost:8080/
- Login: http://localhost:8080/login.html
- Citizen signup: http://localhost:8080/signup.html
- Admin dashboard: http://localhost:8080/admin.html
- Complaint tracking: http://localhost:8080/track.html

## 4. Duplicate suggestion logic
When a citizen submits a complaint with GPS coordinates, the MVP checks existing complaints:
1. Same suggested category.
2. GPS distance no more than 100 metres.
3. Jaccard similarity of normalized title/description tokens at least 30%.

A match is stored as `possibleDuplicate`, with the matched complaint ID and a similarity score. The admin dashboard offers **Confirm** and **Not duplicate** actions. This is a transparent rule-based similarity heuristic, not a trained semantic AI model. It may miss paraphrases and should be reviewed by an administrator. GPS is required for this location-based comparison; reports without coordinates are not auto-flagged.

## 5. Existing API
- `POST /api/auth/signup`
- `POST /api/auth/login`
- `GET /api/auth/me`
- `POST /api/auth/logout`
- `POST /api/complaints` – citizen only, multipart form
- `GET /api/complaints/mine` – signed-in citizen's complaints
- `GET /api/complaints` – admin only
- `GET /api/complaints/{id}` – owner or admin
- `PATCH /api/complaints/{id}/status` – admin only\n- `PATCH /api/complaints/{id}/priority` – admin only
- `PATCH /api/complaints/{id}/duplicate-review` – admin only
- `GET /api/complaints/stats` – admin only

## Security note
This is a hackathon MVP. It uses server sessions and disables CSRF for its same-origin JSON demo endpoints. Before public deployment, enable CSRF protection, HTTPS, rate limiting, secure session cookie settings, stronger admin provisioning/secrets, audit logging and production-grade validation. Keep MySQL credentials out of source control.
