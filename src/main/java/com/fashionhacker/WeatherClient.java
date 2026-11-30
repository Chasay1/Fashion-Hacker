package com.fashionhacker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

public class WeatherClient {
    private static final String NWS_BASE = "https://api.weather.gov/";
    private static final String USER_AGENT = "FashionHacker/1.0";

    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    public WeatherConditions getCurrentForecast(double lat, double lon) throws IOException, InterruptedException {
        String json = fetchForecastJson(lat, lon, "forecastHourly");
        return parseCurrentForecast(json);
    }

    public WeatherConditions getForecastForWindow(double lat, double lon, int hours)
            throws IOException, InterruptedException {
        if (hours < 1) {
            throw new IllegalArgumentException("Hours must be at least 1.");
        }
        String json = fetchForecastJson(lat, lon, "forecastHourly");
        return parseForecastWindow(json, hours);
    }

    public List<ForecastPeriod> getUpcomingForecastPeriods(double lat, double lon)
            throws IOException, InterruptedException {
        String json = fetchForecastJson(lat, lon, "forecast");
        return parseForecastPeriods(json);
    }

    WeatherConditions parseCurrentForecast(String json) throws IOException {
        JsonNode periods = readPeriods(json);
        return parsePeriod(periods.get(0));
    }

    WeatherConditions parseForecastWindow(String json, int hours) throws IOException {
        if (hours < 1) {
            throw new IllegalArgumentException("Hours must be at least 1.");
        }
        JsonNode periods = readPeriods(json);
        int limit = Math.min(hours, periods.size());

        double minTemp = Double.MAX_VALUE;
        double maxTemp = -Double.MAX_VALUE;
        int maxPrecip = -1;
        List<String> summaries = new ArrayList<>();

        for (int i = 0; i < limit; i++) {
            WeatherConditions cond = parsePeriod(periods.get(i));
            if (cond.lowTemperatureF() < minTemp) {
                minTemp = cond.lowTemperatureF();
            }
            if (cond.highTemperatureF() > maxTemp) {
                maxTemp = cond.highTemperatureF();
            }
            if (cond.precipitationProbabilityPercent() > maxPrecip) {
                maxPrecip = cond.precipitationProbabilityPercent();
            }
            if (!summaries.contains(cond.summary())) {
                summaries.add(cond.summary());
            }
        }

        return new WeatherConditions(minTemp, maxTemp, maxPrecip, String.join(" -> ", summaries));
    }

    List<ForecastPeriod> parseForecastPeriods(String json) throws IOException {
        JsonNode periods = readPeriods(json);
        List<ForecastPeriod> result = new ArrayList<>();
        for (int i = 0; i < periods.size(); i++) {
            JsonNode period = periods.get(i);
            String name = period.path("name").asText();
            result.add(new ForecastPeriod(name, parsePeriod(period)));
        }
        return result;
    }

    private String fetchForecastJson(double lat, double lon, String urlField)
            throws IOException, InterruptedException {
        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("Latitude must be -90..90 and longitude must be -180..180.");
        }

        // NWS forecasts are organized by grid cell rather than raw coordinates, so /points is required first.
        String pointsUrl = NWS_BASE + String.format("points/%.4f,%.4f", lat, lon);
        JsonNode pointsJson = mapper.readTree(sendGet(pointsUrl));
        String forecastUrl = pointsJson.path("properties").path(urlField).asText();
        if (forecastUrl.isEmpty()) {
            throw new IOException("Missing forecast URL from NWS response.");
        }
        return sendGet(forecastUrl);
    }

    private JsonNode readPeriods(String json) throws IOException {
        JsonNode root = mapper.readTree(json);
        JsonNode periods = root.path("properties").path("periods");
        if (!periods.isArray() || periods.isEmpty()) {
            throw new IOException("No forecast periods returned by NWS.");
        }
        return periods;
    }

    private WeatherConditions parsePeriod(JsonNode period) {
        double temp = period.path("temperature").asDouble();
        String unit = period.path("temperatureUnit").asText("F");
        // Closet comfort ranges are always stored in Fahrenheit.
        if (unit.equalsIgnoreCase("C")) {
            temp = temp * 9.0 / 5.0 + 32.0;
        }
        // NWS sometimes omits precipitation chance (null), so use -1 to tell "unknown" apart from 0%.
        int precip = period.path("probabilityOfPrecipitation").path("value").asInt(-1);
        String summary = period.path("shortForecast").asText();
        return new WeatherConditions(temp, precip, summary);
    }

    private String sendGet(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Accept", "application/geo+json, application/json")
                // NWS API rejects requests that don't identify an app via User-Agent.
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
