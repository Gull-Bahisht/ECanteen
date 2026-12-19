
package com.example.e_canteen.factory;

import com.example.e_canteen.model.User;
import com.example.e_canteen.model.Student;
import com.example.e_canteen.model.Staff;

public class UserFactory {

    public static User createUser(
            String role,
            String id,
            String fullName,
            String email,
            String phoneNumber,
            String studentId,
            String department,
            String employeeId) {

        if (role == null) {
            throw new IllegalArgumentException(
                    "User role cannot be null");
        }

        if (role.equalsIgnoreCase("student")) {

            return new Student(
                    id,
                    fullName,
                    email,
                    phoneNumber,
                    studentId,
                    department
            );

        } else if (role.equalsIgnoreCase("staff")) {

            return new Staff(
                    id,
                    fullName,
                    email,
                    phoneNumber,
                    employeeId
            );
        }

        throw new IllegalArgumentException(
                "Invalid user role: " + role);
    }
}
