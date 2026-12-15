//Controller soll hauptsächlich HTTP-Anfragen entgegennehmen und Antworten zurückgeben
//Geschäftslogik wird dann im Service verarbeitet
package com.example.floodmonitor.controller;

import com.example.floodmonitor.model.*;
import com.example.floodmonitor.service.FloodService;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController //Kennzeichnet die Klasse als Rest Controler
@RequestMapping( //Legt die gemeinsame Basis-URL für alle Endpunkte dieser Klasse fest
        value = "/api/v1",
        produces = {
                MediaType.APPLICATION_JSON_VALUE,
                MediaType.APPLICATION_XML_VALUE
        }
)
public class StationController {

    private final FloodService service;

    // Constructor Injection
    public StationController(FloodService service) {
        this.service = service;
    }

    // Alle Stationen abrufen
    @GetMapping("/stations") //Die Methode reagiert auf HTTP Get Anfragen, daten abrufen
    public List<Station> stations(
            @RequestParam(required = false) String river, //url parameter lesen
            @RequestParam(required = false) Boolean isActive, //required = false, der Parameter muss nicht zwingend angegeben werden
            @RequestParam(required = false) WarningLevel warningLevel) {

        return service.stations(river, isActive, warningLevel); //übergibt die Filter an den Service und gibt dessen Ergebnis zurück
    }

    /*
     * PathVariable, /stations/ST-001, Indentifiziert eine bestimmte Ressource
     * RequestParam, /stations?river=Donau, übergibt zusätzliche Filter oder Optionen
     * RequestBody, JOSN im POST Body, Liest Daten aus dem Anfrageinhalt
     */

    // Einzelne Station anhand ihrer ID abrufen
    @GetMapping("/stations/{stationId}")
    public Station station(
            @PathVariable String stationId) { //PathVariable liest diesen Wert aus dem URL Pfad

        return service.station(stationId);
    }

    // Neueste Messung einer Station abrufen
    @GetMapping("/stations/{stationId}/measurements/latest")
    public Measurement latest(
            @PathVariable String stationId) {

        return service.latest(stationId);
    }

    // Historische Messwerte mit optionalen Filtern
    @GetMapping("/stations/{stationId}/measurements")
    public List<Measurement> measurements(
            @PathVariable String stationId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) WarningLevel warningLevel) {

        return service.history(
                stationId,
                from,
                to,
                limit,
                warningLevel
        );
    }

    // Statistische Auswertung einer Station
    @GetMapping("/stations/{stationId}/statistics")
    public Statistics stats(
            @PathVariable String stationId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {

        return service.statistics(stationId, from, to);
    }

    // Aktuelle Hochwasserwarnungen abrufen (WARNUNGEN)
    @GetMapping("/alerts")
    public List<Alert> alerts(
            @RequestParam(required = false) WarningLevel warningLevel,
            @RequestParam(required = false) String river) {

        return service.alerts(warningLevel, river);
    }

    // Neue Messstation erstellen
    @PostMapping( //reagiert auf Post Anfragen, Daten erstellen
            value = "/stations",
            consumes = {
                    MediaType.APPLICATION_JSON_VALUE,
                    MediaType.APPLICATION_XML_VALUE
            }
    )
    public ResponseEntity<Station> create(
            @RequestBody Station station) { //wandelt den empfangenen JSON o XML Body in ein JAva Objekt um

        Station createdStation = service.create(station);

        return ResponseEntity
                .created(
                        URI.create("/api/v1/stations/" + createdStation.id())
                )
                .body(createdStation);
    }

    // Bestehende Messstation teilweise aktualisieren
    @PatchMapping(
            value = "/stations/{stationId}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public Station update(
            @PathVariable String stationId,
            @RequestBody Map<String, Object> changes) {

        return service.update(stationId, changes);
    }

    // Messstation löschen
    @DeleteMapping("/stations/{stationId}")
    public ResponseEntity<Void> delete(
            @PathVariable String stationId) {

        service.delete(stationId);

        return ResponseEntity
                .noContent()
                .build();
    }
}
