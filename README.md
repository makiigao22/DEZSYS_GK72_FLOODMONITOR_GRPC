# DEZSYS GK72 FloodMonitor gRPC

Erweiterung des GK71-Projekts: REST (8080) und gRPC (9090) teilen sich FloodService und StationRepository. Java 17, Gradle 8.7, Python 3.10+.

## Start unter Windows (PowerShell)

```powershell
.\gradlew.bat clean build
.\gradlew.bat bootRun
```

In einem zweiten Terminal:

```powershell
py -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r client/requirements.txt
.\.venv\Scripts\python.exe client/generate.py
.\.venv\Scripts\python.exe client/client.py stations
.\.venv\Scripts\python.exe client/client.py station --station-id ST-001
.\.venv\Scripts\python.exe client/client.py latest --station-id ST-001
.\.venv\Scripts\python.exe client/client.py history --station-id ST-001 --limit 5
.\.venv\Scripts\python.exe client/client.py alerts
.\.venv\Scripts\python.exe client/client.py subscribe --station-id ST-001 --stream-timeout 60
```

Strg+C beendet das Abonnement, nicht den Server. Java-Demo im zweiten Terminal: `.\gradlew.bat runJavaClient`. REST-Dashboard: http://localhost:8080; Swagger: http://localhost:8080/swagger-ui/index.html (nur REST).

Konfiguration: application.properties (grpc.host, grpc.port, simulation.interval in ms, simulation.stale-seconds). Python: --address localhost:9090, --timeout 5. Lokale Übung ohne TLS oder Authentifizierung.

## API

Vertrag: src/main/proto/flood_monitor.proto, Paket floodmonitor.v1. ListStations: river, is_active, warning_level; GetStation und GetLatestMeasurement: station_id; ListMeasurements: station_id, from/to (ISO 8601 im Client), limit, warning_level; ListAlerts: river, warning_level; SubscribeMeasurements: station_id, warning_level. Die ersten fünf RPCs sind unary, der letzte server-streaming. Zeitgrenzen inklusiv, Historie aufsteigend, Filter vor Limit, Standardlimit 100, Bereich 1–1000. Explizites UNSPECIFIED ist ungültig. Fehlende Filter bedeuten keine Einschränkung. Beispiele: `client/client.py stations --no-is-active`, `client/client.py history --station-id ST-001 --from 2026-01-01T00:00:00Z --warning-level NORMAL` (mit Python aufrufen).

## Architektur und Regeln

Domain records → Repository (ConcurrentHashMap, CopyOnWriteArrayList) → FloodService → REST-Controller oder GrpcFloodService → ProtoMapper → generierte Nachrichten/Stubs → Client. Ein Simulator für alle Clients; neue Messungen werden nach Speicherung an Listener gemeldet. Vier Stationen, Niederschlag beeinflusst Wasserstand und Durchfluss, Batterie sinkt, inaktive/nicht betriebsbereite Stationen werden übersprungen. Historie maximal 2000 je Station. Warnstufen wie GK71; aktuelle Messungen älter als 60 Sekunden werden effektiv UNKNOWN. Historische Warnstufen bleiben erhalten. Warnungen nur aktuelle WARNING/CRITICAL. UNSPECIFIED ist kein Domänenzustand. Instant wird mit Sekunden und Nanosekunden übertragen. Die Ausgabe des Clients ist Text, die Übertragung binäres Protobuf.

Streaming: keine historischen Daten; pro Abonnement serialisierte Observer-Aufrufe, begrenzte Warteschlange (32), RESOURCE_EXHAUSTED bei Überlauf, Entfernung bei Cancellation/Deadline. Unary-Client mit Deadline. Fehlerzuordnung zentral in GrpcErrors.

Kompatible Vertragsänderung: optionales Feld Station.description = 9 hinzugefügt; alte Feldnummern unverändert, ältere Clients ignorieren das unbekannte Feld. Demonstration mit alten und neuen Stubs noch auszuführen.

## Prüfstatus

Build konnte in der Erstellungsumgebung nicht ausgeführt werden (Gradle-Download: UnknownHostException). Java- und Integrationstests sind nicht verifiziert. Python-Syntax geprüft, Laufzeit nicht geprüft. Screenshots und echte Konsolenausgaben nach lokalem Test ergänzen. Keine Erfolgsausgaben erfunden.
