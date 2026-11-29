package com.fashionhacker;

public record ClothingItem(
        String name,
        ClothingCategory category,
        int minTemperatureF,
        int maxTemperatureF,
        boolean rainSuitable) {

    public boolean isComfortableAt(double tempF) {
        return tempF >= minTemperatureF && tempF <= maxTemperatureF;
    }

    public boolean isComfortableAcross(double lowTempF, double highTempF) {
        return lowTempF >= minTemperatureF && highTempF <= maxTemperatureF;
    }
}
