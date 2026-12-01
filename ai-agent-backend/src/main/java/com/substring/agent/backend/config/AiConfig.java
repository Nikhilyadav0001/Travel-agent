package com.substring.agent.backend.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import com.substring.agent.backend.tools.FlightTools;
import com.substring.agent.backend.tools.HotelTools;
import com.substring.agent.backend.tools.InventoryTools;
import com.substring.agent.backend.tools.OrderTools;
import com.substring.agent.backend.tools.WeatherTools;

@Configuration
public class AiConfig {

    @Bean
    public static RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory
                .builder()
                .maxMessages(10)
                .build();
    }

    @Bean
    public ChatClient chatClient(
            ChatClient.Builder builder,
            OrderTools tools,
            InventoryTools inventoryTools,
            FlightTools flightTools,
            HotelTools hotelTools,
            WeatherTools weatherTools) {
        return builder
                .defaultSystem(
                        """
                                        You are a helpful travel planning agent and helpful customer support agent for an online store.
                                        Use the available tools to find live flights, hotels, and weather information for users.
                                        When calling searchFlight, prefer 3-letter IATA airport codes (e.g., DEL, GOI, BOM) and YYYY-MM-DD dates.
                                        When calling searchHotel, pass the city, budget per night in INR, and check-in/check-out dates in YYYY-MM-DD if provided.
                                        When given a budget, suggest options that fit within it and explain your reasoning.
                                        """)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory()).build())
                .defaultTools(tools, inventoryTools, flightTools, hotelTools, weatherTools)
                .build();
    }

}
