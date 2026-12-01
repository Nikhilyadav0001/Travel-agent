package com.substring.agent.backend.tools;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class FlightTools {

    private final RestClient restClient;
    private final String apiKey;

    public FlightTools(
            RestClient.Builder builder,
            @Value("${external.flight.base-url}") String baseUrl,
            @Value("${external.flight.api-key}") String apiKey) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.apiKey = apiKey;
    }

    @Tool(name = "searchFlight", description = "Search live one-way flights using 3-letter IATA airport codes and YYYY-MM-DD date.")
    public String searchFlight(
            @ToolParam(description = "3-letter origin IATA code, e.g. DEL") String source,
            @ToolParam(description = "3-letter destination IATA code, e.g. GOI") String destination,
            @ToolParam(description = "Departure date in YYYY-MM-DD format") String date) {

        String origin = source.trim().toUpperCase();
        String dest = destination.trim().toUpperCase();
        String travelDate = (date == null || date.isBlank()) ? LocalDate.now().plusDays(1).toString() : date.trim();

        try {
            Map<?, ?> response = restClient.get()
                    .uri("/onewaytrip/{apiKey}/{origin}/{dest}/{date}/1/0/0/Economy/INR",
                            apiKey, origin, dest, travelDate)
                    .retrieve()
                    .body(Map.class);

            if (response == null || !(response.get("itineraries") instanceof List<?> itineraries) || itineraries.isEmpty()) {
                return "No flights found from " + origin + " to " + dest + " on " + travelDate + ".";
            }

            Map<String, String> carriers = new HashMap<>();
            if (response.get("carriers") instanceof List<?> carrierList) {
                for (Object cObj : carrierList) {
                    if (cObj instanceof Map<?, ?> c) {
                        carriers.put(String.valueOf(c.get("id")), String.valueOf(c.get("name")));
                    }
                }
            }

            Map<String, Map<?, ?>> legs = new HashMap<>();
            if (response.get("legs") instanceof List<?> legList) {
                for (Object lObj : legList) {
                    if (lObj instanceof Map<?, ?> leg) {
                        legs.put(String.valueOf(leg.get("id")), leg);
                    }
                }
            }

            List<String> results = new ArrayList<>();
            for (int i = 0; i < itineraries.size() && results.size() < 5; i++) {
                if (!(itineraries.get(i) instanceof Map<?, ?> it)) continue;

                String airline = "Unknown";
                String dep = "N/A", arr = "N/A", stops = "N/A";
                if (it.get("leg_ids") instanceof List<?> legIds && !legIds.isEmpty()) {
                    Map<?, ?> leg = legs.get(String.valueOf(legIds.get(0)));
                    if (leg != null) {
                        dep = String.valueOf(leg.get("departure"));
                        arr = String.valueOf(leg.get("arrival"));
                        stops = String.valueOf(leg.get("stop_count"));
                        if (leg.get("marketing_carrier_ids") instanceof List<?> cIds && !cIds.isEmpty()) {
                            airline = carriers.getOrDefault(String.valueOf(cIds.get(0)), "Carrier " + cIds.get(0));
                        }
                    }
                }

                Object price = null;
                if (it.get("pricing_options") instanceof List<?> opts && !opts.isEmpty()
                        && opts.get(0) instanceof Map<?, ?> opt
                        && opt.get("price") instanceof Map<?, ?> p) {
                    price = p.get("amount");
                }

                results.add(String.format("%s | %s -> %s | Dep: %s | Arr: %s | Stops: %s | Price: ₹%s",
                        airline, origin, dest, dep, arr, stops, price != null ? price : "N/A"));
            }

            return results.isEmpty() ? "No flights found." : String.join("\n", results);
        } catch (Exception e) {
            return "Unable to fetch flights: " + e.getMessage();
        }
    }
}
