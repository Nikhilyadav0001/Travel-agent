package com.substring.agent.backend.tools;

import java.util.List;
import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class InventoryTools {

    private final Map<String, Integer> stock = Map.of(
            "Bluetooth Headphones", 5,
            "Wireless Mouse", 42,
            "USB-C Cable", 0,
            "Laptop Stand", 12,
            "External Hard Drive", 7,
            "Smartphone Case", 0,
            "Portable Charger", 15,
            "Gaming Keyboard", 3,
            "Webcam", 8,
            "Noise-Cancelling Earbuds", 0
    );

    @Tool(description = "Check the stock availability of a product by its name")
    public String checkStock(String productName) {
        Integer quantity = stock.get(productName);
        if (quantity == null) {
            return "Product not found";
        }
        return quantity > 0 ? "In Stock: " + quantity + " units available" : "Out of Stock";
    }

    @Tool(description = "Get the total count of products in stock")
    public Integer getTotalProductsInStock() {
        return stock.size();
    }

    @Tool(description = "Get a list of all products in stock")
    public List<String> getAllProductsInStock() {
        return stock.keySet().stream().filter(name -> stock.get(name) > 0).toList();
    }
}
