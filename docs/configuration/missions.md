# Missionen einstellen

[Konfiguration](../configuration.md) · Schalter: [`missions`](switches.md#oberste-ebene) · Was die mitgelieferten tun: [Missionen](../features/missions.md#alle-missionen)

`missions.json` enthält die Missionen aller Missionsleiter. Weitere einfach in die Liste eintragen.

Neue Missionen eines Updates hängt das Plugin einmal hinten an und merkt sich das in `known`: Eine gelöschte kommt nicht wieder. Wer sie zurück will, löscht ihre `id`
auch dort.

```json
{
  "id": "redstone",
  "name": "Redstone",
  "description": "Das Labor braucht Nachschub.",
  "leader": "luna",
  "type": "mining",
  "requires": { "level": 2, "missions": { "moon_crystal": 3 } },
  "task": { "type": "deliver", "item": "redstone" },
  "repeatLast": false,
  "fail": { "minutes": 20, "on": ["player_died"] },
  "stages": [
    { "amount": 64, "coins": 10, "experience": 50, "items": { "diamond": 1 } }
  ]
}
```

| Schlüssel | Bedeutung |
|---|---|
| `id` | Darunter ist der Fortschritt gespeichert, also nicht mehr ändern. `a-z`, `0-9`, `_`, höchstens 64 Zeichen |
| `leader` | `luna` (Mond), `ares` (Mars), `gaia` (Erde), `silva` (Verdania), `orion` (Space Station), `mathilde` (Quakenburg) oder die `id` eines Leiters aus der [API](../missions-api.md). Fehlt er: Mondkristalle, Kühe und Sonden bei Luna, Marserz bei Ares, andere Items bei beiden |
| `type` | für welches Level sie zählt: `mining`, `rescue`, `salvage`, `transport`, `combat`. Fehlt er, passt er zur Aufgabe |
| `requires` | darf fehlen. `level` im Typ der Mission (1 bis 10), `missions`: so viele Stufen anderer Missionen. Gibt es eine davon nicht mehr, zählt sie nicht |
| `task` | was zu tun ist, siehe [Aufgaben](#aufgaben) |
| `repeatLast` | ob sich die letzte Stufe wiederholen lässt, Standard `true` |
| `coinItem` | so viele Space Coins gibt die letzte Stufe zusätzlich als Item, bei jeder Wiederholung. Fehlt es: die Hälfte ihrer `coins`; `0` heißt keins |
| `fail` | woran sie [scheitert](#scheitern) |
| `stages` | je Stufe `amount` (1 bis 2304), `coins` und `experience` (0 bis 1.000.000), `items` (Belohnung, darf fehlen) und `distance` |

**`distance`:** wie weit das Ziel von der Station weg ist, `[300, 500]` in Blöcken (80 bis 5000). Fehlt es, liegt es nah. Gilt nicht für `deliver`, `transport`, `explore`, `hideout`,
Nebenbasen und feste Plätze, bei `haul` nur für den Start.

**In der Party** geht jede Mission gemeinsam, sobald in Core `party` an ist. Wer annehmen darf, stellt der Leiter der Party mit `/party settings` ein.

## Aufgaben

`amount` in der Stufe zählt, wie viel davon zu tun ist.

| `type` | Aufgabe |
|---|---|
| `deliver` | Items bringen: `item`, `items` mit mehreren oder beides; die Zahlen sind die Anteile, `amount` die Summe |
| `rescue_cows` | Mondkühe in die Raumstation führen; höchstens 6 stehen gleichzeitig bereit |
| `recover_probe` | Datenspeicher aus Sonden holen, eine nach der anderen; `target` ist `moon` (Standard) oder `earth` |
| `repair` | `target` ist `radio_mast` (Mond), `rover` (Mars), `weather_mast` (Erde), `moon_base` oder `mars_base` ([Nebenbasis](../features/stations.md#nebenbasen) versorgen), `items` das Material für jedes Stück |
| `defeat` | Gegner besiegen, `target` ist `pirates` (Mond), `guards` (Mars), `bandits` (Erde) oder `poachers` (Verdania). Braucht eine Welt, die nicht friedlich ist |
| `rescue_people` | Gefangene auf dem Mars befreien und in die Station bringen; höchstens 4 gleichzeitig |
| `rescue_animals` | Seltene Tiere auf Verdania von Wilderern befreien und in die Station bringen; höchstens 4 gleichzeitig |
| `explore` | Mit `baseDiscovery`: eine Basis finden, `target` ist ein Planet (`moon`, `mars` …: eine, die der Spieler nicht kennt) oder ein Name wie in `/bases` (`quakenburg`, `aurora`). `items` bringt er mit, für jede |
| `hideout` | Mit `baseDiscovery`: Gegner neben einer unbekannten Basis besiegen, danach kennt man sie. `target` wie bei `defeat` |
| `transport` | Fracht abwechselnd zwischen Luna und Ares liefern |
| `signal` | Leuchtfeuer einschalten, abwechselnd auf Mond und Mars |
| `haul` | [Schwere Fracht](../features/missions.md#schwere-fracht), nur mit `gravityLaser`: `target` ist `container`, `engine` oder `satellite`, `from` der Start, `to` das Ziel |
| `town_errand` | Pakete zwischen den Enten von Quakenburg zustellen |
| `town_letters` | Briefe in die Briefkästen einer Stadt werfen |
| `town_search` | Versteckte Glitzerfedern in Quakenburg finden |
| `pond_race` | Runden mit dem Boot auf dem Teich, jede mit weniger Zeit |
| `town_repair` | Uhr, Pumpe und Kran in Quakenburg reparieren, `items` ist das Material für jedes Stück |

Weitere Arten bringen Plugins über die [API](../missions-api.md) mit. Fehlt das Plugin, wird die Mission übersprungen.

- **Ohne fertige Station keine Mission:** Alle außer `deliver` stehen erst im Menü, wenn die Station auf ihrem Planeten fertig ist (`transport` und `signal`: Mond und Mars,
  `haul`: Start und Ziel). Die letzten vier brauchen die fertige Stadt und `duckTown`.
- **Plätze bei `haul`:** `moon`, `mars` oder `earth` heißt, das Plugin sucht für jeden Spieler und jedes Objekt einen. Einen festen gibt man mit X und Z an, auch in
  geschützten Zonen: `"from": "moon", "to": "mars 120 -340"`.
- **`item`:** ein Minecraft-Item, `cyberente:moon_crystal`, `cyberente:mars_ore`, `cyberente:glow_resin` oder eine [Ware der Enten](../features/duck-town.md#waren)
  (`cyberente:pillow` …). Umbenannte oder verzauberte Items nimmt der Leiter nicht an.

## Scheitern

Ohne `fail` scheitert eine Mission nie. `minutes` (1 bis 1440) ist das Zeitlimit für ein nahes Ziel; für weite kommen 2 Minuten je 100 Blöcke über 150 dazu. In `on`
stehen die Gründe:

| Grund | Wann | Bei |
|---|---|---|
| `player_died` | Der Spieler stirbt im Umkreis von 64 Blöcken um das Ziel, ohne Ziel überall | allen |
| `rescue_died` | Eine Kuh, ein befreiter Gefangener oder ein seltenes Tier stirbt | `rescue_cows`, `rescue_people`, `rescue_animals` |
| `cargo_destroyed` | Der Frachter mit dem Objekt wird zerstört oder eingepackt | `haul` |

## Ältere Dateien

Sie bekommen Entfernungen und `coinItem` einmal beim Start, nur bei mitgelieferten Missionen, deren Aufgabe und Stufenzahl noch stimmen, `coinItem` nur bei
unverändertem Lohn. Danach stehen `"distances": true` und `"coinItems": true` darin, und was ein Admin löscht, bleibt weg. `fail` trägt man selbst nach.
