package com.example.e_canteen.model;

import org.junit.Test;

import static org.junit.Assert.*;

public class PickupSlotTest {

    // Constructor & getter tests

    @Test
    public void constructor_fiveArgs_defaultsToActiveAndSetsFields() {
        PickupSlot slot = new PickupSlot("slot-1", "10:00", "10:30", 5, 2);

        assertEquals("slot-1", slot.getSlotId());
        assertEquals("10:00", slot.getStartTime());
        assertEquals("10:30", slot.getEndTime());
        assertEquals(5, slot.getCapacity());
        assertEquals(2, slot.getBookedCount());
        assertTrue(slot.isActive());
    }

    @Test
    public void constructor_sixArgs_setsInactiveFlag() {
        PickupSlot slot = new PickupSlot("slot-2", "11:00", "11:30", 10, 0, false);

        assertEquals(10, slot.getCapacity());
        assertEquals(0, slot.getBookedCount());
        assertFalse(slot.isActive());
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_zeroCapacity_throwsException() {
        new PickupSlot("s1", "10:00", "10:30", 0, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_negativeCapacity_throwsException() {
        new PickupSlot("s1", "10:00", "10:30", -3, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_negativeBookedCount_throwsException() {
        new PickupSlot("s1", "10:00", "10:30", 5, -1);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructor_bookedCountExceedsCapacity_throwsException() {
        new PickupSlot("s1", "10:00", "10:30", 5, 6);
    }

    @Test
    public void constructor_bookedCountEqualsCapacity_isAllowed() {
        PickupSlot slot = new PickupSlot("s1", "10:00", "10:30", 5, 5);
        assertEquals(5, slot.getBookedCount());
        assertFalse(slot.checkAvailability());
    }

    // Availability & setActive tests

    @Test
    public void checkAvailability_activeAndNotFull_returnsTrue() {
        PickupSlot slot = new PickupSlot("s1", "10:00", "10:30", 5, 4, true);
        assertTrue(slot.checkAvailability());
    }

    @Test
    public void checkAvailability_inactiveAndNotFull_returnsFalse() {
        PickupSlot slot = new PickupSlot("s1", "10:00", "10:30", 5, 1, false);
        assertFalse(slot.checkAvailability());
    }

    @Test
    public void setActive_togglesAvailability() {
        PickupSlot slot = new PickupSlot("s1", "10:00", "10:30", 5, 1, true);
        assertTrue(slot.checkAvailability());

        slot.setActive(false);
        assertFalse(slot.isActive());
        assertFalse(slot.checkAvailability());

        slot.setActive(true);
        assertTrue(slot.isActive());
        assertTrue(slot.checkAvailability());
    }

    // reserveSlot tests

    @Test
    public void reserveSlot_whenAvailable_incrementsBookedCount() {
        PickupSlot slot = new PickupSlot("s1", "10:00", "10:30", 2, 1, true);

        slot.reserveSlot();

        assertEquals(2, slot.getBookedCount());
        assertFalse(slot.checkAvailability());
    }

    @Test(expected = IllegalStateException.class)
    public void reserveSlot_whenFull_throwsException() {
        PickupSlot slot = new PickupSlot("s1", "10:00", "10:30", 2, 2, true);
        slot.reserveSlot();
    }

    @Test(expected = IllegalStateException.class)
    public void reserveSlot_whenInactive_throwsException() {
        PickupSlot slot = new PickupSlot("s1", "10:00", "10:30", 5, 0, false);
        slot.reserveSlot();
    }

    // releaseSlot tests

    @Test
    public void releaseSlot_whenBookedCountPositive_decrementsBookedCount() {
        PickupSlot slot = new PickupSlot("s1", "10:00", "10:30", 5, 2, true);

        slot.releaseSlot();

        assertEquals(1, slot.getBookedCount());
    }

    @Test
    public void releaseSlot_whenBookedCountZero_remainsZero() {
        PickupSlot slot = new PickupSlot("s1", "10:00", "10:30", 5, 0, true);

        slot.releaseSlot();

        assertEquals(0, slot.getBookedCount());
    }
}