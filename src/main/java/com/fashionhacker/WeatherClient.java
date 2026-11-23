package com.fashionhacker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class WeatherClient {
    private static final String NWS_BASE = "https://api.weather.gov/";
    private static final String USER_AGENT = "FashionHacker/1.0";

    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    public WeatherConditions getCurrentForecast(double lat, double lon) throws IOException, InterruptedException {
        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("Latitude must be -90..90 and longitude must be -180..180.");
        }

        // NWS /points gives the grid-specific forecast URL for these coordinates
        String pointsUrl = NWS_BASE + String.format("points/%.4f,%.4f", lat, lon);
        JsonNode pointsJson = mapper.readTree(sendGet(pointsUrl));
        String forecastUrl = pointsJson.path("properties").path("forecastHourly").asText();
        if (forecastUrl.isEmpty()) {
            throw new IOException("Missing forecast URL from NWS response.");
        }
        return parseCurrentForecast(sendGet(forecastUrl));
    }

    WeatherConditions parseCurrentForecast(String json) throws IOException {
        JsonNode root = mapper.readTree(json);
        JsonNode periods = root.path("properties").path("periods");
        if (!periods.isArray() || periods.isEmpty()) {
            throw new IOException("No forecast periods returned by NWS.");
        }

        JsonNode current = periods.get(0);
        double temp = current.path("temperature").asDouble();
        String unit = current.path("temperatureUnit").asText("F");
        if (unit.equalsIgnoreCase("C")) {
            temp = temp * 9.0 / 5.0 + 32.0;
        }
        int precip = current.path("probabilityOfPrecipitation").path("value").asInt(-1);
        String summary = current.path("shortForecast").asText();
        return new WeatherConditions(temp, precip, summary);
    }

    private String sendGet(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Accept", "application/geo+json, application/json")
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("NWS request failed with status " + response.statusCode());
        }
        return response.body();
    }
}
