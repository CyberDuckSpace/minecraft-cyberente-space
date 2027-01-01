# Welten einstellen

[Konfiguration](../configuration.md) · Schalter: [`worlds`](switches.md#worlds), [`life`](switches.md#life)

## Welten anlegen

- **Space Station, Mond und Mars** legt ein Admin an: `/worlds generate space_station NORMAL SPACE_STATION`, `moon NORMAL MOON`, `mars NORMAL MARS`. Station und Landeplatz entstehen dann von selbst.
- **Erde, Nether, End und Verdania** legt das Plugin an, sobald ihr Schalter an ist, ebenso die Rennwelt.
- **Aus der `bukkit.yml`** gehen Mond, Mars und Space Station auch: `generator: CyberEnte-Space:MOON`, `:MARS` oder `:SPACE_STATION` (früher `:LOBBY`, gilt weiter). `CyberEnte:MOON` geht ebenso.

## Space Station als Hauptwelt

Für einen Server, auf dem es nur Space gibt: Die Station ist die Hauptwelt, das normale Gelände, der Nether und das End des Spiels entstehen nicht. Nur für einen **neuen** Weltordner und vor dem
ersten Start einstellen, auf Paper und Folia gleich:

```properties
# server.properties
level-name=space_station
level-type=minecraft:flat
generator-settings={"layers":[],"biome":"minecraft:the_void"}
generate-structures=false
```

```yaml
# bukkit.yml
settings:
  allow-end: false
worlds:
  space_station:
    generator: CyberEnte-Space:SPACE_STATION
```

```yaml
# config/paper-global.yml
misc:
  enable-nether: false
```

- **Der Generator** baut die Station. Die leere Flachwelt ist nur die Absicherung: Fehlt Space einmal beim Start, bleiben neue Chunks leer und bekommen kein Gelände. Die Station entsteht dort aber auch
  später nicht mehr, dann den Weltordner löschen.
- **Danach** `spaceStation` einschalten, sonst ruht der Schutz. `spaceStationHome` ist nicht nötig: Ohne den Schalter wacht man nach dem Tod am Bett oder in der Halle auf, mit ihm in der Krankenstation.
- **Alle anderen Welten** liegen im selben Ordner, unter `space_station/dimensions/minecraft/`. Auf Folia heißen sie in der `bukkit.yml` `space_station_minecraft_<name>`.
- **Welt-Gruppe:** Unter `worlds` in der `worlds.json` steht die Hauptwelt nicht. Haben Mond und Mars eine [Gruppe](#welt-gruppen), gehört `space_station` trotzdem hinein.
- **Spieler ohne Platz** (neu, ohne Bett, ihre Welt ist weg) kommen in die Halle, nicht aufs Dach.

## Welt-Gruppen

Eine Gruppe (`/worlds group`) teilt das Inventar. **Mond, Mars und Space Station müssen für Orions Missionen in derselben sein,** sonst fehlen Fracht und Erze nach dem
Weltwechsel. Das UFO reist als Fahrzeug mit und braucht kein Item.

Erde, Nether, End und Verdania kommen beim Anlegen in die Gruppe von Mond oder Mars, wenn diese eine haben, sonst in keine.

### Lucky-Block-Inseln

`/worlds generate lucky NORMAL LUCKY_ISLANDS`, vorher `luckyIslands` einschalten. Auf Folia über die `bukkit.yml`: `generator: CyberEnte-Space:LUCKY_ISLANDS`.

Die Welt kommt beim Laden von selbst in den Spielmodus `lucky_block` und seine gleichnamige Gruppe (`modes` und `worldGroups` in der `worlds.json` von Core), auch wenn sie vorher in einer anderen war.
Nimmt man sie im Betrieb heraus, bleiben alle Lucky Blocks zu, denn sonst käme die Beute in andere Welten. Prüfen: `/worlds groups`. Mehrere Welten mit Inseln teilen sich den Modus; `/game lucky` führt in die erste.

## Zufallsrezepte

Eine normale Welt, die zum Spielmodus [Zufallsrezepte](../features/worlds.md#zufallsrezepte-welt) wird. Auf **Paper**:

```
space features enable recipes
worlds generate chaos NORMAL NONE
game recipes admin reshuffle chaos
```

Auf **Folia** kommt die Welt aus einem Datapack (`data/minecraft/dimension/chaos.json`, wie die Oberwelt) und braucht keinen Eintrag in der `bukkit.yml`. Nach dem Start genügt
`game recipes admin reshuffle world_minecraft_chaos`; vorn steht der Name der Hauptwelt.

- **Der Modus** `random_recipes` und seine Gruppe entstehen dabei in der `worlds.json` von **Core** (`plugins/CyberEnte-Core/`). Hatte eine Welt von früher schon eine Gruppe für sich allein, bleibt deren Name, und die Inventare
  darin auch. War sie mit anderen Welten in einer Gruppe, kommt sie heraus.
- **Nicht möglich** mit Hauptwelt, Nether, End und Welten mit Generator: Dort verlöre jeder seine Items.
- **Nimmt man die Welt im Betrieb aus dem Modus,** sind die Rezepte normal, denn sonst würden billige Items überall zu wertvollen.
- **Mehrere Welten** teilen sich den Modus; `/game recipes` führt in die, in der man zuletzt war, sonst in die erste.
- **`recipeSeed`** ist der Anfang, aus dem jede Woche ihre Mischung bekommt: Derselbe Wert ergibt in derselben Woche immer dasselbe. Er darf fehlen, dann zählt der Seed der Welt. Bis Space 2.10 galt seine Mischung für immer;
  der Wert bleibt in der Datei stehen, die Rezepte ändern sich mit dem Update einmal und dann jede Woche.
- **Zwischendurch neu mischen:** `/game recipes admin reshuffle <welt> [seed]` setzt einen neuen `recipeSeed`. **Abschalten:** `/game recipes admin disable <welt>`, die Welt bleibt im Modus.

```json
{
  "worlds": { "chaos": { "generator": "NONE", "environment": "NORMAL", "recipeSeed": 1234 } },
  "randomRecipes": ["chaos"],
  "worldGroups": { "random_recipes": ["chaos"] },
  "modes": { "random_recipes": ["random_recipes"] }
}
```

## `life.json`

Wie gefährlich Mond und Mars sind und was ihre Bewohner hinterlassen.

| Schlüssel | Standard (Mars / Mond) | Bereich | Bedeutung |
|---|---|---|---|
| `monsters.lootPerHour` | `25` | 0–200 | So viele Monster und Marstiere zusammen hinterlassen einem Spieler je Stunde eigene Beute, danach nichts mehr |
| `monsters.<planet>.chancePerMinute` | `25` / `3` | 0–100 | Chance in Prozent je Spieler und Minute auf eine Gruppe; auf dem Mars nachts und jeweils weit draußen je die Hälfte mehr |
| `monsters.<planet>.zoneDistance` | `48` / `150` | 16–1000 | Mindestabstand von Gruppe und Spieler zu geschützten Zonen (Blöcke) |
| `monsters.<planet>.farDistance` | `400` / `800` | 0–10000 | Ab hier von der Station aus gilt es als weit draußen: mehr und größere Gruppen |
| `monsters.<planet>.maxNearPlayer`, `maxPerWorld` | `8`, `40` / `3`, `9` | 0–200 | Höchstens so viele im Umkreis von 56 Blöcken und in der Welt |
| `monsters.<planet>.minSquad`, `maxSquad` | `3`, `5` / `2`, `3` | 1–10 | Größe eines Trupps Plünderer mit Anführer |
| `monsters.<planet>.strengthPercent` | `100` / `60` | 10–300 | Leben und Schaden in Prozent der Werte unter `kinds` |
| `kinds.<art>.health`, `damage` | siehe Datei | 1–500, 0–40 | halbe Herzen für `raider`, `raider_leader`, `dust_runner`, `boulder` |
| `kinds.<art>.loot` | siehe Datei | – | Beute: `item`, `min`, `max` (bis 64), `chance` (Prozent) |
| `animals.chancePerMinute`, `maxNearPlayer` | `30`, `6` | 0–100, 0–200 | Tiere des Mars, `rust_sheep` und `shellback` mit eigener `loot` |
| `verdania.chancePerMinute`, `maxNearPlayer` | `25`, `4` | 0–100, 0–200 | Tiere auf Verdania: `glow_panda`, `crystal_deer`, `glow_parrot`, `fog_cat`, ihre `loot` ist leer |
| `moon.maxMonstersNear` | `3` | 0–200 | Die üblichen Monster auf der Nachtseite: Sind so viele im Umkreis von 48 Blöcken, kommen keine neuen |
| `meteoroids.everyMinutes` | `3` | 1–1440 | Mit Schauern fällt je Spieler im Schnitt einer in dieser Zeit. Krater mit Erz gibt es nicht öfter als sonst |
| `meteoroids.damage`, `radius` | `12`, `8` | 0–40, 2–12 | Schaden in der Mitte (halbe Herzen) und wie weit er reicht (Blöcke) |
| `meteoroids.showerEveryMinutes`, `showerRocks` | `45`, `14` | 1–1440, 1–200 | Abstand der Schauer im Schnitt und Meteoroiden je Spieler (höchstens für vier) |
