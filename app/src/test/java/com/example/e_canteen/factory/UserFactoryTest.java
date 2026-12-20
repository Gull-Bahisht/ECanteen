
package com.example.e_canteen.factory;

import com.example.e_canteen.model.User;
import com.example.e_canteen.model.Student;
import com.example.e_canteen.model.Staff;

import org.junit.Test;

import static org.junit.Assert.*;

public class UserFactoryTest {

    @Test
    public void createUser_shouldCreateStudent() {

        User user = UserFactory.createUser(
                "student",
                "1",
                "Sara",
                "sara@gmail.com",
                "03001234567",
                "ST101",
                "Software Engineering",
                null
        );

        assertNotNull(user);
        assertTrue(user instanceof Student);
    }

    @Test
    public void createUser_shouldCreateStaff() {

        User user = UserFactory.createUser(
                "staff",
                "2",
                "Ali",
                "ali@gmail.com",
                "03001234567",
                null,
                null,
                "EMP101"
        );

        assertNotNull(user);
        assertTrue(user instanceof Staff);
    }

    @Test
    public void createUser_shouldAcceptUppercaseRole() {

        User user = UserFactory.createUser(
                "STUDENT",
                "3",
                "Sara",
                "sara@gmail.com",
                "03001234567",
                "ST102",
                "Software Engineering",
                null
        );

        assertTrue(user instanceof Student);
    }

    @Test(expected = IllegalArgumentException.class)
    public void createUser_shouldRejectNullRole() {

        UserFactory.createUser(
                null, "1", "Sara", "sara@gmail.com",
                "03001234567", "ST101",
                "Software Engineering", null
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void createUser_shouldRejectInvalidRole() {

        UserFactory.createUser(
                "manager", "1", "Sara", "sara@gmail.com",
                "03001234567", null, null, null
        );
    }
}
