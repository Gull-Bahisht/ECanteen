
package com.example.e_canteen.repository;

import com.example.e_canteen.SupabaseClient;
import com.example.e_canteen.model.PickupSlot;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class SupabasePickupSlotRepository
        implements PickupSlotRepository {

    private final String accessToken;

    public SupabasePickupSlotRepository(String accessToken) {
        this.accessToken = accessToken;
    }

    private String buildDateEndpoint(String date) throws Exception {

        String startOfDay = date + "T00:00:00+05:00";

        String nextDate = java.time.LocalDate.parse(date)
                .plusDays(1)
                .toString();

        String startOfNextDay = nextDate + "T00:00:00+05:00";

        String encodedStart = URLEncoder.encode(
                startOfDay, StandardCharsets.UTF_8.name()
        );

        String encodedEnd = URLEncoder.encode(
                startOfNextDay, StandardCharsets.UTF_8.name()
        );

        return "/rest/v1/pickup_slots"
                + "?select=slot_id,start_time,end_time,"
                + "capacity,booked_count,is_active"
                + "&start_time=gte." + encodedStart
                + "&start_time=lt." + encodedEnd
                + "&order=start_time.asc";
    }

    private List<PickupSlot> fetchSlots(String endpoint)
            throws Exception {

        JSONArray response = SupabaseClient.getArray(
                endpoint,
                accessToken
        );

        List<PickupSlot> slots = new ArrayList<>();

        for (int i = 0; i < response.length(); i++) {

            JSONObject object = response.getJSONObject(i);

            PickupSlot slot = new PickupSlot(
                    object.getString("slot_id"),
                    object.getString("start_time"),
                    object.getString("end_time"),
                    object.getInt("capacity"),
                    object.getInt("booked_count"),
                    object.getBoolean("is_active")
            );

            slots.add(slot);
        }

        return slots;
    }

    @Override
    public List<PickupSlot> getAvailableSlots(String date)
            throws Exception {

        List<PickupSlot> allSlots = fetchSlots(
                buildDateEndpoint(date)
        );

        List<PickupSlot> availableSlots = new ArrayList<>();

        for (PickupSlot slot : allSlots) {

            if (slot.checkAvailability()) {
                availableSlots.add(slot);
            }
        }

        return availableSlots;
    }

    @Override
    public List<PickupSlot> getAllSlots(String date)
            throws Exception {

        return fetchSlots(buildDateEndpoint(date));
    }

    @Override
    public void updateSlotAvailability(
            String slotId, boolean isActive) throws Exception {

        JSONObject body = new JSONObject();
        body.put("is_active", isActive);

        String endpoint = "/rest/v1/pickup_slots"
                + "?slot_id=eq." + slotId;

        SupabaseClient.requestArray(
                endpoint,
                "PATCH",
                body,
                accessToken,
                "return=minimal"
        );
    }
}
