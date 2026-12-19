
package com.example.e_canteen.repository;

import com.example.e_canteen.model.PickupSlot;

import java.util.List;

public interface PickupSlotRepository {

    List<PickupSlot> getAvailableSlots(String date)
            throws Exception;

    List<PickupSlot> getAllSlots(String date)
            throws Exception;

    void updateSlotAvailability(String slotId, boolean isActive)
            throws Exception;
}
