package com.fashionhacker;

import java.util.ArrayList;
import java.util.List;

public class OutfitRecommender {
    private static final int OUTERWEAR_TEMP_F = 60;
    private static final int RAIN_THRESHOLD = 30;
    private static final int HEAVY_RAIN_THRESHOLD = 60;

    public List<ClothingItem> recommend(List<ClothingItem> closet, WeatherConditions weather) {
        if (closet.isEmpty()) {
            throw new IllegalStateException("Your closet is empty. Add clothing before requesting an outfit.");
        }

        int precip = Math.max(0, weather.precipitationProbabilityPercent());

        List<ClothingItem> outfit = new ArrayList<>();
        outfit.add(findBestItem(closet, ClothingCategory.TOP, weather.temperatureF(), precip));
        outfit.add(findBestItem(closet, ClothingCategory.BOTTOM, weather.temperatureF(), precip));
        outfit.add(findBestItem(closet, ClothingCategory.FOOTWEAR, weather.temperatureF(), precip));

        if (weather.temperatureF() <= OUTERWEAR_TEMP_F || precip >= RAIN_THRESHOLD) {
            outfit.add(findBestItem(closet, ClothingCategory.OUTERWEAR, weather.temperatureF(), precip));
        }

        return outfit;
    }

    private ClothingItem findBestItem(
            List<ClothingItem> closet,
            ClothingCategory category,
            double tempF,
            int precip) {
        boolean needRain = needsRainGear(category, precip);
        ClothingItem bestItem = null;
        double bestDiff = Double.MAX_VALUE;

        for (ClothingItem item : closet) {
            if (item.category() != category || !item.isComfortableAt(tempF)) {
                continue;
            }
            if (needRain && !item.rainSuitable()) {
                continue;
            }

            double itemMid = (item.minTemperatureF() + item.maxTemperatureF()) / 2.0;
            double diff = Math.abs(itemMid - tempF);
            if (bestItem == null || diff < bestDiff) {
                bestItem = item;
                bestDiff = diff;
            }
        }

        if (bestItem == null) {
            throw new IllegalStateException(
                    "No weather-appropriate " + category.name().toLowerCase()
                            + " found. Add an item that fits " + Math.round(tempF) + " F"
                            + (needRain ? " and is suitable for rain." : "."));
        }

        return bestItem;
    }

    private boolean needsRainGear(ClothingCategory category, int precip) {
        if (category == ClothingCategory.OUTERWEAR && precip >= RAIN_THRESHOLD) {
            return true;
        }
        return category == ClothingCategory.FOOTWEAR && precip >= HEAVY_RAIN_THRESHOLD;
    }
}
