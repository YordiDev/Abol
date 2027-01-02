package com.abol.model;

public class Admin extends Account {

    private String firstName;
    private String lastName;

    public Admin(String email, String password,
                 String firstName, String lastName) {

        super(email, password);

        this.firstName = firstName;
        this.lastName = lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }
}
