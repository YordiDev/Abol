package com.abol.model;

public class Organization extends Account {

    private String organizationName;
    private String firstName;
    private String lastName;
    private String phone;
    private String website;

    public Organization(
            String email,
            String password,
            String organizationName,
            String firstName,
            String lastName,
            String phone,
            String website) {

        super(email, password);
        this.organizationName = organizationName;
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
        this.website = website;
    }

    public String getOrganizationName() { return organizationName; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getPhone() { return phone; }
    public String getWebsite() { return website; }

    @Override
    public String getRole() { return "ORGANIZATION"; }
}
