# Implementierungsprotokoll

1. GK71-Quellcode aus ZIP übernommen; REST und vier Stationen erhalten.
2. Vorhandene Gradle-Erweiterung für Protobuf und gRPC übernommen; JavaClient-Task ergänzt.
3. Versionierten Vertrag mit sechs RPCs und optionalen Filtern erstellt.
4. FloodService um Listener, Aktualitätsprüfung und aufsteigende Historie erweitert.
5. ProtoMapper und zentrale Fehlerzuordnung erstellt.
6. Unary-RPCs und begrenzte Streaming-Abonnements implementiert.
7. gRPC-Netty-Server als Spring-Bean auf Port 9090 eingerichtet.
8. Python-CLI und Java-Demo erstellt.
9. In-Process-Integrationstests ergänzt.
10. README, Theorieantworten und KI-Protokoll erstellt.

## Probleme und offene Prüfung
Gradle 8.7 konnte wegen fehlender Netzwerkauflösung in der Erstellungsumgebung nicht heruntergeladen werden. Daher keine bestätigte Kompilierung oder Testausführung. Der Deadline-Test prüft eine bereits abgelaufene Frist, nicht eine absichtlich verzögerte Serveranfrage. Vollständige Slow-Client-, Filter- und Kompatibilitätsprüfung steht noch aus. Python-CLI verwendet einen Channel pro Programmaufruf, nicht pro RPC innerhalb desselben Aufrufs.

## Nach lokalem Test ergänzen
- Screenshot Build und Testreport
- Konsolenausgabe stations/latest/history/alerts
- Live-Stream mit mindestens zwei Messungen und Abbruch
- Fehlerfälle unbekannte Station, ungültiges Limit
- Demonstration Domänenobjekt, Protobuf-Textausgabe und Python-Ausgabe
- Kompatibilitätstest alter/neuer Vertrag
- GitHub-Link

## Reflexion
Die bestehende Geschäftslogik bleibt zentral; die größte neue Herausforderung ist die Lebensdauer eines Streams und die Synchronisation der Observer. Die tatsächlichen lokalen Probleme und Testergebnisse müssen nach Ausführung ergänzt werden.
