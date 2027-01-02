package com.abol.model;

public class Student extends Account {

    private String firstName;
    private String lastName;
    private String university;
    private String fieldOfStudy;

    public Student(String email, String password,
                   String firstName, String lastName,
                   String university, String fieldOfStudy) {

        super(email, password);

        this.firstName = firstName;
        this.lastName = lastName;
        this.university = university;
        this.fieldOfStudy = fieldOfStudy;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getUniversity() {
        return university;
    }

    public String getFieldOfStudy() {
        return fieldOfStudy;
    }

    @Override
    public String getRole() {
        return "STUDENT";
    }
}
