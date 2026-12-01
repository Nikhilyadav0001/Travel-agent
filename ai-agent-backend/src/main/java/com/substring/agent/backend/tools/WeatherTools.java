package com.substring.agent.backend.tools;

import java.util.List;
import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class WeatherTools {

    private final RestClient restClient;
    private final String apiKey;

    public WeatherTools(
            RestClient.Builder builder,
            @Value("${external.weather.base-url}") String baseUrl,
            @Value("${external.weather.api-key}") String apiKey) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.apiKey = apiKey;
    }

    @Tool(name = "getForecast", description = "Get the weather forecast for a city and optional date (YYYY-MM-DD).")
    public String getForecast(
            @ToolParam(description = "City name, e.g. Goa, Delhi") String city,
            @ToolParam(required = false, description = "Target date in YYYY-MM-DD format") String date) {
        try {
            if (date != null && !date.isBlank()) {
                Map<?, ?> forecast = fetch("/forecast", city);
                if (forecast != null && forecast.get("list") instanceof List<?> entries) {
                    for (Object item : entries) {
                        if (item instanceof Map<?, ?> entry && String.valueOf(entry.get("dt_txt")).startsWith(date)) {
                            return formatWeather(city, date, entry);
                        }
                    }
                }
            }

            Map<?, ?> current = fetch("/weather", city);
            return current != null ? formatWeather(city, "current live weather", current) : "No weather data for " + city;
        } catch (Exception e) {
            return "Unable to fetch weather for " + city + ": " + e.getMessage();
        }
    }

    private Map<?, ?> fetch(String path, String city) {
        return restClient.get()
                .uri(uri -> uri.path(path)
                        .queryParam("q", city)
                        .queryParam("units", "metric")
                        .queryParam("appid", apiKey)
                        .build())
                .retrieve()
                .body(Map.class);
    }

    private String formatWeather(String city, String label, Map<?, ?> data) {
        Map<?, ?> main = data.get("main") instanceof Map<?, ?> m ? m : Map.of();
        List<?> weatherList = data.get("weather") instanceof List<?> w ? w : List.of();
        String condition = (!weatherList.isEmpty() && weatherList.get(0) instanceof Map<?, ?> w)
                ? String.valueOf(w.get("description")) : "Unknown";

        return String.format("%s (%s): %s°C, %s, humidity %s%%",
                city, label, main.get("temp"), condition, main.get("humidity"));
    }
}
