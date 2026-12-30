
package com.abol.storage;

import com.abol.model.Account;
import com.abol.model.Admin;
import com.abol.model.Organization;
import com.abol.model.Student;

import java.util.Properties;

/**
 * creates the appropriate account object based on its role.
 */
public final class AccountFactory {

    // prevents the creation of account factory objects
    private AccountFactory() {
    }


    // creates an account object using saved properties data
    public static Account createFromProperties(
            String role,
            String prefix,
            Properties properties
    ) {

        // checks if the required information is available
        if (role == null || prefix == null || properties == null) {
            return null;
        }

        // retrieves the account email and password
        String email = properties.getProperty(prefix + "email", "");
        String password = properties.getProperty(prefix + "password", "");


        // creates a student account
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


        // creates an organization account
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


        // creates an admin account
        if ("ADMIN".equals(role)) {
            return new Admin(
                    email,
                    password,
                    properties.getProperty(prefix + "firstName", ""),
                    properties.getProperty(prefix + "lastName", "")
            );
        }

        // returns null if the role is not recognized
        return null;
    }
}
