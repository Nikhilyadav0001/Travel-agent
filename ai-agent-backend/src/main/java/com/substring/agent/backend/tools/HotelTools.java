package com.substring.agent.backend.tools;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class HotelTools {

    private final RestClient restClient;
    private final String apiKey;

    public HotelTools(
            RestClient.Builder builder,
            @Value("${external.hotel.base-url}") String baseUrl,
            @Value("${external.hotel.api-key}") String apiKey) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.apiKey = apiKey;
    }

    @Tool(name = "searchHotel", description = "Search live hotels by city, max price per night in INR, and optional check-in/check-out dates (YYYY-MM-DD).")
    public String searchHotel(
            @ToolParam(description = "City name, e.g. Goa, Mumbai, Delhi") String city,
            @ToolParam(description = "Maximum budget per night in INR (0 for no limit)") int maxPrice,
            @ToolParam(required = false, description = "Check-in date in YYYY-MM-DD format") String checkinDate,
            @ToolParam(required = false, description = "Check-out date in YYYY-MM-DD format") String checkoutDate) {

        String checkin = (checkinDate == null || checkinDate.isBlank())
                ? LocalDate.now().plusDays(1).toString()
                : checkinDate.trim();
        String checkout = (checkoutDate == null || checkoutDate.isBlank())
                ? LocalDate.parse(checkin).plusDays(1).toString()
                : checkoutDate.trim();

        try {
            List<?> mappings = restClient.get()
                    .uri(uri -> uri.path("/mapping")
                            .queryParam("api_key", apiKey)
                            .queryParam("name", city)
                            .build())
                    .retrieve()
                    .body(List.class);

            if (mappings == null || mappings.isEmpty() || !(mappings.get(0) instanceof Map<?, ?> first) || first.get("document_id") == null) {
                return "City not found: " + city;
            }
            String cityId = String.valueOf(first.get("document_id"));

            List<?> hotels = restClient.get()
                    .uri(uri -> uri.path("/city")
                            .queryParam("cityid", cityId)
                            .queryParam("pagination", "0")
                            .queryParam("cur", "INR")
                            .queryParam("rooms", "1")
                            .queryParam("adults", "1")
                            .queryParam("checkin", checkin)
                            .queryParam("checkout", checkout)
                            .queryParam("api_key", apiKey)
                            .build())
                    .retrieve()
                    .body(List.class);

            if (hotels == null || hotels.isEmpty()) {
                return "No hotels found in " + city + ".";
            }

            List<String> results = new ArrayList<>();
            for (int i = 0; i < hotels.size() && results.size() < 5; i++) {
                if (!(hotels.get(i) instanceof Map<?, ?> hotel) || hotel.get("name") == null) continue;

                String priceRaw = hotel.get("price1") != null ? String.valueOf(hotel.get("price1")) : "N/A";
                String numeric = priceRaw.replaceAll("[^0-9.]", "");
                if (maxPrice > 0 && !numeric.isEmpty() && Double.parseDouble(numeric) > maxPrice) {
                    continue;
                }

                String vendor = hotel.get("vendor1") != null ? String.valueOf(hotel.get("vendor1")) : "N/A";
                String rating = (hotel.get("reviews") instanceof Map<?, ?> r && r.get("rating") != null)
                        ? String.valueOf(r.get("rating")) : "N/A";

                results.add(String.format("Hotel: %s | Price: %s | Vendor: %s | Rating: %s",
                        hotel.get("name"), priceRaw, vendor, rating));
            }

            return results.isEmpty() ? "No hotels found matching criteria in " + city + "." : String.join("\n", results);
        } catch (Exception e) {
            return "Unable to fetch hotels for " + city + ": " + e.getMessage();
        }
    }
}
