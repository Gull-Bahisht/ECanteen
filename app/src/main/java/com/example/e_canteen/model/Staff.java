
package com.example.e_canteen.model;

public class Staff extends User {

    private String employeeId;

    public Staff(String id, String fullName,
                 String email, String phoneNumber,
                 String employeeId) {

        super(id, fullName, email, phoneNumber);

        this.employeeId = employeeId;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    @Override
    public String getRole() {
        return "staff";
    }
}
