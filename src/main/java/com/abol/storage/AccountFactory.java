package com.abol.storage;

import com.abol.model.Account;
import com.abol.model.Admin;
import com.abol.model.Organization;
import com.abol.model.Student;

import java.util.Properties;

public final class AccountFactory {

    private AccountFactory() {
    }

    public static Account createFromProperties(
            String role,
            String prefix,
            Properties properties
    ) {

        if (role == null || prefix == null || properties == null) {
            return null;
        }

        String email = properties.getProperty(prefix + "email", "");
        String password = properties.getProperty(prefix + "password", "");

        if ("STUDENT".equals(role)) {
            return new Student(
                    email,
                    password,
                    properties.getProperty(prefix + "firstName", ""),
                    properties.getProperty(prefix + "lastName", ""),
                    properties.getProperty(prefix + "university", ""),
                    properties.getProperty(prefix + "fieldOfStudy", "")
            );
        }

        if ("ORGANIZATION".equals(role)) {
            return new Organization(
                    email,
                    password,
                    properties.getProperty(prefix + "organizationName", ""),
                    properties.getProperty(prefix + "firstName", ""),
                    properties.getProperty(prefix + "lastName", ""),
                    properties.getProperty(prefix + "phone", ""),
                    properties.getProperty(prefix + "website", "")
            );
        }

        if ("ADMIN".equals(role)) {
            return new Admin(
                    email,
                    password,
                    properties.getProperty(prefix + "firstName", ""),
                    properties.getProperty(prefix + "lastName", "")
            );
        }

        return null;
    }
}
