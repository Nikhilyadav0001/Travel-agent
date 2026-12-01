package com.substring.agent.backend.tools;

import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class OrderTools {

    private final Map<String, String> orders = Map.of(
            "1042", "Shipped - arriving tomorrow",
            "1043", "Processing - not yet shipped",
            "1044", "Cancelled - out of stock",
            "1045", "Shipped - arriving next week"
    );

    @Tool(description = "Get the status of a customer order by its order ID")
    public String getOrderStatus(String orderId) {
        return orders.getOrDefault(orderId, "Order not found");
    }

    @Tool(description = "Cancel a customer order by its order ID")
    public String cancelOrder(String orderId) {
        return orders.containsKey(orderId) ? "Order " + orderId + " has been cancelled." : "Order not found";
    }

    @Tool(description = "Get the total count of customer orders")
    public Integer getOrderCount() {
        return orders.size();
    }
}
