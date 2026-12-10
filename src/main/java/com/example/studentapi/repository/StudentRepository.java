package com.example.studentapi.repository;

import com.example.studentapi.model.Student;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

/**
 * Handles all SQL database operations for the "students" table using Spring's JdbcTemplate.
 */
@Repository
public class StudentRepository {

    private final JdbcTemplate jdbcTemplate;

    // Maps each row returned by a SELECT query into a Student Java object
    private final RowMapper<Student> studentRowMapper = (rs, rowNum) -> new Student(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("email"),
            rs.getString("course")
    );

    // Constructor-based dependency injection: Spring automatically supplies JdbcTemplate
    public StudentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Inserts a new student row into MySQL and populates the auto-generated ID.
     */
    public Student save(Student student) {
        String sql = "INSERT INTO students (name, email, course) VALUES (?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        // Using a PreparedStatement so MySQL returns the AUTO_INCREMENT primary key
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, student.getName());
            ps.setString(2, student.getEmail());
            ps.setString(3, student.getCourse());
            return ps;
        }, keyHolder);

        Number generatedId = keyHolder.getKey();
        if (generatedId != null) {
            student.setId(generatedId.longValue());
        }
        return student;
    }

    /**
     * Fetches every student record ordered by ID ascending.
     */
    public List<Student> findAll() {
        String sql = "SELECT id, name, email, course FROM students ORDER BY id ASC";
        return jdbcTemplate.query(sql, studentRowMapper);
    }

    /**
     * Looks up a single student by primary key.
     */
    public Optional<Student> findById(Long id) {
        String sql = "SELECT id, name, email, course FROM students WHERE id = ?";
        List<Student> matches = jdbcTemplate.query(sql, studentRowMapper, id);
        return matches.stream().findFirst();
    }

    /**
     * Looks up a student by email address (used to detect duplicate emails).
     */
    public Optional<Student> findByEmail(String email) {
        String sql = "SELECT id, name, email, course FROM students WHERE email = ?";
        List<Student> matches = jdbcTemplate.query(sql, studentRowMapper, email);
        return matches.stream().findFirst();
    }

    /**
     * Updates an existing student's fields and returns the number of affected rows.
     */
    public int update(Long id, Student student) {
        String sql = "UPDATE students SET name = ?, email = ?, course = ? WHERE id = ?";
        return jdbcTemplate.update(sql, student.getName(), student.getEmail(), student.getCourse(), id);
    }

    /**
     * Deletes a student row by ID and returns the number of affected rows.
     */
    public int deleteById(Long id) {
        String sql = "DELETE FROM students WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }
}
