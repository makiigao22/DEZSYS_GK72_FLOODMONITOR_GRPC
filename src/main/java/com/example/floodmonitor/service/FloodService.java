
package com.example.floodmonitor.service;

import com.example.floodmonitor.model.*;
import com.example.floodmonitor.repository.StationRepository;

import jakarta.annotation.PostConstruct;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class FloodService {

    private final StationRepository repo;
    private final java.util.concurrent.CopyOnWriteArrayList<java.util.function.Consumer<Measurement>> listeners = new java.util.concurrent.CopyOnWriteArrayList<>();
    @org.springframework.beans.factory.annotation.Value("${simulation.stale-seconds:60}")
    private long staleSeconds = 60;
    public void subscribe(java.util.function.Consumer<Measurement> listener) { listeners.add(listener); }
    public void unsubscribe(java.util.function.Consumer<Measurement> listener) { listeners.remove(listener); }
    public int subscriberCount() { return listeners.size(); }
    public WarningLevel effective(Measurement m) {
        return m.timestamp().isBefore(Instant.now().minusSeconds(staleSeconds)) ? WarningLevel.UNKNOWN : level(station(m.stationId()), m.waterLevel());
    }
    public List<Measurement> currentAlerts(String river, WarningLevel filter) {
        return stations(river, null, null).stream().map(s -> {
            try { return latest(s.id()); } catch (NoSuchElementException e) { return null; }
        }).filter(Objects::nonNull).filter(m -> {
            WarningLevel w = effective(m);
            return (w == WarningLevel.WARNING || w == WarningLevel.CRITICAL) && (filter == null || filter == w);
        }).toList();
    }

    // Repository wird durch Spring übergeben
    public FloodService(StationRepository repo) {
        this.repo = repo;
    }

    // Warnstufe anhand des Wasserstands bestimmen
    public WarningLevel level(Station station, double water) {

        if (!Double.isFinite(water) || water < 0) {
            return WarningLevel.UNKNOWN;
        }

        if (water >= station.criticalWaterLevel()) {
            return WarningLevel.CRITICAL;
        }

        if (water >= station.warningWaterLevel()) {
            return WarningLevel.WARNING;
        }

        return WarningLevel.NORMAL;
    }

    // Historische Anfangsmesswerte erzeugen
    @PostConstruct
    public void init() {

        for (Station station : repo.stations.values()) {

            double start = station.warningWaterLevel()
                    + (station.id().equals("ST-003") ? 90
                    : station.id().equals("ST-002") ? 10
                    : -35);

            for (int i = 20; i >= 0; i--) {

                double water = Math.max(0, start - i * 0.7);

                Measurement measurement = new Measurement(
                        station.id(),
                        Instant.now().minusSeconds(i * 60),
                        water,
                        water * 1.85,
                        Math.max(0, 4 + i % 5),
                        17,
                        95,
                        StationStatus.ONLINE,
                        level(station, water)
                );

                repo.measurements
                        .get(station.id())
                        .add(measurement);
            }
        }
    }

    // Regelmäßig neue Messwerte simulieren
    @Scheduled(fixedDelayString = "${simulation.interval:10000}")
    public synchronized void tick() {

        for (Station station : repo.stations.values()) {

            if (!station.isActive()) {
                continue;
            }

            List<Measurement> measurements =
                    repo.measurements.get(station.id());

            Measurement last = measurements.isEmpty()
                    ? null
                    : measurements.get(measurements.size() - 1);

            if (last != null
                    && last.status() != StationStatus.ONLINE) {
                continue;
            }

            ThreadLocalRandom random = ThreadLocalRandom.current();

            double rain = random.nextDouble(0, 18);

            double previous = last == null
                    ? station.normalWaterLevel()
                    : last.waterLevel();

            double water = Math.max(
                    0,
                    previous
                            + (rain - 7) * 0.27
                            + random.nextDouble(-1.5, 1.5)
            );

            int battery = last == null
                    ? 100
                    : Math.max(
                    0,
                    last.batteryLevel()
                            - (random.nextInt(12) == 0 ? 1 : 0)
            );

            StationStatus status = battery < 5
                    ? StationStatus.MAINTENANCE
                    : StationStatus.ONLINE;

            Measurement measurement = new Measurement(
                    station.id(),
                    Instant.now(),
                    round(water),
                    round(water * 1.85 + random.nextDouble(0, 12)),
                    round(rain),
                    round(random.nextDouble(5, 26)),
                    battery,
                    status,
                    level(station, round(water))
            );

            measurements.add(measurement);
            listeners.forEach(listener -> listener.accept(measurement));

            // Maximal 2000 Messungen pro Station speichern
            if (measurements.size() > 2000) {
                measurements.remove(0);
            }
        }
    }

    // Zahlen auf zwei Nachkommastellen runden
    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    // Einzelne Station suchen
    public Station station(String id) {

        Station station = repo.stations.get(id);

        if (station == null) {
            throw new NoSuchElementException(
                    "Station " + id + " wurde nicht gefunden"
            );
        }

        return station;
    }

    // Stationen nach Fluss, Aktivität und Warnstufe filtern
    public List<Station> stations(
            String river,
            Boolean active,
            WarningLevel level) {

        return repo.stations.values()
                .stream()
                .filter(s ->
                        river == null
                                || s.river().equalsIgnoreCase(river)
                )
                .filter(s ->
                        active == null
                                || s.isActive() == active
                )
                .filter(s ->
                        level == null
                                || latestLevel(s.id()) == level
                )
                .sorted(Comparator.comparing(Station::id))
                .toList();
    }

    // Aktuelle Warnstufe einer Station bestimmen
    public WarningLevel latestLevel(String id) {

        List<Measurement> measurements =
                repo.measurements.get(id);

        if (measurements == null || measurements.isEmpty()) {
            return WarningLevel.UNKNOWN;
        }

        return effective(measurements.get(measurements.size() - 1));
    }

    // Neueste Messung abrufen
    public Measurement latest(String id) {

        station(id);

        List<Measurement> measurements =
                repo.measurements.get(id);

        if (measurements.isEmpty()) {
            throw new NoSuchElementException(
                    "Keine Messung für " + id
            );
        }

        return measurements.get(measurements.size() - 1);
    }

    // Historische Messungen filtern und sortieren
    public List<Measurement> history(
            String id,
            Instant from,
            Instant to,
            Integer limit,
            WarningLevel level) {

        station(id);

        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "from darf nicht nach to liegen"
            );
        }

        if (limit != null && (limit < 1 || limit > 1000)) {
            throw new IllegalArgumentException(
                    "limit muss zwischen 1 und 1000 liegen"
            );
        }

        return repo.measurements
                .get(id)
                .stream()
                .filter(m ->
                        from == null
                                || !m.timestamp().isBefore(from)
                )
                .filter(m ->
                        to == null
                                || !m.timestamp().isAfter(to)
                )
                .filter(m ->
                        level == null
                                || m.warningLevel() == level
                )
                .sorted(
                        Comparator
                                .comparing(Measurement::timestamp)
                )
                .limit(limit == null ? 100 : limit)
                .toList();
    }

    // Aktuelle Warnmeldungen abrufen
    public List<Alert> alerts(
            WarningLevel level,
            String river) {

        return repo.stations.values()
                .stream()
                .filter(s -> river == null || s.river().equalsIgnoreCase(river))
                .filter(s -> latestLevel(s.id()) != WarningLevel.UNKNOWN)
                .map(s -> {

                    Measurement measurement = latest(s.id());

                    return new Alert(
                            s.id(),
                            s.river(),
                            measurement.timestamp(),
                            measurement.warningLevel(),
                            measurement.waterLevel()
                    );
                })
                .filter(a ->
                        a.warningLevel() == WarningLevel.WARNING
                                || a.warningLevel() == WarningLevel.CRITICAL
                )
                .filter(a ->
                        level == null
                                || a.warningLevel() == level
                )
                .sorted(Comparator.comparing(Alert::stationId))
                .toList();
    }

    // Statistische Auswertung der Messwerte
    public Statistics statistics(
            String id,
            Instant from,
            Instant to) {

        List<Measurement> measurements =
                history(id, from, to, 1000, null);

        if (measurements.isEmpty()) {
            return new Statistics(
                    0, 0, 0, 0, 0, 0, 0, 0
            );
        }

        DoubleSummaryStatistics waterStats = measurements
                .stream()
                .mapToDouble(Measurement::waterLevel)
                .summaryStatistics();

        return new Statistics(
                waterStats.getMin(),
                waterStats.getMax(),
                waterStats.getAverage(),

                measurements.stream()
                        .mapToDouble(Measurement::flowRate)
                        .average()
                        .orElse(0),

                measurements.stream()
                        .mapToDouble(Measurement::rainfall)
                        .sum(),

                measurements.size(),

                measurements.stream()
                        .filter(m ->
                                m.warningLevel() == WarningLevel.WARNING
                        )
                        .count(),

                measurements.stream()
                        .filter(m ->
                                m.warningLevel() == WarningLevel.CRITICAL
                        )
                        .count()
        );
    }

    // Neue Station erstellen
    public synchronized Station create(Station station) {

        validate(station);

        if (repo.stations.containsKey(station.id())) {
            throw new IllegalStateException(
                    "Station existiert bereits"
            );
        }

        repo.add(station);

        return station;
    }

    // Bestehende Station aktualisieren
    public synchronized Station update(
            String id,
            Map<String, Object> changes) {

        Station station = station(id);

        Set<String> allowedFields = Set.of(
                "name",
                "river",
                "isActive",
                "normalWaterLevel",
                "warningWaterLevel",
                "criticalWaterLevel"
        );

        for (String key : changes.keySet()) {

            if (!allowedFields.contains(key)) {
                throw new IllegalArgumentException(
                        "Unbekanntes Feld: " + key
                );
            }
        }

        try {

            Station updated = new Station(
                    id,
                    (String) changes.getOrDefault(
                            "name", station.name()
                    ),
                    (String) changes.getOrDefault(
                            "river", station.river()
                    ),
                    station.location(),

                    num(
                            changes,
                            "normalWaterLevel",
                            station.normalWaterLevel()
                    ),

                    num(
                            changes,
                            "warningWaterLevel",
                            station.warningWaterLevel()
                    ),

                    num(
                            changes,
                            "criticalWaterLevel",
                            station.criticalWaterLevel()
                    ),

                    (Boolean) changes.getOrDefault(
                            "isActive",
                            station.isActive()
                    )
            );

            validate(updated);

            repo.stations.put(id, updated);

            return updated;

        } catch (ClassCastException e) {
            throw new IllegalArgumentException(
                    "Ungültiger Feldtyp"
            );
        }
    }

    // Zahlenwert aus einer Map lesen
    private double num(
            Map<String, Object> map,
            String key,
            double fallback) {

        Object value = map.get(key);

        if (value == null) {
            return fallback;
        }

        if (!(value instanceof Number)) {
            throw new IllegalArgumentException(
                    "Ungültiger Zahlenwert: " + key
            );
        }

        return ((Number) value).doubleValue();
    }

    // Stationsdaten und Grenzwerte überprüfen
    private void validate(Station station) {

        if (station == null
                || station.id() == null
                || station.id().isBlank()
                || station.name() == null
                || station.name().isBlank()
                || station.river() == null
                || station.river().isBlank()
                || station.location() == null
                || station.normalWaterLevel() < 0
                || station.warningWaterLevel()
                <= station.normalWaterLevel()
                || station.criticalWaterLevel()
                <= station.warningWaterLevel()
                || !Double.isFinite(
                station.criticalWaterLevel()
        )
                || Math.abs(station.location().latitude()) > 90
                || Math.abs(station.location().longitude()) > 180) {

            throw new IllegalArgumentException(
                    "Ungültige Stationsdaten oder Grenzwerte"
            );
        }
    }

    // Station und zugehörige Messwerte löschen
    public synchronized void delete(String id) {

        station(id);

        repo.stations.remove(id);
        repo.measurements.remove(id);
    }
}
