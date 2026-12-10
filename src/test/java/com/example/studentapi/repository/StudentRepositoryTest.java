package com.example.studentapi.repository;

import com.example.studentapi.model.Student;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.KeyHolder;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentRepositoryTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private StudentRepository studentRepository;

    @Test
    void save_populatesGeneratedId() {
        Student student = new Student(null, "Alice", "alice@example.com", "CS");
        when(jdbcTemplate.update(any(PreparedStatementCreator.class), any(KeyHolder.class)))
                .thenAnswer(invocation -> {
                    KeyHolder keyHolder = invocation.getArgument(1);
                    keyHolder.getKeyList().add(Map.of("GENERATED_KEY", 42L));
                    return 1;
                });

        Student saved = studentRepository.save(student);

        assertEquals(42L, saved.getId());
    }

    @Test
    @SuppressWarnings("unchecked")
    void findAll_returnsMappedStudents() {
        List<Student> expected = List.of(new Student(1L, "Alice", "alice@example.com", "CS"));
        when(jdbcTemplate.query(
                eq("SELECT id, name, email, course FROM students ORDER BY id ASC"),
                any(RowMapper.class)))
                .thenReturn(expected);

        List<Student> actual = studentRepository.findAll();

        assertEquals(1, actual.size());
        assertEquals("Alice", actual.get(0).getName());
    }

    @Test
    @SuppressWarnings("unchecked")
    void findById_returnsOptionalStudent() {
        Student expected = new Student(1L, "Alice", "alice@example.com", "CS");
        when(jdbcTemplate.query(
                eq("SELECT id, name, email, course FROM students WHERE id = ?"),
                any(RowMapper.class),
                eq(1L)))
                .thenReturn(List.of(expected));

        Optional<Student> actual = studentRepository.findById(1L);

        assertTrue(actual.isPresent());
        assertEquals("alice@example.com", actual.get().getEmail());
    }

    @Test
    @SuppressWarnings("unchecked")
    void findByEmail_returnsEmptyWhenNoMatch() {
        when(jdbcTemplate.query(
                eq("SELECT id, name, email, course FROM students WHERE email = ?"),
                any(RowMapper.class),
                eq("missing@example.com")))
                .thenReturn(List.of());

        Optional<Student> actual = studentRepository.findByEmail("missing@example.com");

        assertTrue(actual.isEmpty());
    }

    @Test
    void update_returnsAffectedRowCount() {
        Student student = new Student(1L, "Alice", "alice@example.com", "Math");
        when(jdbcTemplate.update(
                "UPDATE students SET name = ?, email = ?, course = ? WHERE id = ?",
                "Alice", "alice@example.com", "Math", 1L))
                .thenReturn(1);

        int rows = studentRepository.update(1L, student);

        assertEquals(1, rows);
    }

    @Test
    void deleteById_returnsAffectedRowCount() {
        when(jdbcTemplate.update("DELETE FROM students WHERE id = ?", 1L)).thenReturn(1);

        int rows = studentRepository.deleteById(1L);

        assertEquals(1, rows);
    }
}
