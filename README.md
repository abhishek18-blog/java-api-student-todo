# Student Management REST API

A beginner-friendly Spring Boot 3 REST API using `JdbcTemplate` and MySQL.

## Prerequisites

- **Java 21**
- **Maven 3.8+**
- **MySQL** (e.g., XAMPP MySQL or standalone MySQL on `localhost:3306`)

## 1. Database Setup

Run `schema.sql` in phpMyAdmin or the MySQL CLI to create the `student_db` database and `students` table:

```bash
mysql -u root < schema.sql
```

Default connection settings live in `.env` (loaded automatically by `src/main/resources/application.properties` and ignored by git).

Copy `.env.example` to `.env` and set your MySQL credentials if needed:

```bash
cp .env.example .env
```

Then update `DB_USERNAME` and `DB_PASSWORD` in `.env`.

## 2. Run the Application

```bash
mvn spring-boot:run
```

Or build an executable JAR and run it:

```bash
mvn package
java -jar target/student-api-1.0.0.jar
```

The app starts on `http://localhost:8080`.

Open `http://localhost:8080/` in your browser to use the built-in Student Management web UI (view, search, add, edit, and delete students).

## 3. Run Tests

```bash
mvn test
```

## 4. API Endpoints

| Method | Endpoint | Description | Success Status |
|---|---|---|---|
| `POST` | `/api/students` | Create a new student | `201 Created` |
| `GET` | `/api/students` | Get all students | `200 OK` |
| `GET` | `/api/students/{id}` | Get a student by ID | `200 OK` |
| `PUT` | `/api/students/{id}` | Update a student by ID | `200 OK` |
| `DELETE` | `/api/students/{id}` | Delete a student by ID | `204 No Content` |

### Examples (`curl`)

Create a student:
```bash
curl -X POST http://localhost:8080/api/students \
  -H "Content-Type: application/json" \
  -d '{"name":"Alice Smith","email":"alice@example.com","course":"Computer Science"}'
```

Get all students:
```bash
curl http://localhost:8080/api/students
```

Get one student:
```bash
curl http://localhost:8080/api/students/1
```

Update a student:
```bash
curl -X PUT http://localhost:8080/api/students/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Alice Smith","email":"alice@example.com","course":"Data Science"}'
```

Delete a student:
```bash
curl -X DELETE http://localhost:8080/api/students/1
```
