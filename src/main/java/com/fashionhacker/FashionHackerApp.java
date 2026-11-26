package com.fashionhacker;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class FashionHackerApp {
    private final ClosetRepository repo;
    private final WeatherClient weatherClient;
    private final OutfitRecommender recommender;
    private final Scanner scanner;

    public FashionHackerApp(
            ClosetRepository repo,
            WeatherClient weatherClient,
            OutfitRecommender recommender,
            Scanner scanner) {
        this.repo = repo;
        this.weatherClient = weatherClient;
        this.recommender = recommender;
        this.scanner = scanner;
    }

    public static void main(String[] args) {
        String envPath = System.getenv("FASHION_HACKER_CLOSET");
        Path closetPath = (envPath == null || envPath.isBlank())
                ? Path.of("data", "closet.json")
                : Path.of(envPath);

        FashionHackerApp app = new FashionHackerApp(
                new ClosetRepository(closetPath, new ObjectMapper()),
                new WeatherClient(),
                new OutfitRecommender(),
                new Scanner(System.in));

        try {
            app.run();
        } catch (IOException e) {
            System.err.println("Unable to read or save your closet: " + e.getMessage());
        }
    }

    private void run() throws IOException {
        boolean running = true;
        while (running && scanner.hasNextLine()) {
            System.out.println("\nFashion Hacker");
            System.out.println("1. View closet");
            System.out.println("2. Add clothing");
            System.out.println("3. Remove clothing");
            System.out.println("4. Get outfit recommendation");
            System.out.println("0. Exit");

            String choice = prompt("Choose an option: ");
            switch (choice) {
                case "1":
                    viewCloset();
                    break;
                case "2":
                    addClothing();
                    break;
                case "3":
                    removeClothing();
                    break;
                case "4":
                    recommendOutfit();
                    break;
                case "0":
                    running = false;
                    break;
                default:
                    System.out.println("Choose one of the listed options.");
                    break;
            }
        }
    }

    private void viewCloset() throws IOException {
        List<ClothingItem> items = repo.load();
        if (items.isEmpty()) {
            System.out.println("Your closet is empty.");
            return;
        }
        printClothing(items);
    }

    private void addClothing() throws IOException {
        String name = prompt("Clothing name: ");
        if (name.isEmpty()) {
            System.out.println("Clothing name cannot be empty.");
            return;
        }

        System.out.println("Categories: TOP, BOTTOM, FOOTWEAR, OUTERWEAR");
        ClothingCategory category;
        try {
            category = ClothingCategory.valueOf(prompt("Category: ").toUpperCase());
        } catch (IllegalArgumentException e) {
            System.out.println("That category is not supported.");
            return;
        }

        int minTemp = readInt("Comfortable minimum temperature (F): ");
        int maxTemp = readInt("Comfortable maximum temperature (F): ");
        if (minTemp > maxTemp) {
            System.out.println("Minimum temperature cannot be higher than maximum.");
            return;
        }
        boolean rainOk = readYesNo("Suitable for rainy weather? (y/n): ");

        List<ClothingItem> items = new ArrayList<>(repo.load());
        items.add(new ClothingItem(name, category, minTemp, maxTemp, rainOk));
        repo.save(items);
        System.out.println("Added " + name + " to your closet.");
    }

    private void removeClothing() throws IOException {
        List<ClothingItem> items = new ArrayList<>(repo.load());
        if (items.isEmpty()) {
            System.out.println("Your closet is empty.");
            return;
        }

        printClothing(items);
        int idx = readInt("Enter the item number to remove: ");
        if (idx < 1 || idx > items.size()) {
            System.out.println("That item number is not in the closet.");
            return;
        }

        ClothingItem removed = items.remove(idx - 1);
        repo.save(items);
        System.out.println("Removed " + removed.name() + " from your closet.");
    }

    private void recommendOutfit() throws IOException {
        double lat = readDouble("Latitude (-90 to 90): ");
        double lon = readDouble("Longitude (-180 to 180): ");

        List<ClothingItem> closet = repo.load();
        if (closet.isEmpty()) {
            System.out.println("Your closet is empty. Add clothing before requesting an outfit.");
            return;
        }

        try {
            WeatherConditions weather = weatherClient.getCurrentForecast(lat, lon);
            int precip = weather.precipitationProbabilityPercent();
            String precipText = (precip < 0) ? "unknown" : (precip + "%");
            System.out.println("\nWeather: " + weather.summary() + ", " + Math.round(weather.temperatureF())
                    + " F, precipitation chance: " + precipText);
            List<ClothingItem> outfit = recommender.recommend(closet, weather);
            System.out.println("Recommended outfit:");
            printClothing(outfit);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid location: " + e.getMessage());
        } catch (IllegalStateException e) {
            System.out.println("Unable to recommend an outfit: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("Unable to get weather data: " + e.getMessage());
        } catch (InterruptedException e) {
            System.err.println("Weather request was interrupted.");
        }
    }

    private void printClothing(List<ClothingItem> items) {
        for (int i = 0; i < items.size(); i++) {
            ClothingItem item = items.get(i);
            System.out.println((i + 1) + ". " + item.name() + " - " + item.category()
                    + ", " + item.minTemperatureF() + "-" + item.maxTemperatureF() + " F"
                    + ", rain suitable: " + (item.rainSuitable() ? "yes" : "no"));
        }
    }

    private String prompt(String message) {
        System.out.print(message);
        return scanner.nextLine().trim();
    }

    private int readInt(String message) {
        while (true) {
            try {
                return Integer.parseInt(prompt(message));
            } catch (NumberFormatException e) {
                System.out.println("Enter a whole number.");
            }
        }
    }

    private double readDouble(String message) {
        while (true) {
            try {
                return Double.parseDouble(prompt(message));
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid number.");
            }
        }
    }

    private boolean readYesNo(String message) {
        while (true) {
            String value = prompt(message);
            if (value.equalsIgnoreCase("y") || value.equalsIgnoreCase("yes")) {
                return true;
            }
            if (value.equalsIgnoreCase("n") || value.equalsIgnoreCase("no")) {
                return false;
            }
            System.out.println("Enter y or n.");
        }
    }
}
