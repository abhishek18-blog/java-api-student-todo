package com.example.studentapi.service;

import com.example.studentapi.exception.DuplicateEmailException;
import com.example.studentapi.exception.StudentNotFoundException;
import com.example.studentapi.model.Student;
import com.example.studentapi.repository.StudentRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Contains business rules and validation for managing student records.
 */
@Service
public class StudentService {

    private final StudentRepository studentRepository;

    // Constructor injection ensures the service always receives a valid repository
    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public Student addStudent(Student student) {
        validateAndNormalize(student);

        if (studentRepository.findByEmail(student.getEmail()).isPresent()) {
            throw new DuplicateEmailException(
                    "Email already registered: " + student.getEmail()
            );
        }

        return studentRepository.save(student);
    }

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    public Student getStudentById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException(
                        "No student found with id: " + id
                ));
    }

    public Student updateStudent(Long id, Student updatedStudent) {
        validateAndNormalize(updatedStudent);

        // Confirm the target student exists before updating
        getStudentById(id);

        // Allow keeping the same email, but block using another student's email
        Optional<Student> ownerOfEmail = studentRepository.findByEmail(updatedStudent.getEmail());
        if (ownerOfEmail.isPresent() && !ownerOfEmail.get().getId().equals(id)) {
            throw new DuplicateEmailException(
                    "Email already registered to another student: " + updatedStudent.getEmail()
            );
        }

        studentRepository.update(id, updatedStudent);
        updatedStudent.setId(id);
        return updatedStudent;
    }

    public void deleteStudent(Long id) {
        int deletedRows = studentRepository.deleteById(id);
        if (deletedRows == 0) {
            throw new StudentNotFoundException("No student found with id: " + id);
        }
    }

    private void validateAndNormalize(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("Request body must not be empty.");
        }
        if (isBlank(student.getName())) {
            throw new IllegalArgumentException("Student name is required.");
        }
        if (isBlank(student.getEmail())) {
            throw new IllegalArgumentException("Student email is required.");
        }
        if (isBlank(student.getCourse())) {
            throw new IllegalArgumentException("Student course is required.");
        }
        student.setName(student.getName().trim());
        student.setEmail(student.getEmail().trim().toLowerCase());
        student.setCourse(student.getCourse().trim());
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
