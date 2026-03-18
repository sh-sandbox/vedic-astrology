package com.vedicastro.storage;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.vedicastro.model.*;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Persists and loads natal charts as JSON files in the user's home directory.
 * Each chart is stored as a separate file: ~/.vedicastro/charts/<id>.json
 * An index file tracks all saved charts for quick listing.
 */
public class ChartRepository {

    private static final Path DATA_DIR  = Path.of(System.getProperty("user.home"), ".vedicastro", "charts");
    private static final Path INDEX_FILE = DATA_DIR.resolve("index.json");

    private final Gson gson;

    public ChartRepository() {
        this.gson = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
            .registerTypeAdapter(LocalTime.class, new LocalTimeAdapter())
            .create();
        try {
            Files.createDirectories(DATA_DIR);
        } catch (IOException e) {
            throw new RuntimeException("Cannot create chart data directory", e);
        }
    }

    // ---- Public API ----

    public void save(NatalChart chart) {
        try {
            ChartDto dto = toDto(chart);
            String json  = gson.toJson(dto);
            Files.writeString(DATA_DIR.resolve(chart.getId() + ".json"), json);
            addToIndex(new IndexEntry(chart.getId(),
                chart.getBirthData().name(),
                chart.getBirthData().date().toString()));
        } catch (IOException e) {
            throw new RuntimeException("Failed to save chart", e);
        }
    }

    public Optional<NatalChart> load(String id) {
        Path file = DATA_DIR.resolve(id + ".json");
        if (!Files.exists(file)) return Optional.empty();
        try {
            String json = Files.readString(file);
            ChartDto dto = gson.fromJson(json, ChartDto.class);
            return Optional.of(fromDto(dto));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    public List<IndexEntry> listCharts() {
        if (!Files.exists(INDEX_FILE)) return new ArrayList<>();
        try {
            String json = Files.readString(INDEX_FILE);
            Type type   = new TypeToken<List<IndexEntry>>(){}.getType();
            List<IndexEntry> result = gson.fromJson(json, type);
            return result != null ? result : new ArrayList<>();
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    public boolean delete(String id) {
        try {
            Files.deleteIfExists(DATA_DIR.resolve(id + ".json"));
            removeFromIndex(id);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    // ---- Index helpers ----

    private void addToIndex(IndexEntry entry) throws IOException {
        List<IndexEntry> index = listCharts();
        index.removeIf(e -> e.id().equals(entry.id()));
        index.add(0, entry);   // newest first
        Files.writeString(INDEX_FILE, gson.toJson(index));
    }

    private void removeFromIndex(String id) throws IOException {
        List<IndexEntry> index = listCharts();
        index.removeIf(e -> e.id().equals(id));
        Files.writeString(INDEX_FILE, gson.toJson(index));
    }

    // ---- DTO / serialisation ----

    public record IndexEntry(String id, String name, String date) {}

    /** Flat DTO for JSON serialisation of a NatalChart. */
    private record ChartDto(
        String id,
        String name,
        String date,
        String time,
        String location,
        double latitude,
        double longitude,
        double utcOffset,
        double ayanamsa,
        double lagnaLon,
        List<PlanetDto> planets
    ) {}

    private record PlanetDto(
        String planet,
        double tropicalLon,
        double siderealLon,
        String rashi,
        double degreesInSign,
        int    house,
        boolean retrograde
    ) {}

    private ChartDto toDto(NatalChart c) {
        BirthData bd = c.getBirthData();
        List<PlanetDto> pdtos = c.getPlanets().stream().map(p ->
            new PlanetDto(p.planet().name(), p.tropicalLon(), p.siderealLon(),
                p.rashi().name(), p.degreesInSign(), p.house(), p.isRetrograde())
        ).toList();
        return new ChartDto(c.getId(), bd.name(), bd.date().toString(),
            bd.time().toString(), bd.locationName(), bd.latitude(), bd.longitude(),
            bd.utcOffsetHours(), c.getAyanamsa(), c.getLagnaLon(), pdtos);
    }

    private NatalChart fromDto(ChartDto dto) {
        BirthData bd = new BirthData(dto.name(),
            LocalDate.parse(dto.date()), LocalTime.parse(dto.time()),
            dto.location(), dto.latitude(), dto.longitude(), dto.utcOffset());

        List<PlanetPosition> positions = dto.planets().stream().map(p ->
            new PlanetPosition(Planet.valueOf(p.planet()), p.tropicalLon(), p.siderealLon(),
                Rashi.valueOf(p.rashi()), p.degreesInSign(), p.house(), p.retrograde())
        ).toList();

        Rashi lagna = Rashi.fromLongitude(dto.lagnaLon());
        double[] cusps = new double[12];
        for (int i = 0; i < 12; i++) {
            cusps[i] = ((lagna.number - 1 + i) % 12) * 30.0;
        }
        return new NatalChart(bd, positions, lagna, dto.lagnaLon(), cusps, dto.ayanamsa());
    }

    // ---- Type adapters ----

    private static class LocalDateAdapter
        implements JsonSerializer<LocalDate>, JsonDeserializer<LocalDate> {
        public JsonElement serialize(LocalDate d, java.lang.reflect.Type t, JsonSerializationContext c) {
            return new JsonPrimitive(d.toString());
        }
        public LocalDate deserialize(JsonElement e, java.lang.reflect.Type t, JsonDeserializationContext c) {
            return LocalDate.parse(e.getAsString());
        }
    }

    private static class LocalTimeAdapter
        implements JsonSerializer<LocalTime>, JsonDeserializer<LocalTime> {
        public JsonElement serialize(LocalTime ti, java.lang.reflect.Type t, JsonSerializationContext c) {
            return new JsonPrimitive(ti.toString());
        }
        public LocalTime deserialize(JsonElement e, java.lang.reflect.Type t, JsonDeserializationContext c) {
            return LocalTime.parse(e.getAsString());
        }
    }
}
