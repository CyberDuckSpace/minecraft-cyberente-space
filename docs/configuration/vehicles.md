# Fahrzeuge einstellen

[Konfiguration](../configuration.md) · Schalter: [`vehicles`](switches.md#vehicles)

## Besitzer

In der `config.json`, ab dem nächsten Start:

```json
"vehicles": { "owner": { "unusedMinutes": 30, "awayMinutes": 30 } }
```

Danach ist ein Fahrzeug [frei für alle](../features/vehicles.md#besitzer): `unusedMinutes` ohne den Besitzer darin (1 bis 43200), `awayMinutes`, seit er den Server
verlassen hat (0 bis 43200, 0 = sofort).

## `vehicle.json`

| Schlüssel | Standard | Bereich | Bedeutung |
|---|---|---|---|
| `maxSpeedKmh` | 43.2 | 1–100 | vorwärts für Modelle, die in `modelMaxSpeedKmh` fehlen (1 Block = 1 m) |
| `modelMaxSpeedKmh` | siehe unten | je 1–100 | vorwärts je Modell, Autos an Land, Boote auf dem Wasser. Erreicht in etwa 2 Sekunden |
| `modelSpaceSpeedKmh` | `rover` 50 | je 1–100 | in Weltraumwelten (Mond, Mars); Modelle, die fehlen, fahren wie überall |
| `maxReverseSpeedKmh` | 10.8 | 1–100 | rückwärts |
| `maxWaterSpeedKmh` | 5.76 | 1–100 | Autos im Wasser. Boote an Land fahren fest 3,6 km/h |
| `maxCarsPerChunk` | 8 | 1–50 | Fahrzeuge je Chunk |
| `maxAnimalsInUfo` | 6 | 1–12 | Tiere in einem UFO |
| `beamMovesPlayers` | `true` | – | Piloten können auch Spieler im [Strahl](../features/ships.md#ufo) hoch und runter schieben; Tiere immer |
| `recipes` | `false` | – | Autos und Boote lassen sich [craften](../recipes.md). Sonst gibt es sie nur im Shop und von Admins |
| `shipRecipes` | `true` | – | dasselbe für UFO, Raumschiffe und Flugzeuge |
| `horns` | siehe unten | – | sieben Hupen |

**Modelle:** `classic` 43.2, `sports` 72, `sedan` 54, `compact` 36, `van` 32.4, `rover` 36, `battle` 54, `armored` 28.8, `speedboat` 72, `motorboat` 54, `fishingboat` 32.4.
Die 16 Farben sind fest, sie gehören zu den Modellen im Resource Pack. Fehlt die Datei, übernimmt Space einmal die aus `plugins/CyberEnte/`.

## Hupen

`horns` hat `classic`, `melody`, `siren`, `truck`, `bell`, `boat` und `ufo`. Die übrigen [Hupen](../commands.md) lassen sich nicht einstellen.

```json
"bell": { "sound": "minecraft:block.note_block.bell", "volume": 1.0,
  "notes": [{ "note": 18, "ticks": 3 }, { "note": 18, "ticks": 6 }], "packSound": "cyberente:vehicle/horn.bell" }
```

- `sound`: Name eines Sounds, zum Beispiel ein Instrument des Notenblocks. `volume`: 0,1 bis 4, über 1 weiter hörbar.
- `notes`: 1 bis 32 Töne. `note` 0 bis 24 wie am Notenblock, `ticks` 0 bis 20 bis zum nächsten (0 = gleichzeitig). Nach 5 Sekunden wird abgeschnitten.
- `packSound`: eigener Sound aus dem [Resource Pack](https://github.com/CyberDuckSpace/minecraft-cyberente-resource-pack), statt der Töne für alle, die das Pack haben. Bedrock hört ihn
  immer. `""` heißt immer die Töne, so beim UFO.
- Ein falscher Sound oder keine Töne: Standard-Hupe, Warnung im Log. Bis die Töne vorbei sind, hupt die Taste nicht noch einmal.

## Kampfauto auf Bedrock

Mit `bedrockCars` ist das Kampfauto auf Bedrock eine eigene Entity mit rollenden Rädern, Lenkrad, Maul, Licht und Auspuff. **Noch auf keinem echten Gerät gesehen.** Geyser (ab 2.11.0)
muss als Plugin auf diesem Server laufen, auf einem Proxy geht es nicht.

1. Core ab 5.1.0 und Resource Pack ab 4.3.0 (`/update list`). Das Pack bringt Core selbst zu Geyser.
2. `CyberEnte-Space-Geyser.jar` aus demselben Release wie Space nach `plugins/Geyser-Spigot/extensions/` legen, **nicht** nach `plugins/`.
3. Server neu starten. Im Log von Geyser steht die Erweiterung `CyberEnteSpace` ohne Fehler.
4. `/space features enable bedrock_cars`, wirkt sofort, auch für stehende Autos.

- **Ausschalten:** `/space features disable bedrock_cars`. Die Datei kann liegen bleiben.
- **Fehlt etwas,** bleibt das Modell am Rüstungsständer. Nur mit `force-resource-packs: false` in Geyser (Standard `true`) kann ein Spieler das Pack ablehnen und sieht dann kein Auto.
- **Updates:** Der Updater kennt die Erweiterung nicht. Steht in den Release-Notizen etwas dazu, die Datei von Hand ersetzen.
- **Nach jedem Geyser-Update prüfen:** Die [Schnittstelle](https://geysermc.org/wiki/geyser/custom-entities) ist experimentell. Gelaufen ist es mit 2.12.2; zu 2.13.0 passt sie, dort lief
  es noch nicht. Ab Geyser 3 lädt die Erweiterung nicht, dann gilt das alte Aussehen.
