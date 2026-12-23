package com.civicai.service;

import org.springframework.stereotype.Component;
import java.util.Locale;

/**
 * Demo-only classifier. It uses complaint text to suggest a category.
 * It does NOT inspect image pixels and must not be presented as a trained
 * computer-vision model. Replace this class with a pretrained vision API/model
 * integration for genuine photo-based AI classification.
 */
@Component
public class IssueClassifier {
    public String classify(String title, String description, String selectedCategory) {
        String text = ((title == null ? "" : title) + " " +
                (description == null ? "" : description)).toLowerCase(Locale.ROOT);

        if (text.contains("garbage") || text.contains("waste") || text.contains("trash"))
            return "GARBAGE";
        if (text.contains("water") || text.contains("leak") || text.contains("pipe"))
            return "WATER_LEAKAGE";
        if (text.contains("drain") || text.contains("sewer") || text.contains("sewage"))
            return "DRAINAGE";
        if (text.contains("streetlight") || text.contains("street light") || text.contains("lamp"))
            return "STREETLIGHT";
        if (text.contains("pothole") || text.contains("road") || text.contains("street"))
            return "DAMAGED_ROAD";

        return (selectedCategory == null || selectedCategory.isBlank())
                ? "OTHER" : selectedCategory;
    }

    public String departmentFor(String category) {
        return switch (category) {
            case "GARBAGE" -> "Sanitation Department";
            case "WATER_LEAKAGE" -> "Water Supply Department";
            case "DRAINAGE" -> "Drainage Department";
            case "STREETLIGHT" -> "Electrical Department";
            case "DAMAGED_ROAD" -> "Road Maintenance Department";
            default -> "General Civic Department";
        };
    }
}
