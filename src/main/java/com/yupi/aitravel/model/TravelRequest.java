package com.yupi.aitravel.model;

import jakarta.validation.constraints.NotBlank;

public record TravelRequest(
        @NotBlank(message = "出发地不能为空") String departureCity,
        @NotBlank(message = "目的地不能为空") String destinationCity,
        String departureDate, String returnDate, Integer travelers, Integer budget,
        String preferences, String pace, String additionalRequirements) {
}
