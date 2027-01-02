# Hilfe für Spieler

Die Texte stehen nur in `src/main/resources/storage/help.json`, im Spiel zeigt sie `/cyberente help <thema>`. Hier nur, was es gibt. Ist eine Funktion aus, fehlen ihr Thema und ihre Zeilen.
`HelpTopicsTest` prüft die Datei.

**Aufbau:** Jedes Thema hat `group` (wo es steht), `order` (Platz in der Gruppe, klein zuerst) und `lines`. Eine Zeile mit `"type": "section"` ist eine Überschrift, `feature` daran gilt für
alle Zeilen darunter. Das Wichtigste kommt in den ersten Abschnitt: Ab vier Abschnitten zeigt das Menü nur ihn, die anderen sind Knöpfe.

| Thema | Auch | Worum es geht |
|---|---|---|
| `vehicle` | `fahrzeug`, `boot` | Autos und Boote: hinstellen, fahren, Besitzer, Farbe, Hupe, Panzerwagen |
| `races` | `rennen` | Autorennen, `/game race` |
| `ufo` | `raumschiff` | fliegen, reisen, Strahl und Blitz |
| `ships` | `raumschiffe` | Späher, Rettungsschiff, Frachter, Jäger |
| `planes` | `flugzeug`, `flugzeuge` | Flugzeuge und die Startbahn |
| `moon` | `mond` | Mond, Luft, draußen ohne Anzug, Meteoroiden, Abwehr-Laser |
| `mars` | – | Mars, sein Erz und seine Bewohner |
| `earth` | `erde`, `nether`, `end` | Erde, Nether und End |
| `duck_town` | `quakenburg`, `enten`, `fridolin` | Quakenburg, `/bases quakenburg` |
| `verdania` | – | Verdania, Leuchtharz und Tiere |
| `space_station` | `lobby` | Space Station, `/return`, `/tutorial` |
| `lucky_islands` | `lucky`, `inseln` | Lucky-Block-Inseln, `/game lucky`, Runden mit Einsatz |
| `missions` | `mission`, `missionen` | Missionen, Level, Party |
| `suit` | `raumanzug` | Raumanzug, Module, Upgrade-Bank |
| `chicken` | `huhn` | Huhn beschwören |
| `recipes` | `rezepte` | Zufallsrezepte, `/game recipes`, Runden mit Einsatz |
| `snacks` | `brot`, `cola` | Brote und Cola |
| `flags` | `flaggen` | Flaggen, `/flag` |
| `floating_text` | `text`, `schwebetext` | Schwebender Text |
| `worlds` | `welten` | Welten verwalten |
| `build` | `admin`, `baumodus` | Admin-Modus und eigene Basen, nur mit `cyberente.build` |
| `scoreboard` | `sidebar`, `seitenleiste` | Seitenleiste |
| `shop` | `nova` | Kaufen und verkaufen |
| `storage` | `lager` | Lager und Stationskiste |
| `auction` | `auktion`, `auktionshaus` | Auktionshaus |
| `pickup_orders` | `abholauftrag`, `verladekiste` | Abholaufträge |
| `cargo_boxes` | `frachtbox`, `frachtboxen` | Frachtboxen |
