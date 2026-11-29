package com.fashionhacker;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutfitRecommenderTest {
    private final OutfitRecommender recommender = new OutfitRecommender();

    @Test
    void recommendsRainwearForWetWeather() {
        List<ClothingItem> closet = List.of(
                new ClothingItem("T-shirt", ClothingCategory.TOP, 60, 85, false),
                new ClothingItem("Jeans", ClothingCategory.BOTTOM, 50, 80, false),
                new ClothingItem("Waterproof boots", ClothingCategory.FOOTWEAR, 45, 80, true),
                new ClothingItem("Rain jacket", ClothingCategory.OUTERWEAR, 40, 70, true));

        List<ClothingItem> outfit = recommender.recommend(
                closet, new WeatherConditions(65, 70, "Rain likely"));

        List<String> names = new ArrayList<>();
        for (ClothingItem item : outfit) {
            names.add(item.name());
        }
        assertEquals(List.of("T-shirt", "Jeans", "Waterproof boots", "Rain jacket"), names);
    }

    @Test
    void throwsWhenRequiredCategoryIsMissing() {
        List<ClothingItem> closet = List.of(
                new ClothingItem("Shorts", ClothingCategory.BOTTOM, 70, 90, false),
                new ClothingItem("Sandals", ClothingCategory.FOOTWEAR, 70, 90, false));

        IllegalStateException err = assertThrows(
                IllegalStateException.class,
                () -> recommender.recommend(closet, new WeatherConditions(75, 0, "Sunny")));

        assertTrue(err.getMessage().contains("top"));
        assertTrue(err.getMessage().contains("Add an item"));
    }

    @Test
    void includesOuterwearInColdWeather() {
        List<ClothingItem> closet = List.of(
                new ClothingItem("Thermal top", ClothingCategory.TOP, 20, 50, false),
                new ClothingItem("Warm pants", ClothingCategory.BOTTOM, 20, 50, false),
                new ClothingItem("Boots", ClothingCategory.FOOTWEAR, 20, 50, false),
                new ClothingItem("Coat", ClothingCategory.OUTERWEAR, 20, 50, false));

        List<ClothingItem> outfit = recommender.recommend(
                closet, new WeatherConditions(35, -1, "Cloudy"));

        assertEquals(4, outfit.size());
        assertEquals(ClothingCategory.OUTERWEAR, outfit.get(3).category());
    }

    @Test
    void requiresRainSuitableOuterwearWhenWet() {
        List<ClothingItem> closet = List.of(
                new ClothingItem("T-shirt", ClothingCategory.TOP, 60, 85, false),
                new ClothingItem("Jeans", ClothingCategory.BOTTOM, 50, 80, false),
                new ClothingItem("Shoes", ClothingCategory.FOOTWEAR, 45, 80, false),
                new ClothingItem("Sweater", ClothingCategory.OUTERWEAR, 50, 75, false));

        IllegalStateException err = assertThrows(
                IllegalStateException.class,
                () -> recommender.recommend(closet, new WeatherConditions(65, 40, "Showers")));

        assertTrue(err.getMessage().contains("suitable for rain"));
    }

    @Test
    void coversFullRangeForBaseLayersAndColdestHourForOuterwear() {
        List<ClothingItem> closet = List.of(
                new ClothingItem("Tank top", ClothingCategory.TOP, 60, 85, false),
                new ClothingItem("Long-sleeve shirt", ClothingCategory.TOP, 45, 75, false),
                new ClothingItem("Jeans", ClothingCategory.BOTTOM, 45, 80, false),
                new ClothingItem("Sneakers", ClothingCategory.FOOTWEAR, 45, 80, false),
                new ClothingItem("Light jacket", ClothingCategory.OUTERWEAR, 35, 60, false));

        List<ClothingItem> outfit = recommender.recommend(
                closet, new WeatherConditions(48, 72, 15, "Cool morning -> Warm afternoon"));

        List<String> names = new ArrayList<>();
        for (ClothingItem item : outfit) {
            names.add(item.name());
        }
        assertEquals(List.of("Long-sleeve shirt", "Jeans", "Sneakers", "Light jacket"), names);
    }

    @Test
    void throwsWithRangeWhenNoBaseLayerFits() {
        List<ClothingItem> closet = List.of(
                new ClothingItem("T-shirt", ClothingCategory.TOP, 60, 85, false),
                new ClothingItem("Jeans", ClothingCategory.BOTTOM, 40, 85, false),
                new ClothingItem("Sneakers", ClothingCategory.FOOTWEAR, 40, 85, false));

        IllegalStateException err = assertThrows(
                IllegalStateException.class,
                () -> recommender.recommend(closet, new WeatherConditions(45, 78, 0, "Clear")));

        assertTrue(err.getMessage().contains("45-78 F"));
    }
}
