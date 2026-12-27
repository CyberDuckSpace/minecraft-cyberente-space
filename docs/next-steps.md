# Offene Prüfungen

Ablauf und nächste Schritte stehen im Hauptrepo in
[docs/concepts/space.md](https://github.com/keksgauner/minecraft-cyberente/blob/master/docs/concepts/space.md), dort auch die
Entscheidungen (ADR).

## Zu prüfen: Lobby

Geprüft mit Unit-Tests (Bauplan, Generator, Schutz) und auf Paper 26.3 ohne Spieler: `/worlds generate lobby NORMAL LOBBY`
nur bei eingeschaltetem Schalter, fester Boden und Licht am Spawn, Biom `cyberente:lobby`, weit draußen nichts. Offen, mit
echten Clients: Aussehen der Station und des Himmels (Java und Bedrock), Schutz und Rückholen im Spiel, Folia, Welt aus der
`bukkit.yml`.

## Zu prüfen: Raumanzug

Geprüft mit Unit-Tests und auf Paper 26.2 und 26.3 ohne Spieler: Items, Rezepte, Schalter, Attribute, Übernahme der
Verzauberungen, Aussehen mit und ohne Pack an den Daten. Offen, mit echten Clients: Aussehen am Körper (Java und Bedrock),
Tempo beim Abbauen (auch Mondkristall-Erz und Bedrock), Craften an Werkbank und Crafter, Rezeptbuch, Wechsel des Aussehens
beim Laden des Packs, Folia.

## Zu prüfen: Seitenleiste

Geprüft auf Paper 26.3 mit simulierten Spielern (Weltwechsel, Geld, AFK, `/vanish`, `/team`, fremdes Scoreboard, Schalter,
Ausblenden) und einem Java-Client mit und ohne Pack. Offen: Bedrock-Clients.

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

## Zu prüfen: UFO (ADR-048, 3.10.3)

Nur gebaut und mit Unit-Tests geprüft, noch auf keinem Server gestartet: Rezept und Einsteigen, Flug von Hand (Java
und Bedrock), Drehung der Unterseite und Neigung des Rumpfs (Pack-Modell und Block-Displays; ob beide gleich herum
neigen, ist nur hergeleitet), Mitflieger, Reise zum Mond und zurück mit Mitfliegern, Landung neben der Station und
am Startplatz, Item-Rückgabe (Aussteigen, Tod, Quit, Neustart), Welten mit eigenem Inventar, Fallschaden beim Aufsetzen und Aussteigen in der Luft, Decken über dem UFO. Folia: Der
Server meldet dort keinen Weltwechsel, die Mond-Schwerkraft folgt bis zu 1 s später. Im Pack sind Höhe
auf Bedrock (`BEDROCK_Y_OFFSET` in `scripts/generate_ufo.py`), Glaskuppel und Dreh-Animation ungesehen (Pack 3.0.10).
