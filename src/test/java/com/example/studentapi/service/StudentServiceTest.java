package com.example.studentapi.service;

import com.example.studentapi.exception.DuplicateEmailException;
import com.example.studentapi.exception.StudentNotFoundException;
import com.example.studentapi.model.Student;
import com.example.studentapi.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private StudentService studentService;

    @Test
    void addStudent_normalizesFieldsAndSaves() {
        Student input = new Student(null, "  Alice Smith  ", "  ALICE@Example.COM ", "  Computer Science ");
        when(studentRepository.findByEmail("alice@example.com")).thenReturn(Optional.empty());
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> {
            Student saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        Student result = studentService.addStudent(input);

        assertEquals(1L, result.getId());
        assertEquals("Alice Smith", result.getName());
        assertEquals("alice@example.com", result.getEmail());
        assertEquals("Computer Science", result.getCourse());
        verify(studentRepository).save(input);
    }

    @Test
    void addStudent_duplicateEmailThrowsConflictException() {
        Student input = new Student(null, "Alice", "alice@example.com", "CS");
        when(studentRepository.findByEmail("alice@example.com"))
                .thenReturn(Optional.of(new Student(1L, "Alice", "alice@example.com", "CS")));

        assertThrows(DuplicateEmailException.class, () -> studentService.addStudent(input));
        verify(studentRepository, never()).save(any());
    }

    @Test
    void addStudent_missingFieldsThrowIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> studentService.addStudent(null));
        assertThrows(IllegalArgumentException.class,
                () -> studentService.addStudent(new Student(null, "   ", "a@b.com", "CS")));
        assertThrows(IllegalArgumentException.class,
                () -> studentService.addStudent(new Student(null, "Alice", "", "CS")));
        assertThrows(IllegalArgumentException.class,
                () -> studentService.addStudent(new Student(null, "Alice", "a@b.com", null)));
    }

    @Test
    void getAllStudents_returnsRepositoryResults() {
        List<Student> students = List.of(
                new Student(1L, "Alice", "alice@example.com", "CS"),
                new Student(2L, "Bob", "bob@example.com", "Math")
        );
        when(studentRepository.findAll()).thenReturn(students);

        List<Student> result = studentService.getAllStudents();

        assertEquals(2, result.size());
        assertEquals("Bob", result.get(1).getName());
    }

    @Test
    void getStudentById_returnsStudentWhenPresent() {
        Student alice = new Student(1L, "Alice", "alice@example.com", "CS");
        when(studentRepository.findById(1L)).thenReturn(Optional.of(alice));

        Student result = studentService.getStudentById(1L);

        assertEquals("Alice", result.getName());
    }

    @Test
    void getStudentById_throwsWhenNotFound() {
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(StudentNotFoundException.class, () -> studentService.getStudentById(99L));
    }

    @Test
    void updateStudent_allowsSameEmailForSameStudent() {
        Student existing = new Student(1L, "Alice", "alice@example.com", "CS");
        Student update = new Student(null, " Alice Updated ", "ALICE@example.com", " Data Science ");
        when(studentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(studentRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(existing));
        when(studentRepository.update(1L, update)).thenReturn(1);

        Student result = studentService.updateStudent(1L, update);

        assertEquals(1L, result.getId());
        assertEquals("Alice Updated", result.getName());
        assertEquals("alice@example.com", result.getEmail());
        assertEquals("Data Science", result.getCourse());
    }

    @Test
    void updateStudent_throwsWhenEmailBelongsToAnotherStudent() {
        Student existing = new Student(1L, "Alice", "alice@example.com", "CS");
        Student other = new Student(2L, "Bob", "bob@example.com", "Math");
        Student update = new Student(null, "Alice", "bob@example.com", "CS");
        when(studentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(studentRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(other));

        assertThrows(DuplicateEmailException.class, () -> studentService.updateStudent(1L, update));
        verify(studentRepository, never()).update(any(), any());
    }

    @Test
    void deleteStudent_deletesExistingOrThrowsWhenMissing() {
        when(studentRepository.deleteById(1L)).thenReturn(1);
        when(studentRepository.deleteById(99L)).thenReturn(0);

        studentService.deleteStudent(1L);
        verify(studentRepository).deleteById(1L);

        assertThrows(StudentNotFoundException.class, () -> studentService.deleteStudent(99L));
    }
}
