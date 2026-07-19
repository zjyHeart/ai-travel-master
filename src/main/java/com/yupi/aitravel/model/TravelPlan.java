package com.yupi.aitravel.model;

import java.util.List;
import java.util.Map;

public record TravelPlan(String title, String summary, List<DailyItinerary> days,
                         Map<String, Integer> budgetBreakdown, List<String> bookingChecklist,
                         List<String> safetyTips, List<String> assumptions) {
}
