# Ausrüstung einstellen

[Konfiguration](../configuration.md) · Schalter: [`gear`](switches.md#gear)

## Kampf-Sachen

`combat.json`. Schon vorhandene Klingen, Schilde und Rationen behalten ihre Werte.

| Schlüssel | Standard | Bereich | Bedeutung |
|---|---|---|---|
| `energyBlade.damage` | 7 | 1–100 | Schaden, 2 sind ein Herz |
| `energyBlade.push` | 1.2 | 0–5 | Rückstoß, ein normaler Schlag hat 0,4 |
| `energyShield.durability` | 600 | 1–100000 | ein normaler Schild hat 336 |
| `spaceRation.food`, `saturation` | 10, 18 | 1–20, 0–40 | ein Steak hat 8 und 12,8 |
| `medKit.heal`, `cooldownSeconds` | 10, 30 | 1–100, 1–3600 | halbe Herzen und Pause |
| `armoredCar.protectionPercent` | 50 | 0–100 | so viel Schaden hält der Panzerwagen von den Insassen ab |
| `armoredCar.hits` | 5 | 1–100 | so viele Schläge bauen ihn ab |
| `armoredCar.laserDamage` | 5 | 0–100 | Schaden seines Lasers, 2 sind ein Herz |

## Preise in Geld und Erz

In `upgrades.json` und `suit.json` hat jede Stufe ihren Preis im selben Eintrag:

- `coins`: Space Coins, 0 bis 1.000.000. Ist das Geld in Core aus, zahlt man nur das Erz.
- `crystals`, `ore`, `resin`, `scutes`: Mondkristalle, Marserz, Leuchtharz und Hornschilde, 0 bis 2304, ohne Angabe 0. Ist `moon`, `mars` oder `verdania` aus, wird das Erz dieses
  Planeten nicht verlangt, ohne `marsAnimals` keine Hornschilde.

## Stufen für Waffen, Mining und Strahlen

`upgrades.json`, Schalter `upgrades`. Änderungen gelten auch für schon gekaufte Stufen. Jeder Wert eines Geräts hat eine Liste, der erste Eintrag ist Stufe 1:

```json
{ "laser_gun": { "damage": [
  { "damage": 7.3, "coins": 60, "crystals": 2 },
  { "damage": 9.9, "coins": 350, "crystals": 12, "ore": 10 } ] } }
```

| Gerät | Liste | Inhalt | Bereich | Ohne Stufe | Stufen höchstens |
|---|---|---|---|---|---|
| `laser_gun` | `damage` | `damage`: Schaden je Schuss, 2 sind ein Herz | 6–20 | 6 | 10 |
| | `range` | `range`: Blöcke | 32–80 | 32 | 7 |
| | `pause` | `pauseTicks`: Pause zwischen zwei Schüssen, 20 sind eine Sekunde | 10–15 | 15 | 5 |
| `laser_smg` | `damage` | wie bei `laser_gun` | 1,6–4 | 1,6 | 10 |
| | `range` | wie bei `laser_gun` | 24–48 | 24 | 7 |
| | `pause` | wie bei `laser_gun` | 2–4 | 4 | 2 |
| `laser_rifle` | `damage` | wie bei `laser_gun` | 14–30 | 14 | 10 |
| | `range` | wie bei `laser_gun` | 64–128 | 64 | 7 |
| | `pause` | wie bei `laser_gun` | 20–50 | 50 | 10 |
| | `pierce` | `moreTargets`: so viele Ziele dahinter trifft ein Schuss auch | 0–2 | 0 | 2 |
| `energy_blade` | `hit` | `moreDamage`: so viel mehr als `energyBlade.damage`, 2 sind ein Herz | 0–20 | 0 | 10 |
| `gravity_laser` | `range` | `reach`: Blöcke; festhalten kann er bis zwei Drittel davon | 12–32 | 12 | 7 |
| | `speed` | `speedPercent`: Tempo von Monstern und Fracht | 100–200 | 100 | 7 |
| | `strength` | `monsterWidth`: so breite Monster packt er, höchstens 3 Blöcke hoch | 1,5–3 | 1,5 | 5 |
| | | `lasers`: zählt bei schwerer Fracht wie so viele Laser | 1–3 | 1 | |
| `tractor_beam` | `range` | `reach`: Blöcke nach unten | 32–80 | 32 | 7 |
| | `lift` | `blocksPerSecond`: Tempo beim Hochziehen | 5–20 | 5 | 7 |
| | `targets` | `moreTargets`: so viele mehr hält er gleichzeitig | 0–24 | 0 | 7 |
| `mining_drill` | `speed` | `speedPercent`: Tempo, 100 ist eine Eisenspitzhacke | 100–400 | 100 | 7 |
| | `area` | `blocks`: ab 5 ein Kreuz, ab 9 3×3 | 1–9 | 1 | 2 |
| | `luck` | `luck`: wie die Verzauberung Glück | 0–3 | 0 | 3 |
| `mining_laser` | `speed`, `area`, `luck` | wie beim Bohrer, 100 ist eine Diamantspitzhacke | wie beim Bohrer | | |
| | `range` | `reach`: Blöcke | 8–32 | 8 | 7 |
| `quackophone` | `quack` | `pauseSeconds`: Pause | 1–8 | 8 | 3 |
| | | `volume`: Lautstärke, 1 sind 16 Blöcke weit | 1,4–4 | 1,4 | |
| | | `pitch`: Tonhöhe, weniger ist tiefer | 0,5–1 | 1 | |

- Eine Stufe mit einem Fehler fällt weg, die nächsten rücken auf. Fehlt eine Liste, gilt die mitgelieferte, eine **leere** nimmt den Wert aus der Bank.
- Hat ein Item mehr Stufen als die Datei, gilt die höchste.
- **Ältere Dateien:** Unveränderte Listen bekommen beim Start die heutigen Stufen, solche mit eigenen Werten oder Preisen bleiben.

## Akku und Abnutzung

`battery.json`, Schalter `battery`. Änderungen gelten auch für vorhandene Geräte.

```json
{ "devices": {
    "laser_gun": { "usesPerCharge": 300, "usesUntilWorn": 3000, "repair": { "coins": 40, "crystals": 8 } },
    "jetpack": { "usesPerCharge": 240, "usesPerDurability": 2, "repair": { "coins": 150, "crystals": 30 } } },
  "warnBelowPercent": 20, "padSecondsForFullCharge": 60, "cellPercent": 100, "defenseLaserShots": 300 }
```

| Gerät | `usesPerCharge` | `usesUntilWorn` | `usesPerDurability` |
|---|---|---|---|
| `laser_gun` | 300 | 3000 | – |
| `laser_smg` | 900 | 9000 | – |
| `laser_rifle` | 120 | 1200 | – |
| `mining_drill` | 1600 | 16000 | – |
| `mining_laser` | 2000 | 20000 | – |
| `gravity_laser` | 600 | 6000 | – |
| `energy_blade` | 600 | – | 0 |
| `jetpack` | 240 | – | 2 |

- `usesPerCharge` (1 bis 1.000.000): so oft geht es mit vollem Akku. Einmal ist ein Schuss, Hieb oder Treffer, bei Gravitationslaser und Jetpack eine Sekunde.
- `usesUntilWorn`: so oft, bis man es reparieren muss. 0 heißt nie.
- `usesPerDurability`: so oft, bis das Item einen Punkt seiner normalen Haltbarkeit verliert. 0 heißt nie, die Klinge verliert dann nur wie jedes Schwert einen je Treffer.
- `repair`: Preis für ein ganz abgenutztes Gerät, `coins` **oder** Material (`crystals`, `ore`, `resin`). Wer früher kommt, zahlt nur den Anteil, aufgerundet.
- `padSecondsForFullCharge` (1 bis 3600): so lange lädt ein Ladepad einen leeren Akku, alle Geräte gleichzeitig. `cellPercent` (1 bis 100): so viel lädt eine Energiezelle.
- `warnBelowPercent` (0 bis 100): ab hier wird der Akku rot. Für die Abnutzung gilt dasselbe von oben.

## Raumanzug und Kampfanzug

`suit.json`: Preise der Module und Verbesserungen, Stärke des Kampfanzugs.

```json
{
  "modules": { "night_vision": [
    { "coins": 40, "crystals": 4, "ore": 0 }, { "coins": 80, "crystals": 6, "ore": 4 }, { "coins": 150, "crystals": 8, "ore": 8 } ] },
  "materials": { "iron": { "effectPercent": 60, "slots": 2, "maxLevel": 4 } },
  "improvements": { "speed": { "values": [4, 8], "levels": [
    { "coins": 150, "crystals": 8, "ore": 2 }, { "coins": 400, "crystals": 12, "ore": 10 } ] } }
}
```

- **`modules`:** `night_vision`, `scanner`, `air`, `backpack`, `jetpack`, `shield`, `speed`, `mining`, `jump_jets`, `soft_landing`, `magnet`. Jedes braucht genau drei Einträge,
  sonst gilt der mitgelieferte Preis.
- **`materials`** (nur mit `combatSuit`): `leather`, `chain`, `copper`, `iron`, `diamond`, `netherite`.
  - `effectPercent` (1 bis 100): wie stark Module und Verbesserungen darin wirken.
  - `slots` (1 bis 3): Plätze für Module; eingebaute bleiben auch, wenn es weniger werden.
  - `maxLevel` (1 bis 7): so weit gehen Verbesserungen. Wer schon mehr hat, behält es.
- **`improvements`** (nur mit `combatSuit`): `protection` (Rüstungspunkte), `laser_protection`, `steadiness`, `speed`, `jump` (Prozent).
  - `values`: was Stufe 1, 2, 3 … in Netherit insgesamt bringt, 1 bis 7 Zahlen von 0 bis 100; bei einem Fehler gelten alle mitgelieferten.
  - `levels`: Preis je Stufe, höchstens so viele wie `values`. Eine leere Liste nimmt die Verbesserung aus der Bank, gekaufte Stufen wirken weiter.
  - Laserschutz aller Teile zusammen ist höchstens 80 %, egal was hier steht.
- **Ältere Dateien:** Fehlende `materials` und `improvements` kommen beim Start dazu, `resin` und `scutes` je einmal bei Stufen mit unverändertem Preis (danach steht `"resin": true` und `"scutes": true` darin).
  Drei eigene Preise einer Verbesserung bekommen die Stufen 4 bis 7 dazu, nie billiger als die davor; eine andere Anzahl bleibt.

## Upgrade-Bank von Hand

Standen in einer Station auf allen drei Plätzen schon Blöcke, steht das im Log. Dann stellt ein Admin sie selbst auf: `/build`, dann
`/give <spieler> cyberente:suit_bench`. Sie arbeitet nur im geschützten Bereich einer Station.
