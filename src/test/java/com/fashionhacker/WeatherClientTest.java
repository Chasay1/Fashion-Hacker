package com.fashionhacker;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WeatherClientTest {
    private final WeatherClient weatherClient = new WeatherClient();

    @Test
    void parsesCurrentForecastAndConvertsCelsius() throws Exception {
        String json = "{\"properties\":{\"periods\":["
                + "{\"temperature\":20,\"temperatureUnit\":\"C\","
                + "\"probabilityOfPrecipitation\":{\"value\":65},\"shortForecast\":\"Rain\"}"
                + "]}}";

        WeatherConditions weather = weatherClient.parseCurrentForecast(json);

        assertEquals(68.0, weather.temperatureF(), 0.001);
        assertEquals(65, weather.precipitationProbabilityPercent());
        assertEquals("Rain", weather.summary());
    }

    @Test
    void throwsWhenNoPeriodsReturned() {
        String emptyJson = "{\"properties\":{\"periods\":[]}}";
        assertThrows(IOException.class, () -> weatherClient.parseCurrentForecast(emptyJson));
    }

    @Test
    void rejectsInvalidCoordinates() {
        assertThrows(IllegalArgumentException.class, () -> weatherClient.getCurrentForecast(91, -122.3));
    }

    @Test
    void aggregatesHourlyForecastWindow() throws Exception {
        String json = "{\"properties\":{\"periods\":["
                + "{\"temperature\":20,\"temperatureUnit\":\"C\","
                + "\"probabilityOfPrecipitation\":{\"value\":65},\"shortForecast\":\"Rain\"},"
                + "{\"temperature\":10,\"temperatureUnit\":\"C\","
                + "\"probabilityOfPrecipitation\":{\"value\":20},\"shortForecast\":\"Cloudy\"},"
                + "{\"temperature\":5,\"temperatureUnit\":\"C\","
                + "\"probabilityOfPrecipitation\":{\"value\":90},\"shortForecast\":\"Storm\"}"
                + "]}}";

        WeatherConditions window = weatherClient.parseForecastWindow(json, 2);

        assertEquals(50.0, window.lowTemperatureF(), 0.001);
        assertEquals(68.0, window.highTemperatureF(), 0.001);
        assertEquals(65, window.precipitationProbabilityPercent());
        assertEquals("Rain -> Cloudy", window.summary());
    }

    @Test
    void parsesNamedForecastPeriods() throws Exception {
        String json = "{\"properties\":{\"periods\":["
                + "{\"name\":\"Today\",\"temperature\":64,\"temperatureUnit\":\"F\","
                + "\"probabilityOfPrecipitation\":{\"value\":10},\"shortForecast\":\"Sunny\"},"
                + "{\"name\":\"Tonight\",\"temperature\":48,\"temperatureUnit\":\"F\","
                + "\"probabilityOfPrecipitation\":{\"value\":45},\"shortForecast\":\"Showers\"}"
                + "]}}";

        List<ForecastPeriod> periods = weatherClient.parseForecastPeriods(json);

        assertEquals(2, periods.size());
        assertEquals("Today", periods.get(0).name());
        assertEquals(64.0, periods.get(0).conditions().temperatureF(), 0.001);
        assertEquals(10, periods.get(0).conditions().precipitationProbabilityPercent());
        assertEquals("Sunny", periods.get(0).conditions().summary());
        assertEquals("Tonight", periods.get(1).name());
        assertEquals(48.0, periods.get(1).conditions().temperatureF(), 0.001);
    }

    @Test
    void rejectsNonPositiveWindow() {
        assertThrows(IllegalArgumentException.class, () -> weatherClient.getForecastForWindow(47.6, -122.3, 0));
    }
}
