package com.fashionhacker;

import org.junit.jupiter.api.Test;

import java.io.IOException;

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
}
