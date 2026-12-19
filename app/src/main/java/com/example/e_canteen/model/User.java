
package com.example.e_canteen.model;

public abstract class User {

    private String id;
    private String fullName;
    private String email;
    private String phoneNumber;

    public User(String id, String fullName,
                String email, String phoneNumber) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
    }

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public abstract String getRole();
}
