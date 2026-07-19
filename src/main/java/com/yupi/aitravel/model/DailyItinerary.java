package com.yupi.aitravel.model;

import java.util.List;

public record DailyItinerary(Integer day, String date, String theme, List<String> morning,
                             List<String> afternoon, List<String> evening, Integer estimatedCost,
                             String transportTip, String backupPlan) {
}
