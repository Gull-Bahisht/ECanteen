
package com.example.e_canteen.model;

public class PickupSlot {

    private String slotId;
    private String startTime;
    private String endTime;
    private int capacity;
    private int bookedCount;
    private boolean isActive;

    public PickupSlot(String slotId, String startTime,
                      String endTime, int capacity,
                      int bookedCount) {

        this(slotId, startTime, endTime,
                capacity, bookedCount, true);
    }

    public PickupSlot(String slotId, String startTime,
                      String endTime, int capacity,
                      int bookedCount, boolean isActive) {

        if (capacity <= 0 || bookedCount < 0
                || bookedCount > capacity) {
            throw new IllegalArgumentException(
                    "Invalid pickup slot capacity");
        }

        this.slotId = slotId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.capacity = capacity;
        this.bookedCount = bookedCount;
        this.isActive = isActive;
    }

    public String getSlotId() {
        return slotId;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getBookedCount() {
        return bookedCount;
    }

    public boolean isActive() {
        return isActive;
    }

    public boolean checkAvailability() {
        return isActive && bookedCount < capacity;
    }

    public void reserveSlot() {
        if (!checkAvailability()) {
            throw new IllegalStateException(
                    "Pickup slot is unavailable");
        }

        bookedCount++;
    }

    public void releaseSlot() {
        if (bookedCount > 0) {
            bookedCount--;
        }
    }

    public void setActive(boolean active) {
        this.isActive = active;
    }
}
