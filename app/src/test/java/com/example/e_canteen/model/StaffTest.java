package com.example.e_canteen.model;

import org.junit.Test;

import static org.junit.Assert.*;

public class StaffTest {

    @Test
    public void constructor_validInputs_setsAllFieldsAndRole() {
        Staff staff = new Staff(
                "staff-1",
                "Ali Khan",
                "ali@ecanteen.com",
                "03001234567",
                "EMP-001"
        );

        assertEquals("staff-1", staff.getId());
        assertEquals("Ali Khan", staff.getFullName());
        assertEquals("ali@ecanteen.com", staff.getEmail());
        assertEquals("03001234567", staff.getPhoneNumber());
        assertEquals("EMP-001", staff.getEmployeeId());
        assertEquals("staff", staff.getRole());
    }

    @Test
    public void constructor_nullOrEmptyEmployeeId_isStoredAsGiven() {
        Staff staffNull = new Staff("s2", "Sara", "sara@ecanteen.com", "03009876543", null);
        assertNull(staffNull.getEmployeeId());
        assertEquals("staff", staffNull.getRole());

        Staff staffEmpty = new Staff("s3", "Zain", "zain@ecanteen.com", "03001112222", "");
        assertEquals("", staffEmpty.getEmployeeId());
    }
}