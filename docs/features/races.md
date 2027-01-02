# Autorennen

[Alle Funktionen](../features.md) · Schalter: `races` · Befehl: [`/game race`](../commands.md)

- **Strecken:** vier fertige Kurse und eigene aus einer Zufallszahl. Jede Kurve hat mindestens 16 Blöcke Radius, damit auch 100 km/h passen. Bis zu 8 stehen gleichzeitig.
- **Autos:** geliehene Sportwagen mit festen 80 km/h, damit Zeiten vergleichbar sind. Niemand kann sie färben, einpacken oder mitnehmen, auch kein Admin.
- **Rennen:** Nur das nächste Tor zählt, und nur vorwärts. 60 Sekunden ohne Tor heißt raus, nach dem ersten im Ziel bleiben 60 Sekunden. Zeiten zählen in Ticks, ein langsamer
  Server ändert sie nicht. Im Ziel steht groß, ob man gewonnen hat, und die Zeit.
- **Rückweg:** Nach Ende, Absturz, Abbruch oder Tod geht es an den alten Platz zurück.
- **Einsatz** (`stakes/`, wie bei den [Runden](worlds.md#runden-mit-einsatz)): Jeder landet genau einmal im Topf oder beim Spieler. Offene Einsätze eines Absturzes gehen beim nächsten Start zurück. Was man verdient: [Preise und
  Verdienst](../economy.md#regeln).
- **Bestzeiten:** beste Runde je Spieler und fertigem Kurs (`TimedCourse`; auch das [Teichrennen](duck-town.md#bestzeiten) ist einer). In der Space Station hängen sie in der Rennecke im Südosten, gleich neben der [Spielecke](worlds.md#spielecke) mit Turbo. Beide entstehen nur, wo niemand etwas gebaut hat.

## Technik

- **Kurse** (`race/track`) sind Baupläne ohne Welt und ändern sich nie. Wer einen ändert, gibt ihm in `Course` eine neue Kennung, dann beginnen seine Bestzeiten von vorn.
- **Ort** (`RaceGround`): `TrackGround` baut eine Strecke in der Rennwelt, `PondGround` ist der [Teich von Quakenburg](duck-town.md#teichrennen). Warteraum, Menü dazu (`RoomMenu`), Einsatz und Ablauf sind für
  beide gleich, und niemand ist in zwei Rennen (`Drivers`).
- **Rennwelt** `space_races`: legt das Plugin selbst an, sie steht nicht in `worlds.json` und ist nach jedem Start neu. Gelöscht wird nur ein Ordner mit der Datei `cyberente-races`. Hat
  der Mond eine Inventar-Gruppe, gehört sie dazu.
- Der alte Platz steht am Spieler, bevor er zur Strecke kommt. Tabellen: [Datenbank](../configuration/database.md).
