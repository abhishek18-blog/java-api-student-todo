package com.example.studentapi.model;

/**
 * Represents a Student record stored in the MySQL "students" table
 * and serialized/deserialized as JSON in REST API requests and responses.
 */
public class Student {

    private Long id;
    private String name;
    private String email;
    private String course;

    // No-argument constructor required by Jackson to convert incoming JSON into a Student object
    public Student() {
    }

    // Convenience constructor used when mapping a MySQL result row to a Student object
    public Student(Long id, String name, String email, String course) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.course = course;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCourse() {
        return course;
    }

    public void setCourse(String course) {
        this.course = course;
    }
}
