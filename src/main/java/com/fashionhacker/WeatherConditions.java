package com.fashionhacker;

public record WeatherConditions(
        double temperatureF,
        int precipitationProbabilityPercent,
        String summary) {
}
