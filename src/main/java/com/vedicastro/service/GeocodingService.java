package com.vedicastro.service;

import com.google.gson.*;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Geocoding via OpenStreetMap Nominatim (free, no API key required).
 * Converts a place name to lat/lon candidates.
 *
 * Usage policy: https://operations.osmfoundation.org/policies/nominatim/
 * (max 1 request/second — acceptable for interactive use)
 */
public class GeocodingService {

    private static final String BASE_URL =
        "https://nominatim.openstreetmap.org/search?format=json&limit=6&q=";
    private static final String USER_AGENT = "VedicAstroApp/1.0 (educational)";

    private final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    public record GeoResult(String displayName, double lat, double lon) {}

    /**
     * Searches for places matching the query string.
     * Returns up to 6 candidates, or an empty list on failure.
     */
    public List<GeoResult> search(String query) {
        List<GeoResult> results = new ArrayList<>();
        if (query == null || query.isBlank()) return results;

        try {
            String url = BASE_URL + URLEncoder.encode(query, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", USER_AGENT)
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            JsonArray arr = JsonParser.parseString(response.body()).getAsJsonArray();

            for (JsonElement el : arr) {
                JsonObject obj = el.getAsJsonObject();
                String name = obj.get("display_name").getAsString();
                double lat  = obj.get("lat").getAsDouble();
                double lon  = obj.get("lon").getAsDouble();
                results.add(new GeoResult(name, lat, lon));
            }
        } catch (Exception e) {
            // Network failure — caller handles empty list
        }
        return results;
    }
}
