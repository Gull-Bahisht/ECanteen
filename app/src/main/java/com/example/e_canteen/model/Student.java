
package com.example.e_canteen.model;

public class Student extends User {

    private String studentId;
    private String department;

    public Student(String id, String fullName,
                   String email, String phoneNumber,
                   String studentId, String department) {

        super(id, fullName, email, phoneNumber);

        this.studentId = studentId;
        this.department = department;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getDepartment() {
        return department;
    }

    @Override
    public String getRole() {
        return "student";
    }
}
