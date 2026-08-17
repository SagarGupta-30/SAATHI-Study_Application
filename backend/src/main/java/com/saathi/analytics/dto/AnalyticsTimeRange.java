package com.saathi.analytics.dto;

public enum AnalyticsTimeRange {
    TODAY,
    DAYS_7,
    DAYS_30,
    DAYS_90;

    public static AnalyticsTimeRange fromString(String str) {
        if (str == null || str.isBlank()) {
            return DAYS_7;
        }
        String normalized = str.trim().toUpperCase();
        return switch (normalized) {
            case "TODAY", "1D" -> TODAY;
            case "7D", "7DAYS", "DAYS_7", "WEEK" -> DAYS_7;
            case "30D", "30DAYS", "DAYS_30", "MONTH" -> DAYS_30;
            case "90D", "90DAYS", "DAYS_90", "QUARTER" -> DAYS_90;
            default -> DAYS_7;
        };
    }
}
