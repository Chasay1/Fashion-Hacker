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
        printMenu();
        boolean firstPrompt = true;
        while (true) {
            String message = firstPrompt
                    ? "Choose an option: "
                    : "\nChoose an option (1-4, m for menu, 0 to exit): ";
            firstPrompt = false;

            // Print and flush before hasNextLine(), because hasNextLine() blocks waiting for input
            // and mvn exec:java otherwise buffers prompts without a trailing newline.
            System.out.print(message);
            System.out.flush();
            if (!scanner.hasNextLine()) {
                return;
            }
            String choice = scanner.nextLine().trim();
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
                case "m":
                case "menu":
                    printMenu();
                    firstPrompt = true;
                    break;
                case "0":
                    return;
                default:
                    System.out.println("Choose 1-4, m for menu, or 0 to exit.");
                    break;
            }
        }
    }

    private void printMenu() {
        System.out.println("\nFashion Hacker");
        System.out.println("1. View closet");
        System.out.println("2. Add clothing");
        System.out.println("3. Remove clothing");
        System.out.println("4. Get outfit recommendation");
        System.out.println("0. Exit");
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
        System.out.println("Recommendation mode:");
        System.out.println("1. Current weather");
        System.out.println("2. Upcoming hours forecast");
        System.out.println("3. Future forecast period");
        String mode = prompt("Choose a recommendation mode: ");

        int hours = 0;
        if (mode.equals("2")) {
            hours = readInt("Number of upcoming hours (1-156): ");
            if (hours < 1 || hours > 156) {
                System.out.println("Enter between 1 and 156 hours.");
                return;
            }
        } else if (!mode.equals("1") && !mode.equals("3")) {
            System.out.println("Choose one of the listed recommendation modes.");
            return;
        }

        double lat = readDouble("Latitude (-90 to 90): ");
        double lon = readDouble("Longitude (-180 to 180): ");

        List<ClothingItem> closet = repo.load();
        if (closet.isEmpty()) {
            System.out.println("Your closet is empty. Add clothing before requesting an outfit.");
            return;
        }

        try {
            String label;
            WeatherConditions weather;
            if (mode.equals("1")) {
                label = "Weather";
                weather = weatherClient.getCurrentForecast(lat, lon);
            } else if (mode.equals("2")) {
                label = "Forecast (next " + hours + (hours == 1 ? " hour)" : " hours)");
                weather = weatherClient.getForecastForWindow(lat, lon, hours);
            } else {
                ForecastPeriod selected = pickForecastPeriod(weatherClient.getUpcomingForecastPeriods(lat, lon));
                if (selected == null) {
                    return;
                }
                label = "Forecast (" + selected.name() + ")";
                weather = selected.conditions();
            }

            System.out.println("\n" + label + ": " + formatWeather(weather));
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

    private ForecastPeriod pickForecastPeriod(List<ForecastPeriod> periods) {
        System.out.println("\nUpcoming forecast periods:");
        for (int i = 0; i < periods.size(); i++) {
            ForecastPeriod period = periods.get(i);
            System.out.println((i + 1) + ". " + period.name() + " - " + formatWeather(period.conditions()));
        }

        int choice = readInt("Choose a forecast period: ");
        if (choice < 1 || choice > periods.size()) {
            System.out.println("That forecast period is not listed.");
            return null;
        }
        return periods.get(choice - 1);
    }

    private String formatWeather(WeatherConditions weather) {
        long low = Math.round(weather.lowTemperatureF());
        long high = Math.round(weather.highTemperatureF());
        String tempText = (low == high) ? (low + " F") : (low + "-" + high + " F");
        int precip = weather.precipitationProbabilityPercent();
        String precipText = (precip < 0) ? "unknown" : (precip + "%");
        return weather.summary() + ", " + tempText + ", precipitation chance: " + precipText;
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
        System.out.flush();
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
