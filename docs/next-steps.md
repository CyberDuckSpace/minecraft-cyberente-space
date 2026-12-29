# Offene Prüfungen

Ablauf und nächste Schritte stehen im Hauptrepo in
[docs/concepts/space.md](https://github.com/keksgauner/minecraft-cyberente/blob/master/docs/concepts/space.md), dort auch die
Entscheidungen (ADR).

## Zu prüfen: Bohrer und Mining-Laser

Schalter `mining_tools`, aus bis ein Admin ihn einschaltet. Geprüft mit Unit-Tests: Fläche, keine Kette durch die eigenen Events, abgebrochene Events, Glück, Werte, Preise, vorhandene `upgrades.json`.
Die Servertests (`MiningChecks`: Schalter, Item als Werkzeug, Regeln, Ziel des Strahls) sind geschrieben, aber noch nicht gelaufen.

Offen, mit echten Clients (Java und Bedrock) und auf Folia: Abbauen in und am Rand geschützter Zonen, Tempo beider Geräte (auf Bedrock rechnet Geyser), Risse und Strahl, Halten und Tippen,
Fläche an Wand, Boden und Decke, Erze der Planeten mit Glück, Verbessern an der Bank. Braucht das Pack mit `mining_drill` und `mining_laser`; in Core `own-menu-icons.txt` erneuern.

## Zu prüfen: Flugzeuge

Schalter `planes`, aus bis ein Admin ihn einschaltet. Geprüft mit Unit-Tests: Start, Gleiten, Landen und Bremsen auf 61 Blöcken, 2000 zufällige Flüge mit Anlauf, 1000 an
Weltgrenze und ungeladenen Chunks, Modelle, Preise. Servertests (`PlaneChecks`) laufen auf Paper 26.2, 26.3 und Folia: Schalter, Farben, Rezept, kein Flug.

Offen, mit echten Clients (Java und Bedrock), auf Paper und Folia: Gefühl beider Steuerungen, Rollen über Stufen und die Startbahn, Aufprall an Wänden, Weltgrenze, Tempo
130 km/h in neuem Gelände, Aussteigen in der Luft, Aussehen und Sitze mit und ohne Pack, Motor, schwere Fracht und Boxen im Frachtflugzeug, Treffer in geschützten Gebieten.

## Zu prüfen: Verdania

Schalter `verdania` und `verdania_animals`, aus bis ein Admin sie einschaltet. Geprüft mit Unit-Tests (Gelände, Pflanzen, Harz, Station, Sitz der Teile, Preise, Missionen).
Servertests (`PlanetChecks`, `LifeChecks`) laufen auf Paper 26.2 und 26.3. Die Rettung selbst braucht echte Spieler und hat keinen Servertest.

Offen, mit echten Clients (Java und Bedrock) und auf Folia: Aussehen bei Nacht, Dauer des Anlegens, Sitz der leuchtenden Teile (auf Bedrock vor allem beim
Hirsch, in liegenden und sitzenden Tieren), Rufe, Laser der Wilderer, Tiere zu Fuß und im Rettungsschiff, Lager im dichten Dschungel.
Braucht das Pack mit `silva`, `glow_resin` und den Tieren; in Core `own-menu-icons.txt` erneuern.

## Zu prüfen: Frachtboxen und Traktorstrahl

Schalter `cargo_boxes` und `tractor_beam`, aus bis ein Admin sie einschaltet. Geprüft mit Unit-Tests: Aufstellen und Einpacken mit zufälligen Ausfällen, Abstürzen
und Verlassen (2000 Durchläufe), Rechte, Reihenfolge der Antworten, Strahl. Servertests (`CargoChecks`, dazu `FreightChecks`)
laufen auf Paper 26.2, 26.3 und Folia, auch das SQL von `BoxDatabase` mit MariaDB.

Offen, im Spiel auf Paper und Folia, mit Java und Bedrock: Box tragen, hinten einladen, Strahl von UFO, Rettungsschiff und Frachter, Ausladen am Boden und in
der Luft, Ziel wählen und landen, Auftrag vom Aufgeben bis zum Lohn und mit abgelaufener Zeit, alte Verladekisten mit Inhalt und Auftrag, zwei Spieler an einer
Box, Schiff mit Boxen einpacken und auf dem anderen Server aufstellen, `kill -9` beim Einladen, Ausschalten mit stehenden Boxen, Aussehen mit und ohne Pack.

## Zu prüfen: Erde, Nether und End

Geprüft mit Unit-Tests (Baupläne: dicht, Wege frei, nichts schwebt; Portale, Tod, Schutz, Reiseziele). Servertests (`PlanetChecks`) laufen auf Paper 26.2 und 26.3.

Offen: wie lange das Anlegen den Server anhält, Lage der Stationen in echten Welten, Drache an der Kuppel, Portale mit echten Clients (Java und Bedrock).
Der Skin von Gaia ist im Pack auf `work/verdania`.

## Zu prüfen: Leben auf Mond und Mars

Geprüft mit Unit-Tests (Werte, Gruppen, Beute, Zielen, Meteoroiden). Servertests (`LifeChecks`) laufen auf Paper 26.2 und 26.3.

Offen, mit echten Clients (Java und Bedrock) und auf Folia: Laser der Plünderer (ausweichen, Deckung), Schwierigkeit allein und zu mehreren, Aussehen
mit und ohne Pack, Sitz des Anzugs auf der Kuh (auch auf Bedrock im Modell des Helms), Schauer, Zucht, Rostschaf und Panzerling im Rettungsschiff, Rettungsmission mit
`meteor_showers` und `moon_monsters`.

## Zu prüfen: Neue Missionen, Level und Tagesmission

Geprüft mit Unit-Tests (Level, Freischalten, Pause, Tagesmission, jeder Klick auf alte Knöpfe, Bauten am Ziel) und auf Paper
26.3 mit MariaDB und einem simulierten Spieler: Tabelle und `missions.json` der Vorversion, alle neuen Missionen einmal von der
Annahme bis zur Belohnung, Gegner bei Tag und beim Weggehen, Gefangene 100 Blöcke zu Fuß und in einem nachgebauten
Rettungsschiff (speichern, entfernen, neu erscheinen), Pause, doppelte Coins, ausgegebene Items (volles Inventar, Tod, Wegwerfen, Kiste, Endertruhe, Bündel, Werkbank).

Ebenso mehrere Missionen: annehmen, merken, wechseln, abbrechen, neu beitreten, Grenze von 5, Aufräumen am Ziel. Servertests auf Paper 26.2, 26.3 und Folia.

Offen, mit echten Clients (Java und Bedrock): Aussehen der Bauten und des Pakets (Modell „Fass“ auf Bedrock), wie schwer die
Kämpfe sind, ob Gefangene auf steilem Gelände und über Gräben mitkommen, zwei Spieler am selben Lager, Tageswechsel im Spiel, Wechsel
zwischen zwei Servern, Folia mit Spielern, Gefangene im echten Rettungsschiff, Menüs als Chat.

## Zu prüfen: Missionen scheitern, API und Admin-Befehle

Geprüft mit Unit-Tests, Servertests (Aufgabenart, Leiter und Mission aus einem anderen Plugin, alte `missions.json`, jeder Grund, `/mission admin` von der
Konsole für einen Spieler, der offline ist) und auf Paper 26.3 mit MariaDB und simulierten Spielern: Zeitlimit in der Seitenleiste, Ruhen,
Verlassen und Wiederkommen, Tod am Ziel und weit weg, toter Gefangener, zerstörter Frachter mit Container, Scheitern in der Party, Gefangener im
Rettungsschiff hinein und hinaus, Kühe leuchten nur für den Spieler mit der Mission.

Offen: echte Clients (Java und Bedrock) mit Leuchten, Funken und Titel, ob das unsichtbare Leucht-Tier auf Bedrock wirklich fehlt, Folia mit Spielern, zwei Server mit derselben Party,
ob 20 und 30 Minuten passen.

## Zu prüfen: Module im Raumanzug und Anzugbank

Geprüft mit Unit-Tests und auf Paper 26.3 mit MariaDB und simulierten Spielern: kaufen, einbauen, ausbauen, zu wenig Geld oder Kristalle, volles
Inventar, zwei Fenster gleichzeitig, jedes Modul mit Wirkung, Rucksack beim Ablegen, Tausch, Tod (mit und ohne Kopf), Verlassen, Stopp,
Absturz und zu zweit, Kopien, 32 KB, Ausschalten und Einschalten, ein nachgebauter Bedrock-Spieler, Absturz und Datenbank-Ausfall beim Kauf, ohne Geld
und ohne Mars. Servertests auf Paper 26.2, 26.3 und Folia.

Offen, mit echten Clients (Java und Bedrock): Aussehen von Anzügen, Rucksack, Modulen und Bank, Gefühl von Jetpack und Sprungdüsen, Scanner
auf Bedrock, Folia mit Spielern. Alle Preise und Stärken sind Vorschläge.

## Zu prüfen: Autorennen

Servertests (`RaceChecks`) laufen auf Paper 26.2 und 26.3, ohne Fahrer: Rennwelt anlegen und löschen, alle vier Strecken bauen und abbauen, Rennecke, Einsätze mit MariaDB
(diese auch auf Folia). Offen:

- Einschalten, während der Server läuft, und nach einem Neustart: Rennwelt da, Rennecke in der Lobby mit Auto und vier Tafeln.
- Allein auf Zeit und zu zweit, Java und Bedrock: Countdown, Tore, Rückwärtsfahren, Aussteigen und wieder einsteigen, `/race reset`, Ziel, Rückweg.
- Alle vier Längen und Aussehen ansehen: Bordsteine, Hügel mit Stufen, Tempo in den Kurven.
- Einsatz: Topf, Absage, Verlassen vor und nach dem Start, Server mitten im Rennen beenden.
- Verbindung trennen, `/kill` und Teleport im Rennen: Platz, Items und eigenes Fahrzeug sind danach wie vorher.

## Zu prüfen: Kampfanzug

Geprüft mit Unit-Tests (Werte, Preise, Laserschutz, Stufen je Material, alte `suit.json`, Verbessern, Platz auf der Bank bei Schließen, Verlassen, Tod, Stopp und anderer Welt, Kauf mit
verschwundenem Teil). Servertests (`SuitChecks`) laufen auf Paper 26.2, 26.3 und Folia.

Offen, mit echten Clients (Java und Bedrock) und auf Folia: Aussehen und Farben, Fenster der Bank, eingebaute Module verbessern (volles Inventar, voller Rucksack, Doppelklick), Absturz und Datenbank-Ausfall beim Kauf, zwei Spieler an einer Bank.

## Zu prüfen: Waffen und Strahlen aufrüsten

Schalter `upgrades`, aus bis ein Admin ihn einschaltet. Geprüft mit Unit-Tests (Werte, Preise, alte Items und Dateien, Stufen im Schiff beim Aufstellen, Färben und Einpacken, Kauf mit
verschwundenem Item, zweitem Klick und Ausschalten dazwischen, Bank bei Schließen, Verlassen, Tod und Stopp). Servertests (`UpgradeChecks`, `GunChecks`)
laufen auf Paper 26.2, 26.3 und Folia.

Offen, mit echten Clients (Java und Bedrock) und auf Folia: Kauf als Fenster und Liste, beladenes Schiff aufrüsten, Strahl mit 80 Blöcken, großes Monster halten und
schleudern (auch auf 32 Blöcke und über die Grenze einer Region), Fracht mit Kraft 3 allein und zu zweit, Absturz und Datenbank-Ausfall beim Kauf, Serverwechsel. Alle Werte sind Vorschläge.

## Zu prüfen: Flaggen aus CyberEnte

Bis CyberEnte 3.11.6 gehörten sie dorthin (User, 2026-12-28: alle Extras in Space). Geprüft mit Unit-Tests und auf Paper 26.3 mit MariaDB und
simulierten Spielern, vom Stand CyberEnte 3.11.6 und Space 0.2.10 aus: Flaggen an Zaun, Säule und Wand, gestreckt und mit eigenem Entwurf, Items in Inventar und
Kiste, eigene Grenzen und Texte, Rechte, `/give`, Menü, Hilfe, Schalter, gelöschte Welt; mit Flaggen aus vor dem Update und als neue Installation. Auch die
gemischten Stände in beiden Reihenfolgen: Neues Space neben CyberEnte 3.11.6 lässt ihm die Flaggen (im Log stehen Warnungen zu doppelten Rechten und zum
Hilfe-Thema), neues CyberEnte neben Space 0.2.10 lässt sie ruhen. Offen: echte Clients (Java und Bedrock), Folia mit Spielern.

## Zu prüfen: Wind für Flaggen

Schalter `flag_wind`, aus bis ein Admin ihn einschaltet; Verhalten im [Konzept](concepts/flags.md#wind). Geprüft mit Unit-Tests (Richtung, Tempo, Weg um
Hindernisse, Abstand vom Mast) und auf Paper 26.3 mit simulierten Spielern an jeder Art von Mast, frei, unter der Spitze, gestreckt und mit Block daneben: aus
wie bisher, ein- und ausschalten, Gewitter, weggehen und wiederkommen, Neustart, neue Wand neben dem Mast, Abschlagen am gedrehten Tuch, Richtung des Bedrock-Modells
in den Daten. Pakete je Flagge: 225 Updates der 45 Displays pro Sekunde mit und ohne Wind, dazu mit Wind etwa eins pro Sekunde für die Klickflächen.
Servertests auf Paper 26.2, 26.3 und Folia, dort ohne Spieler. Offen, mit echten Clients (Java und Bedrock): Aussehen beim Drehen, ob das
Bedrock-Modell weich dreht, Folia mit Spielern.

## Zu prüfen: Missionen in der Party

Geprüft mit Unit-Tests und auf Paper 26.3 mit MariaDB und drei simulierten Spielern: Warnung beim Beitreten, gemeinsam und jeder
für sich, gleichzeitig abgeben, annehmen und reparieren, 60 gleichzeitige Schritte auf die Datenbank (genau eine Belohnung je
Spieler), Tagesmission, neue Mission mit Rückfrage, Einstellung `missions`, Abbrechen, Verlassen, Hinauswerfen, Leiter geht,
Auflösen, offline beim Abschluss, anderer Planet, gesperrte Mission, Piraten, Gefangene, Fracht, Neustart mittendrin, Update von
0.2.10 mit laufender Mission, Party wieder ausgeschaltet. Servertests auf Paper 26.2, 26.3 und Folia.

Offen: echte Clients (Java und Bedrock), Folia mit Spielern, zwei Server mit derselben Datenbank, Wechsel zwischen Servern
während der Mission, Mondkühe und Signalkette zu mehreren, Ausfall der Datenbank mittendrin.

## Zu prüfen: Raketen, neue Trefferregeln und Tasten im Kampfauto

Geprüft mit Unit-Tests und auf Paper 26.3 mit simulierten Spielern, einer davon als Bedrock-Spieler: Zubeißen und Hupe im Kampfauto auf getrennten
Tasten und mit `/vehicle`, Hupe in Auto und Boot, Farbe beim Fahren; Raketen auf Spieler, Dorfbewohner und den eigenen Hund, Wand, Glas bleibt heil, Nachladen,
Munition, Mitflieger, PvP aus, Kreativmodus, Party mit und ohne Schaden, `spawn-protection`, Lobby, Ausschalten und Verlassen im Flug, Rezept.
Servertests (Paper 26.2, 26.3 und Folia) prüfen nur Schalter, Rezept und Spawnschutz.

Offen: echte Clients (Java und Bedrock), vor allem Aussehen und Neigung der Rakete auf Bedrock; Treffer aus schneller Fahrt und mit Verzögerung,
Folia mit Spielern, geschützte Gebiete auf Mond und Mars mit Raketen, Schutz-Plugins, Kauf im Shop, `/vanish`.

## Zu prüfen: Gravitationslaser und schwere Fracht

Geprüft mit Unit-Tests und auf Paper 26.3 mit MariaDB und drei simulierten Spielern, einer davon als Bedrock-Spieler: Container vom Start
bis zur Belohnung, Triebwerk zu zweit in der Party (ein Mitglied geht und kommt wieder), Satellit im Frachter vom Mond zum Mars, fremde
Spieler, Wand, geschützte Zone, Mausrad, Tippen auf Bedrock. Dazu Verlassen, Tod, Weltwechsel, entladener Chunk, gelöschte Teile, Abbrechen,
Ausschalten, eingepackter Frachter, normaler Stopp beim Halten und `kill -9` mit beladenem Frachter: Danach gab es das Objekt genau einmal.
Nach dem Flug wurde der Frachter für den Test neben die Markierung versetzt, nicht geflogen. Servertests auf Paper 26.2, 26.3 und Folia, dort
nur Schalter, Hinsinken und Verschwinden.

Offen: echte Clients (Java und Bedrock), vor allem Höhe und Aussehen des Modells auf Bedrock, der Strahl und wie flüssig es sich bewegt;
Folia mit Spielern, drei Laser am Satelliten, ein zerstörter Frachter, die Grenze von 30 Minuten, feste Plätze in `missions.json` im Spiel, der
Kauf im Shop, zwei Server mit derselben Datenbank.

## Zu prüfen: Waffen

Geprüft mit Unit-Tests, Servertests (mit Monstern als Schützen) und auf Paper 26.3 mit drei simulierten Spielern, einer davon als
Bedrock-Spieler: Schießen, PvP, Party, Greifen, Schleudern, Verlassen, Tod, Weltwechsel und die geliehene Laser Gun.

Offen: echte Clients (Java und Bedrock), vor allem Haltung von Laser Gun und Lasergewehr, Strahl und wie flüssig das Monster folgt; Folia mit Spielern,
Schutz-Plugins, der Kauf im Shop.

## Zu prüfen: Luft, Gang, Schutz und UFO-Strahl

Geprüft mit Unit-Tests (Station, Gang und Lecks am Bauplan) und auf Paper 26.3 mit simulierten Spielern: Luft in Station, Gang und
eigenem Raum, Loch in der Kuppel und Reparatur, Schutz und `/build`, Abgabe der Kuh-Mission, Blitz, Festhalten im Flug, Einsaugen. Der
Rechtsklick mit leerer Hand auch im Java-Client. Offen: Aussehen der Partikel und des Gangs, Bedrock-Clients, Folia mit Spielern.

## Zu prüfen: Geschützte Zonen und ihre Grenze

In der Basis und 30 Blöcke darum ist alles fest (User, 2026-12-28), Benutzen und Ernten gehen. Geprüft mit Unit-Tests und auf Paper 26.3 mit simulierten
Spielern: jeder Block der Mondstation, Setzen, Feuer, Wasser, Bilder, Rüstungsständer, Axt, Kessel, Schilder (mit `/build` geht dasselbe), Türen mit Knopf,
Druckplatte, Kiste, Geräte, Ernte, UFO auf der Landebahn; dazu Linie und Meldung an zwölf Stellen auf Mond und Mars. Servertests auf Paper 26.2, 26.3 und Folia.
Die Linie ist jetzt eine Wand aus Partikeln, jeder schaltet sie in `/settings` für sich ab.
Offen, mit echten Clients (Java und Bedrock): Aussehen der Wand, auch in Fahrzeugen und hoch in der Luft, und Folia mit Spielern. Was Spieler dort früher gebaut haben, kann nur
noch ein Admin mit `/build` abbauen.

## Zu prüfen: Lufterzeuger und Luftleitungen

Geprüft mit Unit-Tests (Suche, Grenzen, Bauplan in jeden Raum und in den Gang in allen vier Richtungen) und auf Paper 26.3 mit simulierten Spielern:
aus wie bisher, Welten der Vorversion nachgerüstet samt geänderten Blöcken von Spielern, Luft in jedem Raum auf Mond und Mars, eigene Räume mit
Gerät, Leitung an der Tür vorbei und im Freien, Abbauen, Axt, Explosion, Kolben, Löcher, Umschalten, Neustart,
unterbrochenes Nachrüsten, kein freier Platz für das Gerät. Servertests auf Paper 26.2, 26.3 und Folia, dort
auch Trichter, Werfer und Redstone am Gerät.
Offen, mit echten Clients (Java und Bedrock): Aussehen von Gerät und Leitungen in den Stationen, Craften, Folia mit Spielern (dort nur ein Raum ohne
Spieler geprüft, keine Station).

## Zu prüfen: Flügel, Nebenbasen und kaputte Basen

Geprüft mit Unit-Tests (Baupläne dicht, Möbel, Abstände, Namen, Schäden, Beute) und auf Paper 26.3 mit MariaDB und einem simulierten Spieler: Nebenbasis
entdecken, Warp vorher und nachher, Abbauen, Lager und Endertruhe, Fass, Space Coin beim Öffnen und beim Abbauen der Kiste, beide Missionen bis zur
Belohnung, Neustart, Schalter aus und an. Servertests auf Paper 26.2, 26.3 und Folia, dort ohne Welten: Flügel an fertigen Stationen und neben
einem Haus, Luft in jedem Raum, Schutz, Welt neu laden. Neue Welten auf Paper 26.3 mit 38 Stationen (12 Mond, 26 Mars): alle bekamen beide Flügel.

Offen: echte Clients (Java und Bedrock: Aussehen, Betten), Folia mit Stationen und Basen, Welten der Live-Server, viele neue Chunks auf einmal, zwei
Spieler an einer Kiste. `/warp` meldet „kein freier Platz“, wenn die Chunks am Ziel genau dann entladen werden (10 Sekunden, nachdem der Letzte weg
ist); beim nächsten Versuch geht es. Das liegt an `Arrival` in CyberEnte und gilt für alle Warps.

## Zu prüfen: Startbahn, Landeplätze, `/bases` und Turm

Geprüft mit Unit-Tests, Servertests und auf Paper 26.3 mit einem simulierten Spieler: Bahn auf Mond und Mars, Landeplätze der Nebenbasen, Turm mit
Schaltpult, `/bases`, der Kompass (Kiste, Trichter, Amboss, Rahmen, Wegwerfen, Kopie, Tod, Verlassen, Weltwechsel, Ankunft), Fahrzeuge aller Arten weichen
beim Hinstellen aus.
Offen: echte Clients (Java und Bedrock: Aussehen, Nadel des Kompasses auf Mond und Mars), Folia mit Stationen, Welten der Live-Server.
Fertige Mondstationen behalten ihren alten Laser, fertige Nebenbasen bleiben ohne Landeplatz.

## Zu prüfen: Lager in den Stationen

An das Lager kommt man nur in geschützten Basen; kaputte Basen haben nur Beute in normalen Kisten (User, 2026-12-28). Items für einen Spieler legen
andere Teile mit `StorageService.put` in sein Lager, auch wenn er offline ist.

Geprüft mit Unit-Tests (Einräumen ohne Verlust, Preise, Reihenfolge der Datenbank, Plätze der Kisten) und auf Paper 26.3 mit MariaDB und simulierten Spielern:
aus wie bisher, zwei Spieler an einer Kiste, beide Stationen, Endertruhe, Kaufen mit genug und zu wenig Geld und mit zwei Klicks, volle Fächer, alte Kisten,
andere Welten, Weltwechsel, Verlassen und Tod mit Items an der Maus, Ausschalten, Stopp und Absturz (`kill -9`) bei offenem Lager, Datenbank gestoppt und
angehalten, unlesbarer Inhalt, Lieferungen an Spieler, die offline sind, Menü als Kiste. Servertests auf Paper 26.2, 26.3 und Folia, dort ohne Stationen.

Neu, geprüft mit Unit-Tests und Servertests, nicht mit Spielern: Lagerräume in neuen Stationen, Reihen und Seiten, Preise aus
`config.json`, alle Menüs über Core, die Stationskiste (Schalter `station_chest`: Klicks, zwei Server, Absturz, Verlauf, Text darüber).

Offen: echte Clients (Java und Bedrock: Fenster, Ziehen und Doppelklick, Aussehen der Lagerräume), zwei echte Server mit derselben Datenbank (nur die Sperre ist
geprüft), Kicken, Folia mit Spielern.

## Zu prüfen: Auktionshaus und Abholaufträge

Schalter `auction` und `pickup_orders`, aus bis ein Admin sie einschaltet. Feste Preise ohne Gebote, Gekauftes und Abgelaufenes ins Lager, Lohn vorher
hinterlegt (User, 2026-12-28).

Geprüft mit Unit-Tests (Grenzen, Eingaben, Reihenfolge beim Bezahlen) und Servertests mit MariaDB: viele Käufer und Fahrer auf zwei Servern zugleich, Kaufen,
Zurücknehmen und Ablaufen zugleich, jeder Schritt einmal abgebrochen. Dazu auf Paper 26.3 mit simulierten Spielern (einer wie von Bedrock): verkaufen, suchen,
kaufen mit zwei Klicks, volle Shulkerkiste, Grenzen, Admin, Verlassen beim Verkaufen, Datenbank gestoppt, Verladekiste mit Explosion, Trichter und Kopie, Auftrag bis
zur Lieferung in Station und Nebenbasis, Auktionator, sechs Abstürze (`kill -9`) bei verlangsamter Datenbank, fünf davon mit reserviertem Kauf. Danach war die
Summe aller Items und des Geldes immer gleich. Eine offene Auszahlung und eine halbe Lieferung traf kein Absturz, das prüfen nur die Servertests. Servertests auf Paper
26.2, 26.3 und Folia.

Der Frachter stand dabei nur da, geflogen ist ihn niemand. Offen: echte Clients (Java und Bedrock: Fenster mit vielen Knöpfen, Zeit und Lohn beim Aufgeben wählen, Eingabe des Preises, Figur des
Auktionators), Fliegen mit Fracht, Folia mit Spielern, zwei echte Server mit derselben Datenbank.

## Zu prüfen: Lobby

Geprüft mit Unit-Tests (Bauplan, Generator, Schutz) und auf Paper 26.3 ohne Spieler: `/worlds generate lobby NORMAL LOBBY`
nur bei eingeschaltetem Schalter, fester Boden und Licht am Spawn, Biom `cyberente:lobby`, weit draußen nichts. Offen, mit
echten Clients: Aussehen der Station und des Himmels (Java und Bedrock), Schutz und Rückholen im Spiel, Folia, Welt aus der
`bukkit.yml`.

Als Hauptstation (`lobby_home`), geprüft auf Paper 26.2 und 26.3 mit simulierten Spielern: Beitritt aus jeder Welt, Tod und Krankenstation,
Zurückschleudern, `/setspawn`, feste und eigene Warps, Warps je Welt, Reittier beim Beitritt, auch unter Last. Servertests auch auf Folia, dort ohne Spieler. Offen: echte Clients.

## Zu prüfen: Raumanzug

Geprüft mit Unit-Tests und auf Paper 26.2 und 26.3 ohne Spieler: Items, Rezepte, Schalter, Attribute, Übernahme der
Verzauberungen, Aussehen mit und ohne Pack an den Daten. Offen, mit echten Clients: Aussehen am Körper (Java und Bedrock),
Tempo beim Abbauen (auch Mondkristall-Erz und Bedrock), Craften an Werkbank und Crafter, Rezeptbuch, Wechsel des Aussehens
beim Laden des Packs, Folia.

## Zu prüfen: Seitenleiste

Geprüft auf Paper 26.3 mit simulierten Spielern (Weltwechsel, Geld, AFK, `/vanish`, `/team`, fremdes Scoreboard, Schalter,
Ausblenden) und einem Java-Client mit und ohne Pack. Offen: Bedrock-Clients.

## Zu prüfen: Lichter auf Bedrock

Geprüft mit Unit-Tests und auf Paper 26.3 mit simulierten Spielern: Tag, Nacht, Bremsen vorwärts und rückwärts, Aussteigen beim Rollen,
Spiel verlassen, Einpacken, Ausschalten, neuer Zuschauer, Raumauto, Boot, Späher und Jäger; je Wechsel ein Paket, Java-Spieler
bekommen keines. Servertests auf Paper 26.2, 26.3 und Folia. Das Aussehen nur in gerechneten Vorschauen des Packs.
Offen, mit einem echten Bedrock-Client über Geyser: ob das Modell den Zustand liest (`q.skin_id`, siehe
[Autos](concepts/cars.md#lichter)), Richtung und Helligkeit der Lichtkegel, Schein auf der Straße, Bremslichter am Tag, Wolken aus dem
Auspuff, kleine Flamme der Schiffe, Felgen von außen.

## Zu prüfen: Autos als Item

Geprüft auf Paper 26.2 mit simulierten Spielern: Item holen, hinstellen, fahren, mitfahren, umlackieren, zwei packen
gleichzeitig ein, volles Inventar, Kreativmodus, Rammen, Zubeißen, Verlassen und Tod beim Fahren, Schalter, Chunk entladen und laden, Blitz, Loch
bis ins Nichts, Limit je Chunk, unbekanntes Modell, Neustart mitten in der Fahrt, Rezept. Auf Folia: Laden, Schalter und Entfernen. Geyser 2.13
liest die Zuordnungen des Packs ohne Fehler. Offen, mit echten Clients: Aussehen aller Modelle (Java und Bedrock), Klickflächen, ob
der Fahrer auf Bedrock links sitzt und die schrägen Teile richtig herum stehen, das Maul des Kampfautos beim Zubeißen, Fahren und Zubeißen auf Folia.

## Zu prüfen: Mondkristalle und Mission (0.1.3)

Geprüft auf Paper 26.2 mit MariaDB und einem simulierten Spieler: Erz in neuen Chunks, Abbau mit Eisen- und Holzspitzhacke und
Axt, Mission annehmen, in Teilen abgeben, Mehrfachklick, Belohnung der ersten Stufe, zu weit weg, Schalter, Neustart,
Datenbank-Ausfall. Geyser 2.13 liest die Zuordnungen ohne Fehler. Offen: Aussehen von Erz und Kristall mit echten Clients
(Java und Bedrock), Abbau mit hohem Ping (der Client rechnet kurz mit dem weichen Block), Missionsmenü auf Bedrock, Stufe 2
und 3 im Spiel, volles Inventar, Folia.

## Zu prüfen: Marserz, Mondkühe retten, Sonde bergen

Geprüft auf Paper 26.3 mit MariaDB und simulierten Spielern: alte `missions.json` mit eigenen Einträgen, Erz in neuen
Mars-Chunks abbauen, erste Stufe Marserz auf dem Mars, zwei Kühe mit Weizen 80 Blöcke bis durch das Tor geführt, Sonde in einer
schon erzeugten Mondwelt, fremder Spieler, Datenspeicher verloren, Stufe 2 mit zwei Sonden, Neustart, Verlassen mitten in der
Rettung, Schalter, Seitenleiste. Offen: echte Clients (Java und Bedrock) mit Aussehen von Erz, Sonde und Datenspeicher, Kühe an
der Leine und auf Bedrock (dort leuchten sie nicht, nur der Name hilft), Schwierigkeit der Meteoroiden, zwei Herden zugleich,
Folia mit Spielern.

## Zu prüfen: Boote (0.2.6)

Geprüft auf dem Testserver (Paper 26.2, 26.3, Folia): Ein gespeichertes Boot steigt an die Oberfläche und bleibt dort. Mit
simulierten Spielern: aufs Wasser stellen, zu zweit fahren (54 km/h), ausrollen, am Ufer anhalten, aussteigen, einpacken. Offen: echte
Clients (Java und Bedrock) mit Aussehen, Höhe im Wasser, Kurven, Wasserfällen und Strömung.

## Zu prüfen: Schalter und Umzug (0.1.1)

Geprüft auf Paper 26.2 mit einem simulierten Spieler: Mond und Mars anlegen, Station, Schwerkraft und Spielmodus, Auto,
UFO-Flug zum Mond, Item-Rückgabe, Laser setzen, jeder Schalter außer `meteoroids` an und aus (auch im UFO-Flug und offline), Neustart. Offen: echte
Clients (Java und Bedrock), Menüknopf beim Umschalten, Folia.

## Zu prüfen: Hühner und Zufallsrezepte (0.1.2)

Geprüft auf Paper 26.2 mit einem simulierten Spieler: Umstieg von CyberEnte 3.10.8 (gleiche Vertauschung, Entdeckungen
bleiben), Werkbank, Shift-Klick abgelehnt, Endertruhe gesperrt, `/recipes`, Huhn beschwören, alle drei Schalter. Offen: Crafter, 2×2-Feld,
Strg+Q, Portale (Spieler, Items, Mobs), Shulkerkiste färben und Werkzeug reparieren, echte Clients (Java und Bedrock), Folia.
Welt anlegen: `/worlds generate chaos NORMAL NONE`, `/worlds groups add chaos`, `/worlds group chaos add chaos`,
`/recipes reshuffle chaos`.

## Zu prüfen: Mond (3.9.8, 3.10.0, 3.10.1)

Im Spiel noch nicht getestet: Aussehen und Zugänge der Raumstation, Sitz des Kuhhelms (Java und Bedrock, Bedrock-Höhe im
Pack in `scripts/generate_cow_helmet.py`), Raumauto bei 100 km/h auf unebenem Gelände.

Neues Gelände, Meteoroiden und Laser (ADR-046), im Spiel ungetestet (auf dem Paper-Testserver geprüft: Start mit Datapack, vier Biome, Station, Strukturen mit Beute): Aussehen von
Gelände, Biomen und schwarzem Himmel (Java und Bedrock); Strukturen und Beute; Flug, Krater und Schaden der
Meteoroiden; Laser setzen, Status und Schuss; Laser der Station; Laser-Kopf mit Pack und auf Bedrock (Höhe im Pack in
`scripts/generate_laser_head.py`, `BEDROCK_Y_OFFSET`). Vorher den Server ganz neu starten und die Mondwelt neu anlegen.

Strukturen als Datapack (ADR-047, 3.10.1): In 3.10.1 wurden sie gefunden, aber nicht gebaut (Dekorationsschritt
fehlte, in 3.10.2 behoben); Chunks aus 3.10.1 bleiben leer. Die Korrektur ist nur gebaut und mit Unit-Tests geprüft: Serverstart mit dem Datapack, `/locate structure cyberente:moon_*`, Höhe und Drehung der Strukturen auf
dem Gelände, Beute in den Truhen, keine Struktur an der Station.

## Zu prüfen: Shop

Geprüft auf Paper 26.3 mit MariaDB und simulierten Spielern: Nova in den Stationen und mit `/npc create shop`, eine mit 0.2.10 aufgestellte nach dem Update, Name, Skin und Entfernen mit `/npc`, `npc` in Core aus, Kaufen in jeder Menge, zu wenig Geld, volles
Inventar vor und während der Zahlung, alte Fenster, Verlassen beim Kauf, Datenbank-Ausfall, Schalter, Rechte, Server ohne Geld. Servertests auch auf 26.2
und Folia. Offen, mit echten Clients: Aussehen von Nova (Java und Bedrock) und des Menüs.

## Zu prüfen: Angebot der NPCs und Preise

Geprüft mit Unit-Tests (Wahl, weggefallene Basis, eigene Angebote, Preise gegen Rezepte, Sicherung der alten Datei). `ShopChecks` mit `/shop reset`
laufen auf Paper 26.2, 26.3 und Folia. Offen, mit Spielern: `/npc create` und `/npc set` mit Vorschlägen, Menü beim Schleichen (Java mit und ohne Pack, Bedrock), Nova und Vega dicht nebeneinander,
Nebenbasis mit eigenem Angebot, wie lange die Missionen wirklich dauern.

## Zu prüfen: Verkaufen, Shops der Stationen, eigenes Werkzeug

Schalter `selling`, `station_shops`, `own_gear`, aus bis ein Admin sie einschaltet. Geprüft mit Unit-Tests (Bezahlen genau einmal, Ausfall,
Tageslimit, volles Konto, Preise, Orte). Servertests
(`ShopChecks`) laufen auf Paper 26.2, 26.3 und Folia: Buchung und Tageslimit auf zwei Servern, Nova und Vega (nicht auf Folia); `station_shops` und `own_gear` haben keinen. Offen: alles mit Spielern, Java und Bedrock, Paper und Folia: Fenster schließen,
Tod (mit und ohne `keepInventory`, Kopf), Weltwechsel, Verlassen, Absturz und Stopp mit Sachen im Fenster und an der Maus, volles Inventar, zwei Server, Datenbank-Ausfall. Der Skin von Vega
(`entity/npc/vega`) fehlt noch im Pack: Ohne ihn sehen Java-Spieler mit Pack dort eine fehlende Textur, also erst das Pack, dann `selling`.

## Zu prüfen: Wachen

Schalter `guards` und `safe_zones`, aus bis ein Admin sie einschaltet. Geprüft mit Unit-Tests und Servertests (`GuardChecks`, auf Paper 26.2, 26.3 und Folia). Offen: Aussehen beim
Auftauchen und Versinken (Java und Bedrock, vor allem im Boden und die Drehung beim Zielen), Wachen in engen Räumen, viele Monster zugleich, Chunk entladen, Neustart, Folia mit Spielern.
## Zu prüfen: Kampfauto als eigene Entity auf Bedrock

Schalter `bedrock_cars`, aus. Ein- und Ausschalten: [concepts/cars.md](concepts/cars.md#eigene-entity-für-bedrock). Geprüft auf Paper 26.3 mit Geyser 2.12.2 und einem
Protokoll-Client, der nichts zeichnet: Ersetzen, Farbe, Tempo, Maul, Licht, Bremse, Schalter aus und an, weggehen und wiederkommen, Entfernen, ohne Erweiterung. Offen, nur am Gerät:
Aussehen und Höhe, Sitz des Fahrers, Drehrichtung und Lenkung, Räder, Material der Lichter, Auspuff, Treffer und Einsteigen durch Antippen, Ruckeln. Die Prüfung, ob ein Spieler das
Pack hat, lief nur in Unit-Tests. Danach entscheiden, ob die anderen Fahrzeuge folgen.

## Zu prüfen: Kampf-Sachen und Panzerwagen

Schalter `combat_gear` und `armored_car`, aus bis ein Admin sie einschaltet. Geprüft mit Unit-Tests (Werte, Preise und Ersatz im Shop, Wegstoßen, Tasten, Schutz, Modell). Servertests
(`CombatChecks`) laufen auf Paper 26.2, 26.3 und Folia: Craften mit Verzauberung, Laser gegen beide Schilde, Schalter von `combat_gear`. Offen: alles mit Spielern auf Java und Bedrock, vor allem Schild und Med-Kit auf Bedrock, Ration
essen auf Bedrock, Blick aus dem Panzerwagen, Drehen des Turms (mit Pack, ohne Pack, mit Mod), Zielen und Raketen während der Fahrt, Folia. Auf Servern mit eigener `shop.json` die Einträge von Hand ergänzen.

## Zu prüfen: UFO und Raumschiffe

Geprüft auf Paper 26.3 mit simulierten Piloten: Fliegen, Aussteigen, Laderaum, Boxen, Laser, Strahl und Tiere, Hupe, Plätze auf Bedrock,
`/vehicle` im Raumschiff, Reisen zu Mond, Hauptstation und Erde, Neustart mit Ladung. Servertests auf Paper 26.2, 26.3 und Folia.

Offen, mit echten Clients: Flug von Hand und Neigung (Java und Bedrock), Aussehen von Pack-Modellen, Icons, Blitz, Strahl, Lasern und
Landeplätzen, Höhe auf Bedrock (`BEDROCK_Y_OFFSET` in `scripts/generate_ufo.py` und `scripts/generate_ships.py` im Pack), Laderaum und Wahl der Werkzeuge auf
Bedrock, Welten mit eigenem Inventar. Auf Bedrock: Antippen der Plätze 2 bis 6 im
echten Client, auch mehrmals hintereinander denselben. Auf Folia: Reise zwischen den Welten, Traktorstrahl und Laderaum mit Spielern. Stürzt der Server
genau beim Weltwechsel ab, kann ein Raumschiff samt Ladung wie bei Vanilla-Portalen doppelt sein oder fehlen, weil beide Welten einzeln gespeichert werden.
