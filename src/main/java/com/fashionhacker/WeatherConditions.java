package com.fashionhacker;

public record WeatherConditions(
        double lowTemperatureF,
        double highTemperatureF,
        int precipitationProbabilityPercent,
        String summary) {

    public WeatherConditions(double tempF, int precipitationProbabilityPercent, String summary) {
        this(tempF, tempF, precipitationProbabilityPercent, summary);
    }

    public double temperatureF() {
        return (lowTemperatureF + highTemperatureF) / 2.0;
    }
}
