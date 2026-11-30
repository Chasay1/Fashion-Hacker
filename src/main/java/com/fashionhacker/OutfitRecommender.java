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
        outfit.add(findBestItem(closet, ClothingCategory.TOP, weather, precip));
        outfit.add(findBestItem(closet, ClothingCategory.BOTTOM, weather, precip));
        outfit.add(findBestItem(closet, ClothingCategory.FOOTWEAR, weather, precip));

        if (weather.lowTemperatureF() <= OUTERWEAR_TEMP_F || precip >= RAIN_THRESHOLD) {
            outfit.add(findBestItem(closet, ClothingCategory.OUTERWEAR, weather, precip));
        }

        return outfit;
    }

    private ClothingItem findBestItem(
            List<ClothingItem> closet,
            ClothingCategory category,
            WeatherConditions weather,
            int precip) {
        double low = weather.lowTemperatureF();
        double high = weather.highTemperatureF();
        boolean isOuterwear = category == ClothingCategory.OUTERWEAR;
        double targetTemp = isOuterwear ? low : weather.temperatureF();
        boolean needRain = needsRainGear(category, precip);

        ClothingItem bestItem = null;
        double bestDiff = Double.MAX_VALUE;

        for (ClothingItem item : closet) {
            if (item.category() != category) {
                continue;
            }
            // Jackets can come off as the day warms up, so outerwear only needs to fit the coldest hour;
            // shirts, pants, and shoes stay on all day and must cover the full range.
            boolean fitsTemp = isOuterwear ? item.isComfortableAt(low) : item.isComfortableAcross(low, high);
            if (!fitsTemp) {
                continue;
            }
            if (needRain && !item.rainSuitable()) {
                continue;
            }

            // Pick the closest comfort-range midpoint rather than whichever item happens to be first in closet.json.
            double itemMid = (item.minTemperatureF() + item.maxTemperatureF()) / 2.0;
            double diff = Math.abs(itemMid - targetTemp);
            if (bestItem == null || diff < bestDiff) {
                bestItem = item;
                bestDiff = diff;
            }
        }

        if (bestItem == null) {
            long lowRounded = Math.round(low);
            long highRounded = Math.round(high);
            String tempText = (isOuterwear || lowRounded == highRounded)
                    ? lowRounded + " F"
                    : lowRounded + "-" + highRounded + " F";
            throw new IllegalStateException(
                    "No weather-appropriate " + category.name().toLowerCase()
                            + " found. Add an item that fits " + tempText
                            + (needRain ? " and is suitable for rain." : "."));
        }

        return bestItem;
    }

    private boolean needsRainGear(ClothingCategory category, int precip) {
        // Light rain only calls for a rain-ready jacket; wait until 60% before forcing waterproof shoes.
        if (category == ClothingCategory.OUTERWEAR && precip >= RAIN_THRESHOLD) {
            return true;
        }
        return category == ClothingCategory.FOOTWEAR && precip >= HEAVY_RAIN_THRESHOLD;
    }
}
