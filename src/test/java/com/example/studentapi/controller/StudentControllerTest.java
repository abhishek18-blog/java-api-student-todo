package com.example.studentapi.controller;

import com.example.studentapi.exception.DuplicateEmailException;
import com.example.studentapi.exception.GlobalExceptionHandler;
import com.example.studentapi.exception.StudentNotFoundException;
import com.example.studentapi.model.Student;
import com.example.studentapi.service.StudentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudentController.class)
@Import(GlobalExceptionHandler.class)
class StudentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private StudentService studentService;

    @Test
    void createStudent_returns201AndLocationHeader() throws Exception {
        Student request = new Student(null, "Alice", "alice@example.com", "Computer Science");
        Student created = new Student(1L, "Alice", "alice@example.com", "Computer Science");
        when(studentService.addStudent(any(Student.class))).thenReturn(created);

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/students/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.course").value("Computer Science"));
    }

    @Test
    void createStudent_withEmptyBodyReturns400() throws Exception {
        when(studentService.addStudent(null))
                .thenThrow(new IllegalArgumentException("Request body must not be empty."));

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Request body must not be empty."));
    }

    @Test
    void createStudent_withMalformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid or malformed JSON request body."));
    }

    @Test
    void createStudent_withDuplicateEmailReturns409() throws Exception {
        Student request = new Student(null, "Alice", "alice@example.com", "CS");
        when(studentService.addStudent(any(Student.class)))
                .thenThrow(new DuplicateEmailException("Email already registered: alice@example.com"));

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Email already registered: alice@example.com"));
    }

    @Test
    void createStudent_withDatabaseDuplicateKeyReturns409() throws Exception {
        Student request = new Student(null, "Alice", "alice@example.com", "CS");
        when(studentService.addStudent(any(Student.class)))
                .thenThrow(new DuplicateKeyException("Duplicate entry"));

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("A student with this email already exists."));
    }

    @Test
    void getAllStudents_returns200WithList() throws Exception {
        when(studentService.getAllStudents()).thenReturn(List.of(
                new Student(1L, "Alice", "alice@example.com", "CS"),
                new Student(2L, "Bob", "bob@example.com", "Math")
        ));

        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Alice"))
                .andExpect(jsonPath("$[1].name").value("Bob"));
    }

    @Test
    void getStudentById_returns200WhenFound() throws Exception {
        when(studentService.getStudentById(1L))
                .thenReturn(new Student(1L, "Alice", "alice@example.com", "CS"));

        mockMvc.perform(get("/api/students/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    void getStudentById_returns404WhenNotFound() throws Exception {
        when(studentService.getStudentById(99L))
                .thenThrow(new StudentNotFoundException("No student found with id: 99"));

        mockMvc.perform(get("/api/students/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("No student found with id: 99"));
    }

    @Test
    void getStudentById_returns400ForNonNumericId() throws Exception {
        mockMvc.perform(get("/api/students/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'id': abc"));
    }

    @Test
    void updateStudent_returns200WithUpdatedStudent() throws Exception {
        Student request = new Student(null, "Alice Updated", "alice@example.com", "Physics");
        Student updated = new Student(1L, "Alice Updated", "alice@example.com", "Physics");
        when(studentService.updateStudent(eq(1L), any(Student.class))).thenReturn(updated);

        mockMvc.perform(put("/api/students/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.course").value("Physics"));
    }

    @Test
    void deleteStudent_returns204WhenDeleted() throws Exception {
        doNothing().when(studentService).deleteStudent(1L);

        mockMvc.perform(delete("/api/students/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteStudent_returns404WhenMissing() throws Exception {
        doThrow(new StudentNotFoundException("No student found with id: 99"))
                .when(studentService).deleteStudent(99L);

        mockMvc.perform(delete("/api/students/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
