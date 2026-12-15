# Theoriefragen GK72

1. **Was ist gRPC? Unterschied zu REST?** gRPC ist ein RPC-Framework: Ein Client ruft typisierte entfernte Methoden über Stubs auf. REST adressiert Ressourcen über URLs und HTTP-Methoden. Unser REST nutzt JSON/XML, gRPC Protobuf und Streaming. [1]
2. **HTTP/2?** Multiplexing mehrerer Streams über eine Verbindung, binäre Frames und Flow Control ermöglichen effiziente Kommunikation und Streaming. [1, 2]
3. **Protobuf und .proto?** Sprachunabhängiges Schema und binäres Serialisierungsformat. Die Datei definiert Nachrichten, Feldnummern, Enums und Dienste. [3]
4. **Generierter Java-Code?** Nachrichten, Builder, Serialisierung, Service-Basisklasse und Stubs werden generiert. Entwickler implementieren Geschäftslogik, Mapper, RPC-Methoden und Fehlerbehandlung. [4]
5. **Vier RPC-Typen?** Unary: eine Anfrage/eine Antwort. Server-Streaming: eine Anfrage/viele Antworten. Client-Streaming: viele Anfragen/eine Antwort. Bidirektional: beide Seiten streamen unabhängig. [1]
6. **Stabile Feldnummern?** Sie identifizieren Felder im Binärformat. Änderungen oder Wiederverwendung können alte Nachrichten falsch interpretieren. Entfernte Nummern reservieren. [3]
7. **Feldpräsenz?** Ohne explizite Präsenz kann ein ausgelassenes Skalarfeld nicht vom Standardwert unterschieden werden. optional erlaubt has-Methoden; false ist dann von ausgelassen unterscheidbar. [5]
8. **Statuscodes?** gRPC verwendet eigene Statuscodes wie INVALID_ARGUMENT und NOT_FOUND, typischerweise in HTTP/2-Trailern, nicht direkt HTTP-Statuscodes. [6]
9. **Deadline/Cancellation?** Deadline begrenzt die Aufrufdauer; Cancellation beendet einen nicht mehr benötigten Aufruf. Server muss Arbeit und Ressourcen freigeben. [7, 8]
10. **Channel, Stub, Interceptor?** Channel verwaltet Kommunikation; Stub bietet typisierte RPC-Methoden; Interceptor verarbeitet übergreifende Aufgaben wie Logging oder Authentifizierung. [1, 9]
11. **Browser?** Browser-JavaScript hat nicht die nötige Kontrolle über native HTTP/2-Frames und Trailer. gRPC-Web nutzt ein angepasstes Protokoll, oft mit Proxy. [10]
12. **Neuer RPC?** Vertrag erweitern, Code neu generieren, Servermethode implementieren, Clients und Tests aktualisieren. Alte Feldnummern beibehalten. [3, 4]
13. **Immer schneller?** Nein. Nutzlastgröße, Serialisierung, Verbindungswiederverwendung, Latenz, Parallelität und Streaming bestimmen die Leistung. Vergleich unter gleichen Bedingungen mit Durchsatz, Latenz und Ressourcenverbrauch. [11]

## Quellen (offizielle Dokumentation; URLs hier nicht live geprüft)
[1] https://grpc.io/docs/what-is-grpc/core-concepts/
[2] https://github.com/grpc/grpc/blob/master/doc/PROTOCOL-HTTP2.md
[3] https://protobuf.dev/programming-guides/proto3/
[4] https://grpc.io/docs/languages/java/generated-code/
[5] https://protobuf.dev/programming-guides/field_presence/
[6] https://grpc.io/docs/guides/status-codes/
[7] https://grpc.io/docs/guides/deadlines/
[8] https://grpc.io/docs/guides/cancellation/
[9] https://grpc.io/docs/guides/interceptors/
[10] https://github.com/grpc/grpc-web
[11] https://grpc.io/docs/guides/performance/
